"""
Player profile tests — real phase (requires live server at BASE_URL).

Endpoints:
  GET   /players/{id}/profile   → 200 PlayerProfile | 401 | 404
  PATCH /players/{id}/profile   → 200 PlayerProfile | 400 | 401 | 403 | 404
"""

import uuid


class TestGetProfileReal:
    def test_get_own_profile(self, authed_client, player_id):
        r = authed_client.get(f"/players/{player_id}/profile")
        assert r.status_code == 200
        body = r.json()
        assert body["id"] == player_id
        assert "username" in body
        assert isinstance(body.get("level", 1), int)
        assert isinstance(body.get("coins", 0), int)

    def test_get_profile_no_token(self, client, player_id):
        r = client.get(f"/players/{player_id}/profile")
        assert r.status_code == 401

    def test_get_profile_not_found(self, authed_client):
        r = authed_client.get("/players/00000000-0000-0000-0000-000000000000/profile")
        assert r.status_code == 404


class TestPatchProfileReal:
    def test_patch_display_name(self, authed_client, player_id):
        new_name = f"QA Player {uuid.uuid4().hex[:4]}"
        r = authed_client.patch(f"/players/{player_id}/profile", json={"displayName": new_name})
        assert r.status_code == 200
        assert r.json()["displayName"] == new_name

    def test_patch_reflects_on_get(self, authed_client, player_id):
        new_name = f"Verified {uuid.uuid4().hex[:4]}"
        authed_client.patch(f"/players/{player_id}/profile", json={"displayName": new_name})
        r = authed_client.get(f"/players/{player_id}/profile")
        assert r.json()["displayName"] == new_name

    def test_patch_other_player_forbidden(self, authed_client, player_id_2):
        r = authed_client.patch(f"/players/{player_id_2}/profile", json={"displayName": "Hacker"})
        assert r.status_code == 403

    def test_patch_no_token(self, client, player_id):
        r = client.patch(f"/players/{player_id}/profile", json={"displayName": "Ghost"})
        assert r.status_code == 401
