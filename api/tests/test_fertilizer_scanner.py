import io
import json
import unittest
from types import SimpleNamespace
from unittest.mock import Mock, patch

from fastapi import FastAPI
from fastapi.testclient import TestClient
from PIL import Image
from fertilizer_recommendation.router import router

app = FastAPI()
app.include_router(router)
client = TestClient(app)


class FertilizerScannerTests(unittest.TestCase):
    def test_bad_image_is_rejected(self):
        response = client.post('/api/fertilizer-recommendation/scan', files={'image': ('bag.jpg', b'not an image', 'image/jpeg')})
        self.assertEqual(response.status_code, 400)

    def test_scan_passes_context_and_marks_missing_fields(self):
        create = Mock(return_value=SimpleNamespace(choices=[SimpleNamespace(message=SimpleNamespace(content=json.dumps({'name': 'Urea', 'npk': '46-0-0'})))]))
        provider = SimpleNamespace(chat=SimpleNamespace(completions=SimpleNamespace(create=create)))
        image = io.BytesIO()
        Image.new('RGB', (16, 16), 'white').save(image, format='PNG')
        with patch('fertilizer_recommendation.scanner.get_client', return_value=provider):
            response = client.post('/api/fertilizer-recommendation/scan', files={'image': ('bag.png', image.getvalue(), 'image/png')}, data={'crop': 'Tomato', 'soil': 'Loamy'})
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()['name'], 'Urea')
        self.assertEqual(response.json()['expiry'], 'Not visible')
        self.assertIn('Tomato', create.call_args.kwargs['messages'][0]['content'][0]['text'])

    def test_no_provider_returns_unavailable(self):
        image = io.BytesIO()
        Image.new('RGB', (16, 16), 'white').save(image, format='PNG')
        with patch('fertilizer_recommendation.scanner.get_client', return_value=None):
            response = client.post('/api/fertilizer-recommendation/scan', files={'image': ('bag.png', image.getvalue(), 'image/png')})
        self.assertEqual(response.status_code, 503)


if __name__ == '__main__':
    unittest.main()
