"""
Leaderboard tests — real phase (requires live server at BASE_URL).

Endpoint:
  GET /leaderboard → 200 Leaderboard | 401

Prerequisites:
  - Set TEST_GAME_ID in .env after seeding a game
"""

class TestLeaderboardReal:
    def test_get_leaderboard_success(self, authed_client):
        r = authed_client.get("/leaderboard")
        assert r.status_code == 200
        body = r.json()
        assert "entries" in body
        assert isinstance(body["entries"], list)

    def test_leaderboard_entry_shape(self, authed_client):
        r = authed_client.get("/leaderboard")
        entries = r.json()["entries"]
        if entries:
            e = entries[0]
            assert "rank"     in e
            assert "playerId" in e
            assert "username" in e
            assert "score"    in e

    def test_leaderboard_no_token(self, client):
        r = client.get("/leaderboard")
        assert r.status_code == 401

    def test_leaderboard_period_weekly(self, authed_client):
        r = authed_client.get("/leaderboard", params={"period": "weekly"})
        assert r.status_code == 200
        assert r.json().get("period") == "weekly"

    def test_leaderboard_limit_respected(self, authed_client):
        r = authed_client.get("/leaderboard", params={"limit": 3})
        assert r.status_code == 200
        assert len(r.json()["entries"]) <= 3

    def test_leaderboard_game_filter(self, authed_client, game_id):
        r = authed_client.get("/leaderboard", params={"gameId": game_id})
        assert r.status_code == 200
        assert r.json().get("gameId") == game_id
