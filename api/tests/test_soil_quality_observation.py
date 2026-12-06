import io
import unittest
from types import SimpleNamespace
from unittest.mock import Mock, patch
from fastapi import FastAPI
from fastapi.testclient import TestClient
from PIL import Image
from soil_vision.quality import router

app = FastAPI()
app.include_router(router)
client = TestClient(app)


class SoilObservationTests(unittest.TestCase):
    def test_invalid_image_rejected(self):
        response = client.post('/api/soil-quality/observe', files={'image': ('soil.jpg', b'bad', 'image/jpeg')})
        self.assertEqual(response.status_code, 400)

    def test_observation_and_prompt(self):
        image = io.BytesIO()
        Image.new('RGB', (16, 16), 'brown').save(image, format='JPEG')
        create = Mock(return_value=SimpleNamespace(choices=[SimpleNamespace(message=SimpleNamespace(content='Brown surface visible.'))]))
        provider = SimpleNamespace(chat=SimpleNamespace(completions=SimpleNamespace(create=create)))
        with patch('soil_vision.quality.get_client', return_value=provider):
            response = client.post('/api/soil-quality/observe', files={'image': ('soil.jpg', image.getvalue(), 'image/jpeg')})
        self.assertEqual(response.json()['observation'], 'Brown surface visible.')
        self.assertIn('Do not infer nutrient levels', create.call_args.kwargs['messages'][0]['content'][0]['text'])

    def test_provider_missing(self):
        image = io.BytesIO()
        Image.new('RGB', (16, 16), 'brown').save(image, format='JPEG')
        with patch('soil_vision.quality.get_client', return_value=None):
            response = client.post('/api/soil-quality/observe', files={'image': ('soil.jpg', image.getvalue(), 'image/jpeg')})
        self.assertEqual(response.status_code, 503)


if __name__ == '__main__':
    unittest.main()
