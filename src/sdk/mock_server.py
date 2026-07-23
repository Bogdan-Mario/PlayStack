"""
In-memory mock of the Gaming Platform API (faithful to src/api/openapi.yaml).

Lets you run the SDK with zero backend, database or network. Two ways to use it:

1. Standalone, backing the real SDK on its default `local` URL — handy for the
   live demo when the team's API isn't up yet:

       python mock_server.py
       # serves on http://localhost:8080/v1 ; prints seeded Game ID + credentials

   Then run your existing demo (`python test_sdk.py`) with the printed Game ID.

2. Imported by the pytest suite (test_sdk_mock.py), which starts it in-process
   on an ephemeral port.

It implements only the endpoints the SDK calls.
"""

import json
import socket
import threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse, parse_qs

GAME_ID = "11111111-1111-1111-1111-111111111111"
OTHER_GAME_ID = "22222222-2222-2222-2222-222222222222"


def fresh_state():
    """A clean world. Call reset_state() between tests for isolation."""
    return {
        # username -> (password, player_id)
        "creds": {
            "player_one": ("S3cur3P@ss", "p1"),
            "player_two": ("S3cur3P@ss", "p2"),
        },
        "players": {
            "p1": {"id": "p1", "username": "player_one", "email": "player_one@example.com",
                   "displayName": "Pro Gamer", "avatarUrl": None, "xp": 2500, "level": 3, "coins": 100},
            "p2": {"id": "p2", "username": "player_two", "email": "player_two@example.com",
                   "displayName": None, "avatarUrl": None, "xp": 800, "level": 1, "coins": 0},
        },
        "inventory": {
            "p1": [{"itemId": "item-1", "itemName": "Golden Pawn",
                    "gameId": GAME_ID, "gameName": "Space Raiders", "quantity": 3}],
            "p2": [],
        },
        "scores": {},   # (player_id, game_id) -> score
        "gifts": {},    # gift_id -> gift dict
        "games": [
            {"id": GAME_ID, "name": "Space Raiders", "activeVersion": "1.4.2", "category": "arcade"},
            {"id": OTHER_GAME_ID, "name": "Chess", "activeVersion": "1.0.0", "category": "board"},
        ],
        "gift_seq": 0,
    }


STATE = fresh_state()


def reset_state():
    global STATE
    STATE = fresh_state()


def _token_for(player_id):
    return f"token-{player_id}"


class MockAPIHandler(BaseHTTPRequestHandler):
    def log_message(self, *args):
        pass  # silence per-request logging

    # -- helpers -----------------------------------------------------------
    def _send(self, code, obj=None):
        body = b"" if obj is None else json.dumps(obj).encode()
        self.send_response(code)
        if body:
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        if body:
            self.wfile.write(body)

    def _error(self, code, message, error_code="ERROR"):
        self._send(code, {"code": error_code, "message": message})

    def _body(self):
        length = int(self.headers.get("Content-Length", 0))
        if not length:
            return {}
        return json.loads(self.rfile.read(length).decode())

    def _auth_player(self):
        """Return player_id for a valid Bearer token, else send 401 and return None."""
        header = self.headers.get("Authorization", "")
        if not header.startswith("Bearer "):
            self._error(401, "Missing or invalid authentication token", "UNAUTHORIZED")
            return None
        token = header[len("Bearer "):]
        for pid in STATE["players"]:
            if token == _token_for(pid):
                return pid
        self._error(401, "Missing or invalid authentication token", "UNAUTHORIZED")
        return None

    def _segments(self):
        seg = [s for s in urlparse(self.path).path.strip("/").split("/") if s]
        if seg and seg[0] == "v1":          # strip the /v1 version prefix
            seg = seg[1:]
        return seg

    # -- verbs -------------------------------------------------------------
    def do_POST(self):
        seg = self._segments()
        if seg == ["auth", "login"]:
            return self._login()
        if len(seg) == 3 and seg[0] == "players" and seg[2] == "coins":
            return self._add_coins(seg[1])
        if seg == ["gifts", "send"]:
            return self._send_gift()
        if len(seg) == 3 and seg[0] == "gifts" and seg[2] == "accept":
            return self._accept_gift(seg[1])
        self._error(404, f"No route for POST {self.path}", "NOT_FOUND")

    def do_PUT(self):
        seg = self._segments()
        if len(seg) == 3 and seg[0] == "leaderboard" and seg[2] == "score":
            return self._set_score(seg[1])
        self._error(404, f"No route for PUT {self.path}", "NOT_FOUND")

    def do_PATCH(self):
        seg = self._segments()
        if seg == ["players", "me"]:
            return self._update_profile()
        self._error(404, f"No route for PATCH {self.path}", "NOT_FOUND")

    def do_GET(self):
        seg = self._segments()
        query = parse_qs(urlparse(self.path).query)
        if seg == ["players", "me"]:
            return self._me()
        if seg == ["players", "me", "inventory"]:
            return self._inventory()
        if seg == ["games"]:
            return self._games(query)
        if seg == ["leaderboard"]:
            return self._leaderboard(query)
        if seg == ["gifts", "received"]:
            return self._received_gifts()
        self._error(404, f"No route for GET {self.path}", "NOT_FOUND")

    # -- endpoint implementations -----------------------------------------
    def _login(self):
        body = self._body()
        creds = STATE["creds"].get(body.get("username"))
        if not creds or creds[0] != body.get("password"):
            return self._error(401, "Invalid username or password", "INVALID_CREDENTIALS")
        pid = creds[1]
        self._send(200, {
            "accessToken": _token_for(pid),
            "tokenType": "Bearer",
            "expiresIn": 3600,
            "player": STATE["players"][pid],
        })

    def _me(self):
        pid = self._auth_player()
        if pid is None:
            return
        self._send(200, STATE["players"][pid])

    def _inventory(self):
        pid = self._auth_player()
        if pid is None:
            return
        self._send(200, STATE["inventory"][pid])

    def _update_profile(self):
        pid = self._auth_player()
        if pid is None:
            return
        body = self._body()
        player = STATE["players"][pid]
        if "displayName" in body and len(body["displayName"]) > 64:
            return self._error(400, "displayName too long (max 64)", "VALIDATION_ERROR")
        for field in ("displayName", "avatarUrl"):
            if field in body:
                player[field] = body[field]
        self._send(200, player)

    def _set_score(self, game_id):
        pid = self._auth_player()
        if pid is None:
            return
        if game_id not in {g["id"] for g in STATE["games"]}:
            return self._error(404, "gameId does not match an existing game", "GAME_NOT_FOUND")
        score = self._body().get("score")
        if not isinstance(score, int) or score < 0:
            return self._error(400, "score must be a non-negative integer", "VALIDATION_ERROR")
        STATE["scores"][(pid, game_id)] = score
        self._send(200, {"gameId": game_id, "playerId": pid, "score": score})

    def _add_coins(self, target_id):
        pid = self._auth_player()
        if pid is None:
            return
        if target_id != pid:
            return self._error(403, "You may only add coins to your own balance", "FORBIDDEN")
        if target_id not in STATE["players"]:
            return self._error(404, "Player not found", "PLAYER_NOT_FOUND")
        amount = self._body().get("amount")
        if not isinstance(amount, int) or amount < 1:
            return self._error(400, "amount must be a positive integer", "VALIDATION_ERROR")
        STATE["players"][target_id]["coins"] += amount
        self._send(200, STATE["players"][target_id])

    def _games(self, query):
        if self._auth_player() is None:
            return
        items = STATE["games"]
        category = query.get("category", [None])[0]
        if category:
            items = [g for g in items if g.get("category") == category]
        self._send(200, {
            "items": items,
            "pagination": {"page": 1, "pageSize": 20, "total": len(items)},
        })

    def _leaderboard(self, query):
        if self._auth_player() is None:
            return
        game_id = query.get("gameId", [None])[0]
        limit = int(query.get("limit", ["50"])[0])

        if game_id:
            if game_id not in {g["id"] for g in STATE["games"]}:
                return self._error(404, "gameId does not match an existing game", "GAME_NOT_FOUND")
            rows = [(pid, sc) for (pid, gid), sc in STATE["scores"].items() if gid == game_id]
            period = "all-time"
        else:
            rows = [(pid, p["xp"]) for pid, p in STATE["players"].items()]
            period = query.get("period", ["all-time"])[0]

        rows.sort(key=lambda r: r[1], reverse=True)
        entries = [
            {"rank": i + 1, "playerId": pid,
             "username": STATE["players"][pid]["username"], "score": sc}
            for i, (pid, sc) in enumerate(rows[:limit])
        ]
        self._send(200, {"gameId": game_id, "period": period, "entries": entries})

    def _send_gift(self):
        pid = self._auth_player()
        if pid is None:
            return
        body = self._body()
        recipient = body.get("recipientId")
        item_id = body.get("itemId")
        if recipient == pid:
            return self._error(400, "Cannot gift yourself", "VALIDATION_ERROR")
        if recipient not in STATE["players"]:
            return self._error(404, "Recipient not found", "RECIPIENT_NOT_FOUND")
        owned = next((it for it in STATE["inventory"][pid] if it["itemId"] == item_id), None)
        if owned is None:
            return self._error(404, "Item not found in sender inventory", "ITEM_NOT_FOUND")

        owned["quantity"] -= 1
        if owned["quantity"] <= 0:
            STATE["inventory"][pid].remove(owned)

        STATE["gift_seq"] += 1
        gift_id = f"gift-{STATE['gift_seq']}"
        gift = {
            "id": gift_id, "senderId": pid, "recipientId": recipient,
            "type": "ITEM", "itemId": item_id, "itemName": owned["itemName"],
            "status": "SENT", "sentAt": "2026-06-17T10:00:00Z",
        }
        STATE["gifts"][gift_id] = gift
        self._send(201, gift)

    def _received_gifts(self):
        pid = self._auth_player()
        if pid is None:
            return
        gifts = [g for g in STATE["gifts"].values() if g["recipientId"] == pid]
        self._send(200, gifts)

    def _accept_gift(self, gift_id):
        pid = self._auth_player()
        if pid is None:
            return
        gift = STATE["gifts"].get(gift_id)
        if gift is None:
            return self._error(404, "Gift not found", "GIFT_NOT_FOUND")
        if gift["recipientId"] != pid:
            return self._error(403, "Only the recipient may accept this gift", "FORBIDDEN")
        if gift["status"] == "ACCEPTED":
            return self._error(409, "Gift was already accepted", "ALREADY_ACCEPTED")
        gift["status"] = "ACCEPTED"
        STATE["inventory"][pid].append({
            "itemId": gift["itemId"], "itemName": gift["itemName"],
            "gameId": GAME_ID, "gameName": "Space Raiders", "quantity": 1,
        })
        self._send(200, gift)


def _free_port():
    s = socket.socket()
    s.bind(("127.0.0.1", 0))
    port = s.getsockname()[1]
    s.close()
    return port


def start_mock_server(port=None):
    """Start the mock in a daemon thread. Returns (server, base_url)."""
    if port is None:
        port = _free_port()
    server = ThreadingHTTPServer(("127.0.0.1", port), MockAPIHandler)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    return server, f"http://127.0.0.1:{port}/v1"


if __name__ == "__main__":
    # Serve on 8080 so the SDK's default `local` environment hits us with no changes.
    server, base_url = start_mock_server(port=8080)
    print("Mock Platform API running — point the SDK at environment='local'.")
    print(f"  Base URL    : {base_url}")
    print(f"  Game ID     : {GAME_ID}   (paste into your demo's GAME_ID)")
    print(f"  Credentials : player_one / S3cur3P@ss   (also player_two / S3cur3P@ss)")
    print("\nPress Ctrl+C to stop.")
    try:
        threading.Event().wait()
    except KeyboardInterrupt:
        server.shutdown()
        print("\nStopped.")
