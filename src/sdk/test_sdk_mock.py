"""
Pytest suite for GamingPlatformSDK, run against the in-memory mock_server.

No backend needed:
    pip install requests pytest
    pytest src/sdk/test_sdk_mock.py -v
"""

from unittest.mock import patch

import pytest
from urllib3 import Timeout

import mock_server
from mock_server import GAME_ID, start_mock_server, reset_state
from platform_sdk import (
    GamingPlatformSDK,
    PlatformAuthError,
    PlatformPermissionError,
    PlatformResourceNotFoundError,
    PlatformValidationError,
    PlatformNetworkError,
)


# --------------------------------------------------------------------------- #
# Fixtures
# --------------------------------------------------------------------------- #
@pytest.fixture(scope="session")
def base_url():
    server, url = start_mock_server()
    yield url
    server.shutdown()


@pytest.fixture(autouse=True)
def _reset():
    reset_state()
    yield


def make_sdk(base_url, game_id=GAME_ID):
    sdk = GamingPlatformSDK(game_id=game_id, environment="local")
    sdk.base_url = base_url   # point the real SDK at the mock instead of localhost:8080
    return sdk


@pytest.fixture
def sdk(base_url):
    return make_sdk(base_url)


@pytest.fixture
def logged_in(sdk):
    sdk.login("player_one", "S3cur3P@ss")
    return sdk


# --------------------------------------------------------------------------- #
# Auth
# --------------------------------------------------------------------------- #
def test_login_success_stores_token_and_player(sdk):
    data = sdk.login("player_one", "S3cur3P@ss")
    assert data["accessToken"]
    assert sdk.access_token == data["accessToken"]
    assert sdk.current_player_id == "p1"
    assert sdk.session.headers["Authorization"] == f"Bearer {data['accessToken']}"


def test_login_wrong_password_raises_auth_error(sdk):
    with pytest.raises(PlatformAuthError):
        sdk.login("player_one", "wrong-password")


def test_login_empty_args_validated_locally(sdk):
    with pytest.raises(PlatformValidationError):
        sdk.login("", "")


def test_protected_call_without_login_raises_auth_error(sdk):
    with pytest.raises(PlatformAuthError):
        sdk.get_player_xp()


def test_logout_clears_session(logged_in):
    assert logged_in.logout() is True
    assert logged_in.access_token is None
    assert "Authorization" not in logged_in.session.headers
    with pytest.raises(PlatformAuthError):
        logged_in.get_player_xp()


# --------------------------------------------------------------------------- #
# Profile reads + caching
# --------------------------------------------------------------------------- #
def test_profile_getters(logged_in):
    assert logged_in.get_player_username() == "player_one"
    assert logged_in.get_player_name() == "Pro Gamer"
    assert logged_in.get_player_email() == "player_one@example.com"
    assert logged_in.get_player_xp() == 2500


def test_display_name_falls_back_to_username(base_url):
    sdk = make_sdk(base_url)
    sdk.login("player_two", "S3cur3P@ss")  # player_two has no displayName
    assert sdk.get_player_name() == "player_two"


def test_update_profile_changes_display_name_and_refreshes_cache(logged_in):
    updated = logged_in.update_profile(display_name="Speedrunner")
    assert updated["displayName"] == "Speedrunner"
    # cache is fresh: the getter reflects the new value without another round-trip
    assert logged_in.get_player_name() == "Speedrunner"


def test_update_profile_only_sends_provided_fields(logged_in):
    logged_in.update_profile(avatar_url="https://img/new.png")
    profile = logged_in._get_player_info()
    assert profile["avatarUrl"] == "https://img/new.png"
    assert profile["displayName"] == "Pro Gamer"   # untouched


def test_update_profile_with_no_fields_validated_locally(logged_in):
    with pytest.raises(PlatformValidationError):
        logged_in.update_profile()


def test_update_profile_without_login_raises_auth_error(sdk):
    with pytest.raises(PlatformAuthError):
        sdk.update_profile(display_name="Nope")


# --------------------------------------------------------------------------- #
# Score + coins
# --------------------------------------------------------------------------- #
def test_update_score(logged_in):
    result = logged_in.update_player_score(8500)
    assert result == {"gameId": GAME_ID, "playerId": "p1", "score": 8500}


def test_negative_score_validated_locally(logged_in):
    with pytest.raises(PlatformValidationError):
        logged_in.update_player_score(-1)


def test_update_coins_returns_fresh_profile_and_refreshes_cache(logged_in):
    profile = logged_in.update_player_coins(50)
    assert profile["coins"] == 150                      # 100 seeded + 50
    assert logged_in._get_player_info()["coins"] == 150  # cache refreshed, no stale read


def test_non_positive_coins_validated_locally(logged_in):
    with pytest.raises(PlatformValidationError):
        logged_in.update_player_coins(0)


# --------------------------------------------------------------------------- #
# Leaderboard + games + inventory
# --------------------------------------------------------------------------- #
def test_per_game_leaderboard_ranks_by_score(base_url):
    p1 = make_sdk(base_url); p1.login("player_one", "S3cur3P@ss")
    p2 = make_sdk(base_url); p2.login("player_two", "S3cur3P@ss")
    p1.update_player_score(8500)
    p2.update_player_score(9900)

    board = p1.get_leaderboard(limit=10)
    assert board["gameId"] == GAME_ID
    assert [e["username"] for e in board["entries"]] == ["player_two", "player_one"]
    assert board["entries"][0]["rank"] == 1


def test_global_leaderboard_ranks_by_xp(logged_in):
    board = logged_in.get_leaderboard(global_rank=True)
    assert board["gameId"] is None
    assert board["entries"][0]["username"] == "player_one"  # 2500 xp > 800 xp


def test_list_games_and_category_filter(logged_in):
    assert logged_in.list_games()["pagination"]["total"] == 2
    arcade = logged_in.list_games(category="arcade")
    assert [g["name"] for g in arcade["items"]] == ["Space Raiders"]


def test_get_inventory(logged_in):
    inv = logged_in.get_inventory()
    assert len(inv) == 1
    assert inv[0]["itemName"] == "Golden Pawn"


# --------------------------------------------------------------------------- #
# Gifting flow + error mapping
# --------------------------------------------------------------------------- #
def test_full_gift_flow(base_url):
    sender = make_sdk(base_url); sender.login("player_one", "S3cur3P@ss")
    recipient = make_sdk(base_url); recipient.login("player_two", "S3cur3P@ss")

    gift = sender.send_gift(recipient_id="p2", item_id="item-1", message="GG!")
    assert gift["status"] == "SENT"

    received = recipient.get_received_gifts()
    assert len(received) == 1 and received[0]["id"] == gift["id"]

    accepted = recipient.accept_gift(gift["id"])
    assert accepted["status"] == "ACCEPTED"
    assert any(it["itemId"] == "item-1" for it in recipient.get_inventory())


def test_send_gift_unknown_recipient_raises_not_found(logged_in):
    with pytest.raises(PlatformResourceNotFoundError):
        logged_in.send_gift(recipient_id="does-not-exist", item_id="item-1")


def test_send_gift_missing_args_validated_locally(logged_in):
    with pytest.raises(PlatformValidationError):
        logged_in.send_gift(recipient_id="", item_id="")


def test_accept_someone_elses_gift_raises_permission_error(base_url):
    sender = make_sdk(base_url); sender.login("player_one", "S3cur3P@ss")
    recipient = make_sdk(base_url); recipient.login("player_two", "S3cur3P@ss")
    gift = sender.send_gift(recipient_id="p2", item_id="item-1")
    with pytest.raises(PlatformPermissionError):       # sender (not recipient) tries to accept
        sender.accept_gift(gift["id"])


def test_accept_unknown_gift_raises_not_found(logged_in):
    with pytest.raises(PlatformResourceNotFoundError):
        logged_in.accept_gift("gift-does-not-exist")


def test_add_coins_to_another_player_raises_permission_error(logged_in):
    logged_in.current_player_id = "p2"   # tamper: try to credit a different player
    with pytest.raises(PlatformPermissionError):
        logged_in.update_player_coins(10)

# --------------------------------------------------------------------------- #
# Network Resilience & Timeouts (Defensive Handling)
# --------------------------------------------------------------------------- #
def test_network_timeout_raises_platform_network_error(logged_in):
    """Verifică dacă o întârziere masivă a serverului (Timeout) nu crapă jocul, ci aruncă eroarea custom."""
    # Înlocuim temporar funcția 'request' cu una care dă direct Timeout
    with patch('requests.Session.request', side_effect=Timeout):
        with pytest.raises(PlatformNetworkError) as exc_info:
            # Încercăm să facem un apel care normal ar funcționa (dar forțăm refresh la cache ca să iasă pe rețea)
            logged_in._get_player_info(force_refresh=True)
            
        assert "Timpul de așteptare a expirat" in str(exc_info.value)


def test_network_connection_error_raises_platform_network_error(logged_in):
    """Verifică dacă un server complet oprit (sau lipsa netului) e prins elegant."""
    # Simulăm imposibilitatea de a stabili o conexiune TCP
    with patch('requests.Session.request', side_effect=ConnectionError):
        with pytest.raises(PlatformNetworkError) as exc_info:
            logged_in.get_leaderboard()
            
        assert "Eroare de conexiune" in str(exc_info.value)


def test_unreachable_custom_port_raises_platform_network_error():
    """Un test practic (fără mock): indicăm SDK-ul către un port complet mort (ex: 9999)."""
    # Nu folosim base_url (mock_server), ci un port care sigur nu ascultă nimic
    broken_sdk = GamingPlatformSDK(game_id=GAME_ID, environment="local")
    broken_sdk.base_url = "http://localhost:9999/v1" 
    broken_sdk.access_token = "token_fals" # By-pass la validarea internă a tokenului
    
    with pytest.raises(PlatformNetworkError) as exc_info:
        broken_sdk.get_leaderboard()
        
    assert "Eroare de conexiune" in str(exc_info.value)
