"""
Games catalog tests — mock phase (no server required).

Endpoints:
  GET  /games   → 200 GameList | 401
  POST /games   → 201 Game | 400 | 401 | 403  (admin/CMS only)
"""

import httpx
import respx

BASE = "http://localhost:8080/v1"

MOCK_GAME = {
    "id":           "aaa00000-e89b-12d3-a456-426614174000",
    "name":         "Space Raiders",
    "description":  "An arcade shooter",
    "category":     "arcade",
    "thumbnailUrl": "https://example.com/thumb.png",
    "published":    True,
    "createdAt":    "2026-06-16T10:00:00Z"
}

MOCK_GAME_LIST = {
    "items":      [MOCK_GAME],
    "pagination": {"page": 1, "pageSize": 20, "total": 1}
}


class TestListGamesMock:
    @respx.mock
    def test_list_games_success(self, client):
        respx.get(f"{BASE}/games").mock(return_value=httpx.Response(200, json=MOCK_GAME_LIST))
        r = client.get("/games", headers={"Authorization": "Bearer mock-token"})
        assert r.status_code == 200
        body = r.json()
        assert "items"      in body
        assert "pagination" in body
        assert isinstance(body["items"], list)

    @respx.mock
    def test_list_games_pagination_shape(self, client):
        respx.get(f"{BASE}/games").mock(return_value=httpx.Response(200, json=MOCK_GAME_LIST))
        r = client.get("/games", headers={"Authorization": "Bearer mock-token"})
        pagination = r.json()["pagination"]
        assert "page"     in pagination
        assert "pageSize" in pagination
        assert "total"    in pagination

    @respx.mock
    def test_list_games_no_token(self, client):
        respx.get(f"{BASE}/games").mock(return_value=httpx.Response(401, json={
            "code": "UNAUTHORIZED", "message": "Missing or invalid authentication token"
        }))
        r = client.get("/games")
        assert r.status_code == 401

    @respx.mock
    def test_list_games_category_filter(self, client):
        respx.get(f"{BASE}/games").mock(return_value=httpx.Response(200, json=MOCK_GAME_LIST))
        r = client.get("/games", params={"category": "arcade"}, headers={"Authorization": "Bearer mock-token"})
        assert r.status_code == 200
        for game in r.json()["items"]:
            assert game["category"] == "arcade"

    @respx.mock
    def test_create_game_regular_player_forbidden(self, client):
        respx.post(f"{BASE}/games").mock(return_value=httpx.Response(403, json={
            "code": "FORBIDDEN", "message": "Authenticated but not allowed to perform this action"
        }))
        r = client.post(
            "/games",
            json={"name": "Hack Game", "category": "action"},
            headers={"Authorization": "Bearer mock-regular-player-token"}
        )
        assert r.status_code == 403
