"""
Authentication tests — mock phase (no server required).

Endpoints:
  POST /auth/register   (public)
  POST /auth/login      (public)
"""

import httpx
import respx
import uuid

BASE = "http://localhost:8080/v1"


class TestLoginMock:
    @respx.mock
    def test_login_success(self, client):
        respx.post(f"{BASE}/auth/login").mock(return_value=httpx.Response(200, json={
            "accessToken": "mock-jwt-token",
            "tokenType":   "Bearer",
            "expiresIn":   3600,
            "player": {
                "id":       "123e4567-e89b-12d3-a456-426614174000",
                "username": "qa_testuser"
            }
        }))
        r = client.post("/auth/login", json={"username": "qa_testuser", "password": "Qapassword1!"})
        assert r.status_code == 200
        body = r.json()
        assert "accessToken" in body
        assert body["tokenType"] == "Bearer"
        assert "player" in body
        assert "id" in body["player"]

    @respx.mock
    def test_login_wrong_password(self, client):
        respx.post(f"{BASE}/auth/login").mock(return_value=httpx.Response(401, json={
            "code": "UNAUTHORIZED", "message": "Invalid credentials"
        }))
        r = client.post("/auth/login", json={"username": "qa_testuser", "password": "totallyWRONG"})
        assert r.status_code == 401

    @respx.mock
    def test_login_unknown_user(self, client):
        respx.post(f"{BASE}/auth/login").mock(return_value=httpx.Response(401, json={
            "code": "UNAUTHORIZED", "message": "Invalid credentials"
        }))
        r = client.post("/auth/login", json={"username": "nobody_xyz_999", "password": "Qapassword1!"})
        assert r.status_code == 401


class TestRegisterMock:
    @respx.mock
    def test_register_success(self, client):
        respx.post(f"{BASE}/auth/register").mock(return_value=httpx.Response(201, json={
            "accessToken": "mock-jwt-token",
            "tokenType":   "Bearer",
            "expiresIn":   3600,
            "player": {
                "id":       "223e4567-e89b-12d3-a456-426614174001",
                "username": "qa_newplayer"
            }
        }))
        r = client.post("/auth/register", json={
            "username": "qa_newplayer",
            "email":    "qa_new@test.com",
            "password": "Qapassword1!"
        })
        assert r.status_code == 201
        body = r.json()
        assert "accessToken" in body
        assert "player" in body

    @respx.mock
    def test_register_duplicate_username(self, client):
        respx.post(f"{BASE}/auth/register").mock(return_value=httpx.Response(409, json={
            "code": "CONFLICT", "message": "Username or email already in use"
        }))
        r = client.post("/auth/register", json={
            "username": "qa_testuser",
            "email":    "other@test.com",
            "password": "Qapassword1!"
        })
        assert r.status_code == 409

    @respx.mock
    def test_register_missing_email(self, client):
        respx.post(f"{BASE}/auth/register").mock(return_value=httpx.Response(400, json={
            "code": "BAD_REQUEST", "message": "The request payload is invalid."
        }))
        r = client.post("/auth/register", json={"username": "qa_noemail", "password": "Qapassword1!"})
        assert r.status_code == 400

    @respx.mock
    def test_register_username_too_short(self, client):
        respx.post(f"{BASE}/auth/register").mock(return_value=httpx.Response(400, json={
            "code": "BAD_REQUEST", "message": "The request payload is invalid."
        }))
        r = client.post("/auth/register", json={
            "username": "ab",
            "email":    "short@test.com",
            "password": "Qapassword1!"
        })
        assert r.status_code == 400

    @respx.mock
    def test_register_password_too_short(self, client):
        respx.post(f"{BASE}/auth/register").mock(return_value=httpx.Response(400, json={
            "code": "BAD_REQUEST", "message": "The request payload is invalid."
        }))
        r = client.post("/auth/register", json={
            "username": "qa_shortpass",
            "email":    "shortpass@test.com",
            "password": "abc123"
        })
        assert r.status_code == 400


class TestTokenEnforcementMock:
    @respx.mock
    def test_no_token_returns_401(self, client):
        fake_id = "123e4567-e89b-12d3-a456-426614174000"
        respx.get(f"{BASE}/players/{fake_id}/profile").mock(return_value=httpx.Response(401, json={
            "code": "UNAUTHORIZED", "message": "Missing or invalid authentication token"
        }))
        r = client.get(f"/players/{fake_id}/profile")
        assert r.status_code == 401

    @respx.mock
    def test_garbage_token_returns_401(self, client):
        fake_id = "123e4567-e89b-12d3-a456-426614174000"
        respx.get(f"{BASE}/players/{fake_id}/profile").mock(return_value=httpx.Response(401, json={
            "code": "UNAUTHORIZED", "message": "Missing or invalid authentication token"
        }))
        r = client.get(
            f"/players/{fake_id}/profile",
            headers={"Authorization": "Bearer this.is.not.valid"}
        )
        assert r.status_code == 401
