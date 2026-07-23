"""
Games catalog tests — real phase (requires live server at BASE_URL).

Endpoints:
  GET  /games   → 200 GameList | 401
  POST /games   → 201 Game | 400 | 401 | 403  (admin/CMS only)
"""


class TestListGamesReal:
    def test_list_games_success(self, authed_client):
        r = authed_client.get("/games")
        assert r.status_code == 200
        body = r.json()
        assert "items"      in body
        assert "pagination" in body
        assert isinstance(body["items"], list)

    def test_list_games_pagination_shape(self, authed_client):
        r = authed_client.get("/games")
        p = r.json()["pagination"]
        assert "page" in p and "pageSize" in p and "total" in p

    def test_list_games_pagesize_respected(self, authed_client):
        r = authed_client.get("/games", params={"pageSize": 1})
        assert r.status_code == 200
        assert len(r.json()["items"]) <= 1

    def test_list_games_category_filter(self, authed_client):
        r = authed_client.get("/games", params={"category": "arcade"})
        assert r.status_code == 200
        for game in r.json()["items"]:
            assert game["category"] == "arcade"

    def test_list_games_no_token(self, client):
        r = client.get("/games")
        assert r.status_code == 401

    def test_create_game_regular_player_forbidden(self, authed_client):
        r = authed_client.post("/games", json={"name": "Hack Game", "category": "action"})
        assert r.status_code == 403
