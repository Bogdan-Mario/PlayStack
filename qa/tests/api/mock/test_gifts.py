"""
Gift sending tests — mock phase (no server required).

Endpoint:
  POST /gifts/send → 201 Gift | 400 | 401 | 404 | 422
"""

import httpx
import respx

BASE      = "http://localhost:8080/v1"
SENDER_ID = "123e4567-e89b-12d3-a456-426614174000"
RECIP_ID  = "456e4567-e89b-12d3-a456-426614174001"

MOCK_GIFT = {
    "id":          "gift-uuid-001",
    "senderId":    SENDER_ID,
    "recipientId": RECIP_ID,
    "type":        "coins",
    "amount":      50,
    "message":     "Nice match!",
    "status":      "pending",
    "sentAt":      "2026-06-16T10:00:00Z"
}


class TestSendGiftMock:
    @respx.mock
    def test_send_coins_gift(self, client):
        respx.post(f"{BASE}/gifts/send").mock(return_value=httpx.Response(201, json=MOCK_GIFT))
        r = client.post(
            "/gifts/send",
            json={"recipientId": RECIP_ID, "type": "coins", "amount": 50, "message": "Nice match!"},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 201
        body = r.json()
        assert "id"          in body
        assert "senderId"    in body
        assert "recipientId" in body
        assert "type"        in body
        assert "status"      in body

    @respx.mock
    def test_send_gift_status_is_pending(self, client):
        respx.post(f"{BASE}/gifts/send").mock(return_value=httpx.Response(201, json=MOCK_GIFT))
        r = client.post(
            "/gifts/send",
            json={"recipientId": RECIP_ID, "type": "coins", "amount": 10},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.json()["status"] == "pending"

    @respx.mock
    def test_send_gift_no_token(self, client):
        respx.post(f"{BASE}/gifts/send").mock(return_value=httpx.Response(401, json={
            "code": "UNAUTHORIZED", "message": "Missing or invalid authentication token"
        }))
        r = client.post("/gifts/send", json={"recipientId": RECIP_ID, "type": "coins", "amount": 10})
        assert r.status_code == 401

    @respx.mock
    def test_send_gift_recipient_not_found(self, client):
        nonexistent = "00000000-0000-0000-0000-000000000000"
        respx.post(f"{BASE}/gifts/send").mock(return_value=httpx.Response(404, json={
            "code": "NOT_FOUND", "message": "Recipient player not found"
        }))
        r = client.post(
            "/gifts/send",
            json={"recipientId": nonexistent, "type": "coins", "amount": 10},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 404

    @respx.mock
    def test_send_gift_amount_below_minimum(self, client):
        respx.post(f"{BASE}/gifts/send").mock(return_value=httpx.Response(400, json={
            "code": "BAD_REQUEST", "message": "The request payload is invalid."
        }))
        r = client.post(
            "/gifts/send",
            json={"recipientId": RECIP_ID, "type": "coins", "amount": 0},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 400

    @respx.mock
    def test_send_item_gift_missing_item_id(self, client):
        respx.post(f"{BASE}/gifts/send").mock(return_value=httpx.Response(400, json={
            "code": "BAD_REQUEST", "message": "itemId is required when type is item"
        }))
        r = client.post(
            "/gifts/send",
            json={"recipientId": RECIP_ID, "type": "item", "amount": 1},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 400

    @respx.mock
    def test_send_gift_insufficient_balance(self, client):
        respx.post(f"{BASE}/gifts/send").mock(return_value=httpx.Response(422, json={
            "code": "UNPROCESSABLE", "message": "Insufficient balance or gift not allowed"
        }))
        r = client.post(
            "/gifts/send",
            json={"recipientId": RECIP_ID, "type": "coins", "amount": 999999},
            headers={"Authorization": "Bearer mock-token"}
        )
        assert r.status_code == 422
