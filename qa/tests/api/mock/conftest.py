"""
Mock phase never talks to a real server, so it must never depend on
BASE_URL from .env — that's the live API URL, used only by the real phase.
This overrides the session-scoped `client` fixture from the parent conftest
with one pinned to the same localhost URL the respx mocks in this folder use.
"""

import httpx
import pytest

MOCK_BASE_URL = "http://localhost:8080/v1"


@pytest.fixture(scope="session")
def client():
    with httpx.Client(base_url=MOCK_BASE_URL, timeout=10.0) as c:
        yield c
