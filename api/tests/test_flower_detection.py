import unittest
from unittest.mock import AsyncMock, patch
from fastapi import FastAPI
from fastapi.testclient import TestClient
from disease_detection_new.router import router

app = FastAPI()
app.include_router(router)
client = TestClient(app)


class FlowerDetectionTests(unittest.TestCase):
    def test_image_can_be_submitted_without_plant_name(self):
        assessment = {'plant': 'Dahlia', 'disease': 'Unable to determine', 'status': 'Unknown', 'confidence': None}
        mock = AsyncMock(return_value=assessment)
        with patch('disease_detection_new.router.detect_disease', mock):
            response = client.post('/api/disease-detection', files={'image': ('flower.jpg', b'image', 'image/jpeg')})
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()['plant'], 'Dahlia')
        self.assertEqual(mock.await_args.args[1], '')


if __name__ == '__main__':
    unittest.main()
