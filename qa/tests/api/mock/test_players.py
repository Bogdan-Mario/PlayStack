"""
Player profile tests — mock phase (no server required).

Endpoints:
  GET   /players/{id}/profile   → 200 PlayerProfile | 401 | 404
  PATCH /players/{id}/profile   → 200 PlayerProfile | 400 | 401 | 403 | 404
"""

import httpx
import respx

BASE     = "http://localhost:8080/v1"
FAKE_ID  = "123e4567-e89b-12d3-a456-426614174000"
OTHER_ID = "999e4567-e89b-12d3-a456-426614174999"

MOCK_PROFILE = {
    "id":          FAKE_ID,
    "username":    "qa_testuser",
    "email":       "qa@test.com",
    "displayName": "QA Player",
    "avatarUrl":   "https://example.com/avatar.png",
    "level":       1,
    "coins":       100,
    "createdAt":   "2026-06-16T10:00:00Z"
}


class TestGetProfileMock:
    @respx.mock
    def test_get_profile_success(self, client):
        respx.get(f"{BASE}/players/{FAKE_ID}/profile").mock(
            return_value=httpx.Response(200, json=MOCK_PROFILE)
        )
        r = client.get(f"/players/{FAKE_ID}/profile", headers={"Authorization": "Bearer mock-token"})
        assert r.status_code == 200
        body = r.json()
        assert "id"       in body
        assert "username" in body

    @respx.mock
    def test_get_profile_shape(self, client):
        respx.get(f"{BASE}/players/{FAKE_ID}/profile").mock(
            return_value=httpx.Response(200, json=MOCK_PROFILE)
        )
        r = client.get(f"/players/{FAKE_ID}/profile", headers={"Authorization": "Bearer mock-token"})
        body = r.json()
        assert isinstance(body["level"], int) and body["level"] >= 1
        assert isinstance(body["coins"], int) and body["coins"] >= 0

    @respx.mock
    def test_get_profile_no_token(self, client):
        respx.get(f"{BASE}/players/{FAKE_ID}/profile").mock(return_value=httpx.Response(401, json={
            "code": "UNAUTHORIZED", "message": "Missing or invalid authentication token"
        }))
        r = client.get(f"/players/{FAKE_ID}/profile")
        assert r.status_code == 401

    @respx.mock
    def test_get_profile_not_found(self, client):
        nonexistent = "00000000-0000-0000-0000-000000000000"
        respx.get(f"{BASE}/players/{nonexistent}/profile").mock(return_value=httpx.Response(404, json={
            "code": "NOT_FOUND", "message": "Resource not found"
        }))
        r = client.get(f"/players/{nonexistent}/profile", headers={"Authorization": "Bearer mock-token"})
        assert r.status_code == 404


class TestPatchProfileMock:
    @respx.mock
    def test_patch_display_name(self, client):
        updated = {**MOCK_PROFILE, "displayName": "Updated Name"}
        respx.patch(f"{BASE}/players/{FAKE_ID}/profile").mock(
            return_value=httpx.Response(200, json=updated)
        )
        r = client.patch(
            f"/players/{FAKE_ID}/profile",
            json={"displayName": "Updated Name"},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 200
        assert r.json()["displayName"] == "Updated Name"

    @respx.mock
    def test_patch_avatar_url(self, client):
        new_url = "https://example.com/new-avatar.png"
        updated = {**MOCK_PROFILE, "avatarUrl": new_url}
        respx.patch(f"{BASE}/players/{FAKE_ID}/profile").mock(
            return_value=httpx.Response(200, json=updated)
        )
        r = client.patch(
            f"/players/{FAKE_ID}/profile",
            json={"avatarUrl": new_url},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 200
        assert r.json()["avatarUrl"] == new_url

    @respx.mock
    def test_patch_other_player_forbidden(self, client):
        respx.patch(f"{BASE}/players/{OTHER_ID}/profile").mock(return_value=httpx.Response(403, json={
            "code": "FORBIDDEN", "message": "Authenticated but not allowed to perform this action"
        }))
        r = client.patch(
            f"/players/{OTHER_ID}/profile",
            json={"displayName": "Hacker"},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 403

    @respx.mock
    def test_patch_no_token(self, client):
        respx.patch(f"{BASE}/players/{FAKE_ID}/profile").mock(return_value=httpx.Response(401, json={
            "code": "UNAUTHORIZED", "message": "Missing or invalid authentication token"
        }))
        r = client.patch(f"/players/{FAKE_ID}/profile", json={"displayName": "Ghost"})
        assert r.status_code == 401
