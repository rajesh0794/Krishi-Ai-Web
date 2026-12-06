import io
import unittest
from types import SimpleNamespace
from unittest.mock import Mock, patch
from fastapi import HTTPException
from PIL import Image
from soil_vision.service import analyze_soil_image, chat_with_soil_assistant


class SoilVisionFallbackTests(unittest.TestCase):
    def test_vision_tries_next_model_and_preserves_mode(self):
        image = io.BytesIO()
        Image.new('RGB', (12, 12), 'brown').save(image, 'JPEG')
        create = Mock(side_effect=[RuntimeError('model unavailable'), SimpleNamespace(choices=[SimpleNamespace(message=SimpleNamespace(content='Visible brown surface.'))])])
        client = SimpleNamespace(chat=SimpleNamespace(completions=SimpleNamespace(create=create)))
        with patch('soil_vision.service.get_client', return_value=client), patch('soil_vision.service._models', return_value=('first', 'second')):
            result = analyze_soil_image(image.getvalue(), 'detection')
        self.assertEqual(result['result'], 'Visible brown surface.')
        self.assertEqual(create.call_count, 2)
        self.assertEqual(result['mode'], 'detection')

    def test_provider_failures_are_not_exposed(self):
        create = Mock(side_effect=RuntimeError('private provider details'))
        client = SimpleNamespace(chat=SimpleNamespace(completions=SimpleNamespace(create=create)))
        with patch('soil_vision.service.get_client', return_value=client), patch('soil_vision.service._models', return_value=('first',)):
            with self.assertRaises(HTTPException) as error:
                chat_with_soil_assistant('detection', 'How?', '')
        self.assertEqual(error.exception.status_code, 503)
        self.assertNotIn('private', error.exception.detail)


if __name__ == '__main__':
    unittest.main()
