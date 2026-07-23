"""
Leaderboard tests — mock phase (no server required).

Endpoint:
  GET /leaderboard → 200 Leaderboard | 401
"""

import httpx
import respx
import os

BASE         = "http://localhost:8080/v1"
TEST_GAME_ID = os.getenv("TEST_GAME_ID", "aaa00000-e89b-12d3-a456-426614174000")

MOCK_LEADERBOARD = {
    "gameId": TEST_GAME_ID,
    "period": "all-time",
    "entries": [
        {"rank": 1, "playerId": "pid-001", "username": "top_player",  "score": 9850},
        {"rank": 2, "playerId": "pid-002", "username": "qa_testuser", "score": 7200},
    ]
}


class TestLeaderboardMock:
    @respx.mock
    def test_get_leaderboard_success(self, client):
        respx.get(f"{BASE}/leaderboard").mock(return_value=httpx.Response(200, json=MOCK_LEADERBOARD))
        r = client.get("/leaderboard", headers={"Authorization": "Bearer mock-token"})
        assert r.status_code == 200
        body = r.json()
        assert "entries" in body
        assert isinstance(body["entries"], list)

    @respx.mock
    def test_leaderboard_entry_shape(self, client):
        respx.get(f"{BASE}/leaderboard").mock(return_value=httpx.Response(200, json=MOCK_LEADERBOARD))
        r = client.get("/leaderboard", headers={"Authorization": "Bearer mock-token"})
        entries = r.json()["entries"]
        assert len(entries) > 0
        entry = entries[0]
        assert "rank"     in entry
        assert "playerId" in entry
        assert "username" in entry
        assert "score"    in entry
        assert isinstance(entry["rank"],  int) and entry["rank"] >= 1
        assert isinstance(entry["score"], int)

    @respx.mock
    def test_leaderboard_no_token(self, client):
        respx.get(f"{BASE}/leaderboard").mock(return_value=httpx.Response(401, json={
            "code": "UNAUTHORIZED", "message": "Missing or invalid authentication token"
        }))
        r = client.get("/leaderboard")
        assert r.status_code == 401

    @respx.mock
    def test_leaderboard_period_filter(self, client):
        weekly = {**MOCK_LEADERBOARD, "period": "weekly"}
        respx.get(f"{BASE}/leaderboard").mock(return_value=httpx.Response(200, json=weekly))
        r = client.get("/leaderboard", params={"period": "weekly"}, headers={"Authorization": "Bearer mock-token"})
        assert r.status_code == 200
        assert r.json()["period"] == "weekly"

    @respx.mock
    def test_leaderboard_limit_filter(self, client):
        one_entry = {**MOCK_LEADERBOARD, "entries": [MOCK_LEADERBOARD["entries"][0]]}
        respx.get(f"{BASE}/leaderboard").mock(return_value=httpx.Response(200, json=one_entry))
        r = client.get("/leaderboard", params={"limit": 1}, headers={"Authorization": "Bearer mock-token"})
        assert r.status_code == 200
        assert len(r.json()["entries"]) <= 1

    @respx.mock
    def test_leaderboard_game_id_filter(self, client):
        respx.get(f"{BASE}/leaderboard").mock(return_value=httpx.Response(200, json=MOCK_LEADERBOARD))
        r = client.get("/leaderboard", params={"gameId": TEST_GAME_ID}, headers={"Authorization": "Bearer mock-token"})
        assert r.status_code == 200
        assert r.json()["gameId"] == TEST_GAME_ID
