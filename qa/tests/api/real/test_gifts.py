"""
Gift sending tests — real phase (requires live server at BASE_URL).

Endpoint:
  POST /gifts/send → 201 Gift | 400 | 401 | 404 | 422

Prerequisites:
  - Seed player accounts qa_testuser / qa_testuser2
"""


class TestSendGiftReal:
    def test_send_coins_gift(self, authed_client, player_id, player_id_2):
        r = authed_client.post("/gifts/send", json={
            "recipientId": player_id_2,
            "type":        "coins",
            "amount":      10,
            "message":     "test gift"
        })
        assert r.status_code == 201
        body = r.json()
        assert body["senderId"]    == player_id
        assert body["recipientId"] == player_id_2
        assert body["status"]      == "pending"
        assert body["type"]        == "coins"
        assert body["amount"]      == 10

    def test_send_gift_no_token(self, client, player_id_2):
        r = client.post("/gifts/send", json={
            "recipientId": player_id_2, "type": "coins", "amount": 10
        })
        assert r.status_code == 401

    def test_send_gift_recipient_not_found(self, authed_client):
        r = authed_client.post("/gifts/send", json={
            "recipientId": "00000000-0000-0000-0000-000000000000",
            "type":        "coins",
            "amount":      10
        })
        assert r.status_code == 404

    def test_send_gift_amount_zero(self, authed_client, player_id_2):
        r = authed_client.post("/gifts/send", json={
            "recipientId": player_id_2, "type": "coins", "amount": 0
        })
        assert r.status_code == 400

    def test_send_item_gift_missing_item_id(self, authed_client, player_id_2):
        r = authed_client.post("/gifts/send", json={
            "recipientId": player_id_2, "type": "item", "amount": 1
        })
        assert r.status_code == 400
