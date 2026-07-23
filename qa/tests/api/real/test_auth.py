"""
Authentication tests — real phase (requires live server at BASE_URL).

Endpoints:
  POST /auth/register   (public)
  POST /auth/login      (public)

Prerequisites:
  - Seed player accounts qa_testuser / qa_testuser2 with known passwords
  - Set BASE_URL in .env or environment
"""

import uuid


class TestLoginReal:
    def test_login_success(self, client):
        r = client.post("/auth/login", json={"username": "qa_testuser", "password": "Qapassword1!"})
        assert r.status_code == 200
        body = r.json()
        assert "accessToken" in body
        assert body["tokenType"] == "Bearer"
        assert "expiresIn" in body
        assert "player" in body
        assert "id" in body["player"]
        assert "username" in body["player"]

    def test_login_wrong_password(self, client):
        r = client.post("/auth/login", json={"username": "qa_testuser", "password": "totallyWRONG"})
        assert r.status_code == 401

    def test_login_unknown_user(self, client):
        r = client.post("/auth/login", json={"username": "nobody_xyz_999", "password": "Qapassword1!"})
        assert r.status_code == 401


class TestRegisterReal:
    def test_register_success(self, client):
        r = client.post("/auth/register", json={
            "username": f"qa_live_{uuid.uuid4().hex[:6]}",
            "email":    f"qa_live_{uuid.uuid4().hex[:6]}@test.com",
            "password": "Qapassword1!"
        })
        assert r.status_code == 201
        body = r.json()
        assert "accessToken" in body
        assert "player" in body
        assert "id" in body["player"]

    def test_register_duplicate_username(self, client):
        r = client.post("/auth/register", json={
            "username": "qa_testuser",
            "email":    "different@test.com",
            "password": "Qapassword1!"
        })
        assert r.status_code == 409

    def test_register_missing_email(self, client):
        r = client.post("/auth/register", json={"username": "qa_noemail", "password": "Qapassword1!"})
        assert r.status_code == 400

    def test_register_username_too_short(self, client):
        r = client.post("/auth/register", json={
            "username": "ab",
            "email":    "short@test.com",
            "password": "Qapassword1!"
        })
        assert r.status_code == 400

    def test_register_password_too_short(self, client):
        r = client.post("/auth/register", json={
            "username": "qa_shortpass",
            "email":    "shortpass@test.com",
            "password": "abc123"
        })
        assert r.status_code == 400


class TestTokenEnforcementReal:
    def test_no_token_returns_401(self, client, player_id):
        r = client.get(f"/players/{player_id}/profile")
        assert r.status_code == 401

    def test_garbage_token_returns_401(self, client, player_id):
        r = client.get(
            f"/players/{player_id}/profile",
            headers={"Authorization": "Bearer this.is.not.valid"}
        )
        assert r.status_code == 401

    def test_valid_token_grants_access(self, authed_client, player_id):
        r = authed_client.get(f"/players/{player_id}/profile")
        assert r.status_code == 200
