"""Regression checks for crop services."""
import unittest
from unittest.mock import AsyncMock, patch
from fastapi import FastAPI
from fastapi.testclient import TestClient
from croprotation.router import router as rotation_router
from cropidentification.router import router as identify_router
from routers.prices import router as prices_router

app = FastAPI()
app.include_router(rotation_router)
app.include_router(identify_router)
app.include_router(prices_router)
client = TestClient(app)


class CropChecks(unittest.TestCase):
    def test_rotation_rejects_unknown_crop(self):
        data = {'Previous Crop': 'Unknown', 'Soil Type': 'Loamy', 'Moisture Level': 50, 'Nitrogen (N)': 10, 'Phosphorus (P)': 10, 'Potassium (K)': 10}
        self.assertEqual(client.post('/api/croprotation/recommend', json=data).status_code, 422)

    def test_identification_has_no_fabricated_confidence(self):
        from cropidentification.service import identify_from_image
        import asyncio
        result = {'crop': 'Unknown', 'confidence': 99, 'description': 'Image unclear', 'alternatives': []}
        with patch('cropidentification.service._call_openai_vision', new=AsyncMock(return_value=result)):
            response = asyncio.run(identify_from_image(b'image', 'crop.jpg'))
        self.assertEqual(response['crop_name'], 'Unknown')
        self.assertIsNone(response['confidence'])

    def test_mandi_requires_configured_key(self):
        with patch.dict('os.environ', {'DATA_GOV_IN_API_KEY': ''}):
            response = client.get('/api/prices/mandi')
        self.assertEqual(response.status_code, 503)
        self.assertIn('DATA_GOV_IN_API_KEY', response.json()['detail'])

    def test_empty_image_rejected(self):
        response = client.post('/api/cropidentification/identify', files={'image': ('crop.jpg', b'', 'image/jpeg')})
        self.assertEqual(response.status_code, 400)


if __name__ == '__main__':
    unittest.main()
