# Legacy services

These are earlier standalone implementations retained for reference and compatibility with existing deployments. The current Python API entry point is `../krishi-ai-api/main.py`. Moving a service here does not automatically migrate its models, datasets, configuration, or external deployments.

- `krishi-ai-apis/`: earlier combined Flask API.
- `crop-rotation-api/`: standalone crop rotation API.
- `disease-prediction-api/`: standalone disease prediction API.
- `irrigation-api/`: standalone irrigation API.
- `krishi-ai-chatbot/`: earlier chatbot service.

Run a legacy service from its own directory if it is still needed, and update external deployment paths that previously pointed to its old location.
