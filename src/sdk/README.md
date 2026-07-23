# SDK — Setup & Usage

## Install

Since the SDK is distributed as a local Python module, you only need to install the standard HTTP client dependency and include the script in your project:

```bash
pip install requests
```

## Testing your integration (no backend needed)

A new team can write and validate their integration before the real API is even up. The SDK ships with an in-memory mock of the Platform API (`mock_server.py`) and a pytest suite:

```bash
pip install requests pytest
python3 -m pytest test_sdk_mock.py -v      # runs the SDK against the mock, end to end
```

To drive your own code against the mock, run it standalone — it serves on `localhost:8080` (the SDK's `local` environment) and prints a seeded Game ID + test credentials:

```bash
python3 mock_server.py
```

## Usage

```python
from platform_sdk import GamingPlatformSDK, PlatformSDKError, PlatformResourceNotFoundError

# 1. Your game is registered once via the Developer portal, which gives you a Game ID.
#    Initialize the SDK with it and authenticate the player
#    (the JWT token is stored automatically on every login).
GAME_ID = "your-game-uuid-here"  # from the Developer portal; or resolve it via sdk.list_games()
sdk = GamingPlatformSDK(game_id=GAME_ID, environment="local")
sdk.login("player_one", "S3cur3P@ss")

# 2. Read the player's profile (cached after the first call)
print(f"Welcome back, {sdk.get_player_name()}! Current XP: {sdk.get_player_xp()}")

# 3. Update the player's profile (e.g. from an in-game settings screen)
sdk.update_profile(display_name="Speedrunner")

# 4. Submit a score safely using the custom exceptions
try:
    sdk.update_player_score(8500)
    print("Score submitted successfully!")
except PlatformResourceNotFoundError:
    print("Error: The configured Game ID does not exist on the server.")
except PlatformSDKError as e:
    print(f"Platform error occurred: {e}")

# 5. Read the leaderboard for this specific game
top_players = sdk.get_leaderboard(limit=10)
print(top_players["entries"])

# 6. Check inventory and send a gift to a friend
inventory = sdk.get_inventory()
if inventory:
    item_to_gift = inventory[0]["itemId"]
    try:
        sdk.send_gift(recipient_id="friend-uuid-123", item_id=item_to_gift, message="GG!")
        print("Gift sent successfully!")
    except PlatformResourceNotFoundError:
        print("Recipient or item not found — nothing was sent.")

# 7. Securely clear the session
sdk.logout()
```

## What it covers

- Game Discovery: (list_games) Resolve your game's ID at boot from the catalog. Games are registered once in the Developer portal; the SDK consumes the resulting Game ID rather than provisioning games itself.

- Authentication & Session Management: (login, logout) Automatically stores and attaches the JWT Bearer token to all subsequent HTTP requests.

- Context-Aware Scoring: (update_player_score) Game developers only provide the score; the SDK automatically routes it to the correct gameId provided during initialization.

- Player Profile (read & update): (get_player_name, get_player_xp, get_player_email, update_profile) Reads are fetched once and memoized locally to avoid redundant API calls during the game loop; update_profile (displayName / avatarUrl) writes through and refreshes the cache so reads stay fresh.

- In-Game Economy & Social: (update_player_coins, get_inventory, send_gift) Safely updates the player's coin balance with built-in validation and provides full support for player-to-player item trading.

- Defensive Error Handling: Uses a custom exception hierarchy — PlatformAuthError (401), PlatformPermissionError (403), PlatformResourceNotFoundError (404), PlatformValidationError (400/409), all subclasses of PlatformSDKError — to absorb raw HTTP errors. A built-in request timeout prevents a stalled server from freezing the game loop, and error bodies are parsed defensively (non-JSON responses won't crash the SDK).
