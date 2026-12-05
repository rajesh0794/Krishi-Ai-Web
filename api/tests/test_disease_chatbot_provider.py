from types import SimpleNamespace
from unittest.mock import Mock

import pytest

from disease_chatbot import service


def test_uses_openrouter_and_passes_context(monkeypatch):
    create = Mock(return_value=SimpleNamespace(choices=[SimpleNamespace(message=SimpleNamespace(content="Check the leaves."))]))
    client = SimpleNamespace(chat=SimpleNamespace(completions=SimpleNamespace(create=create)))
    monkeypatch.setattr(service, "get_openrouter_client", lambda: client)
    monkeypatch.setattr(service, "get_groq_client", lambda: None)

    assert service._reply("What should I do?", {"plant": "Rose"}) == "Check the leaves."
    assert "Rose" in create.call_args.kwargs["messages"][0]["content"]


def test_unavailable_providers_raise(monkeypatch):
    monkeypatch.setattr(service, "get_openrouter_client", lambda: None)
    monkeypatch.setattr(service, "get_groq_client", lambda: None)
    with pytest.raises(RuntimeError, match="temporarily unavailable"):
        service._reply("Help", {})
