import io
import unittest
from unittest.mock import patch
from fastapi import FastAPI
from fastapi.testclient import TestClient
from PIL import Image
from disease_severity.router import router

app = FastAPI()
app.include_router(router)
client = TestClient(app)


class DiseaseSeverityTests(unittest.TestCase):
    def test_result_contains_observation_without_fabricated_measurement(self):
        image = io.BytesIO()
        Image.new('RGB', (16, 16), 'green').save(image, 'JPEG')
        with patch('disease_severity.service.get_client', return_value=object()), patch('disease_severity.service._complete', return_value='The image does not clearly show a leaf.'):
            response = client.post('/api/disease-severity', files={'image': ('leaf.jpg', image.getvalue(), 'image/jpeg')})
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()['severity'], 'Unknown')
        self.assertIsNone(response.json()['affected_area_percent'])
        self.assertIn('does not clearly show', response.json()['observation'])

    def test_invalid_image_is_rejected(self):
        response = client.post('/api/disease-severity', files={'image': ('leaf.jpg', b'invalid', 'image/jpeg')})
        self.assertEqual(response.status_code, 400)

    def test_provider_failure_returns_unavailable(self):
        image = io.BytesIO()
        Image.new('RGB', (16, 16), 'green').save(image, 'JPEG')
        with patch('disease_severity.service.get_client', return_value=None):
            response = client.post('/api/disease-severity', files={'image': ('leaf.jpg', image.getvalue(), 'image/jpeg')})
        self.assertEqual(response.status_code, 503)


if __name__ == '__main__':
    unittest.main()
