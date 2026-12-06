"""Checks for the rule-based rotation API."""
import unittest
from fastapi import FastAPI
from fastapi.testclient import TestClient
from croprotationplan.router import router

app = FastAPI()
app.include_router(router)
client = TestClient(app)


class RotationPlanTests(unittest.TestCase):
    def test_known_crop_returns_labeled_example(self):
        response = client.post('/api/croprotationplan/generate', json={'previous_crop': 'rice'})
        self.assertEqual(response.status_code, 200)
        result = response.json()
        self.assertEqual(result['previous_crop'], 'Rice')
        self.assertEqual([row['crop'] for row in result['year_plans']], ['Chickpea', 'Wheat', 'Mustard'])
        self.assertIn('only the previous crop', result['limitations'])
        self.assertNotIn('financial', result)

    def test_unknown_crop_is_not_given_default_plan(self):
        response = client.post('/api/croprotationplan/generate', json={'previous_crop': 'Unknown'})
        self.assertEqual(response.status_code, 422)


if __name__ == '__main__':
    unittest.main()
