from fastapi.testclient import TestClient

from main import create_app


def test_unhandled_errors_do_not_expose_exception_details():
    app = create_app()

    @app.get('/test-unhandled-error')
    def fail():
        raise RuntimeError('sensitive provider detail')

    client = TestClient(app, raise_server_exceptions=False)
    response = client.get('/test-unhandled-error')

    assert response.status_code == 500
    assert response.json() == {'detail': 'An internal error occurred.'}
