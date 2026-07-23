import requests
from typing import Any, Dict, List, Optional

class PlatformSDKError(Exception):
    """Excepția de bază pentru toate erorile generate de SDK."""
    pass

class PlatformAuthError(PlatformSDKError):
    """Aruncată când token-ul JWT lipsește, este invalid sau a expirat (HTTP 401)."""
    pass

class PlatformPermissionError(PlatformSDKError):
    """Aruncată când acțiunea nu este permisă pentru rolul curent (HTTP 403)."""
    pass

class PlatformResourceNotFoundError(PlatformSDKError):
    """Aruncată când o resursă (joc, jucător, item, cadou) nu există (HTTP 404)."""
    pass

class PlatformValidationError(PlatformSDKError):
    """Aruncată pentru date invalide sau conflicte în baza de date (HTTP 400, 409)."""
    pass

class PlatformNetworkError(PlatformSDKError):
    """Aruncată când există probleme de conectivitate (timeout, server offline, lipsă internet)."""
    pass

class GamingPlatformSDK:
    # Timeout implicit (secunde) pentru orice cerere de rețea, ca să nu blocăm bucla jocului.
    DEFAULT_TIMEOUT: int = 10

    def __init__(self, game_id: str, environment: str = "local") -> None:
        """
        Inițializează SDK-ul conform serverelor din specificația OpenAPI.
        """
        if not game_id:
            raise PlatformValidationError("game_id este obligatoriu la inițializarea SDK-ului.")

        self.game_id: str = game_id

        servers: Dict[str, str] = {
            "production": "https://api.example.com/v1",
            "staging": "https://staging-api.example.com/v1",
            "local": "https://engraving-venture-coziness.ngrok-free.dev/v1"
        }

        # Selectează URL-ul valid în funcție de mediu
        self.base_url: str = servers.get(environment, servers["local"])

        # Refolosește o conexiune TCP existentă pentru eficiență sporită
        self.session: requests.Session = requests.Session()

        # Specifică serverului că datele trimise și acceptate sunt în format JSON
        self.session.headers.update({
            "Content-Type": "application/json",
            "Accept": "application/json"
        })

        # Starea sesiunii curente a jucătorului
        self.access_token: Optional[str] = None
        self.current_player_id: Optional[str] = None

        # Memorie cache locală pentru a preveni latența de rețea în bucla jocului
        self._cached_player_info: Optional[Dict[str, Any]] = None

    def _safe_message(self, response: requests.Response) -> str:
        """
        Extrage mesajul de eroare din corpul răspunsului fără a presupune că este JSON.
        Un proxy/ingress poate întoarce HTML la 404/502, caz în care .json() ar arunca
        o excepție ce ar masca eroarea reală.
        """
        try:
            return response.json().get("message", response.text)
        except ValueError:
            return response.text or f"HTTP {response.status_code}"

    def _handle_response(self, response: requests.Response) -> None:
        """
        Metodă privată ajutătoare pentru maparea codurilor HTTP brute
        în excepții specifice platformei noastre.
        """
        if response.status_code == 400:
            raise PlatformValidationError(f"Cerere invalidă (400): {self._safe_message(response)}")
        elif response.status_code == 401:
            raise PlatformAuthError(f"Sesiune neautorizată (401): {self._safe_message(response)}")
        elif response.status_code == 403:
            raise PlatformPermissionError(f"Acțiune interzisă (403): {self._safe_message(response)}")
        elif response.status_code == 404:
            raise PlatformResourceNotFoundError(f"Resursă negăsită (404): {self._safe_message(response)}")
        elif response.status_code == 409:
            raise PlatformValidationError(f"Conflict de date (409): {self._safe_message(response)}")

        # Pentru orice alt cod de eroare HTTP (ex: 500 Internal Server Error)
        response.raise_for_status()

    def _request(self, method: str, path: str, *, auth: bool = True, **kwargs: Any) -> Any:
        """
        Punct unic de intrare pentru toate apelurile HTTP: verifică autentificarea,
        aplică timeout-ul implicit și traduce erorile în excepțiile platformei.
        Întoarce corpul JSON deserializat (sau None pentru răspunsuri fără corp, ex: 204).
        """
        if auth and not self.access_token:
            raise PlatformAuthError("Jucătorul nu este autentificat.")

        try:
            response = self.session.request(
                method,
                f"{self.base_url}{path}",
                timeout=self.DEFAULT_TIMEOUT,
                **kwargs
            )
        except requests.exceptions.Timeout:
            # Prinde strict timeout-ul de 10 secunde
            raise PlatformNetworkError("Eroare: Timpul de așteptare a expirat (Timeout). Serverul este supraîncărcat sau offline.")
        except requests.exceptions.ConnectionError:
            # Prinde situațiile în care serverul e oprit sau nu există internet
            raise PlatformNetworkError("Eroare de conexiune: Nu se poate stabili o legătură cu platforma de gaming.")
        except requests.exceptions.RequestException as e:
            # Prinde orice altă eroare generică a bibliotecii requests
            raise PlatformNetworkError(f"Eroare de rețea fatală: {str(e)}")
    
        self._handle_response(response)
        return response.json() if response.content else None

    def login(self, username: str, password: str) -> Dict[str, Any]:
        """
        Autentifică un jucător existent și salvează token-ul pentru cererile viitoare.
        """
        if not username or not password:
            raise PlatformValidationError("Username-ul și parola sunt obligatorii.")

        payload: Dict[str, str] = {"username": username, "password": password}
        # Endpoint public: nu cere un token existent.
        data: Dict[str, Any] = self._request("POST", "/auth/login", auth=False, json=payload)
        self._store_auth(data)
        return data

    def _store_auth(self, data: Dict[str, Any]) -> None:
        """
        Extrage token-ul și identificatorii, configurând antetul de securitate.
        """
        token: Optional[str] = data.get("accessToken")
        if token:
            self.access_token = token
            self.session.headers.update({"Authorization": f"Bearer {token}"})

        player: Optional[Dict[str, Any]] = data.get("player")
        if player:
            self.current_player_id = player.get("id")
            # Pre-populăm cache-ul instantaneu pentru a economisi un apel de profil
            self._cached_player_info = player

    def logout(self) -> bool:
        """
        Deconectează jucătorul curent și curăță complet starea locală a sesiunii.
        """
        self.access_token = None
        self.current_player_id = None
        self._cached_player_info = None

        # Elimină complet header-ul de autorizare din sesiune
        self.session.headers.pop("Authorization", None)
        return True

    def _get_player_info(self) -> Dict[str, Any]:
        """
        Returnează informațiile de profil. Folosește memoria cache dacă este disponibilă.
        """
        if not self.access_token:
            raise PlatformAuthError("Jucătorul nu este autentificat.")

        if self._cached_player_info is None:
            self._cached_player_info = self._request("GET", "/players/me")

        return self._cached_player_info

    def get_player_username(self) -> str:
        """Returnează username-ul jucătorului autentificat."""
        return self._get_player_info().get("username", "")

    def get_player_name(self) -> str:
        """Returnează numele afișat (displayName) al jucătorului."""
        return self._get_player_info().get("displayName") or self.get_player_username()

    def get_player_email(self) -> str:
        """Returnează adresa de email a jucătorului."""
        return self._get_player_info().get("email", "")

    def get_player_xp(self) -> int:
        """Returnează punctele de experiență (XP) ale jucătorului."""
        return int(self._get_player_info().get("xp", 0))

    def update_profile(self, display_name: Optional[str] = None,
                       avatar_url: Optional[str] = None) -> Dict[str, Any]:
        """
        Actualizează profilul jucătorului curent (PATCH /players/me).
        Doar câmpurile furnizate (non-None) sunt trimise; restul rămân neschimbate.
        """
        body: Dict[str, str] = {}
        if display_name is not None:
            body["displayName"] = display_name
        if avatar_url is not None:
            body["avatarUrl"] = avatar_url
        if not body:
            raise PlatformValidationError("Trebuie furnizat cel puțin un câmp de actualizat.")

        # Serverul întoarce profilul actualizat -> împrospătăm cache-ul (evităm staleness).
        self._cached_player_info = self._request("PATCH", "/players/me", json=body)
        return self._cached_player_info

    def update_player_score(self, score: int) -> Dict[str, Any]:
        """
        Suprascrie scorul jucătorului curent pentru jocul setat în SDK.
        Conform contractului OpenAPI, apelul realizează un overwrite complet (fără keep highest).
        """
        if score < 0:
            raise PlatformValidationError("Scorul nu poate fi negativ.")

        payload: Dict[str, int] = {"score": score}
        return self._request("PUT", f"/leaderboard/{self.game_id}/score", json=payload)

    def update_player_coins(self, coins: int) -> Dict[str, Any]:
        """
        Adaugă monede în balanța jucătorului identificat prin ID.
        """
        if coins <= 0:
            raise PlatformValidationError("Numărul de monede adăugate trebuie să fie pozitiv.")

        payload: Dict[str, int] = {"amount": coins}
        # Serverul întoarce profilul actualizat (cu noua balanță) -> împrospătăm cache-ul.
        self._cached_player_info = self._request(
            "POST", f"/players/{self.current_player_id}/coins", json=payload
        )
        return self._cached_player_info

    def get_leaderboard(self, limit: int = 50, global_rank: bool = False, period: str = "all-time") -> Dict[str, Any]:
        """
        Prelucrează clasamentul general sau specific jocului curent.
        """
        params: Dict[str, Any] = {"limit": limit}

        if not global_rank:
            params["gameId"] = self.game_id
        else:
            params["period"] = period

        return self._request("GET", "/leaderboard", params=params)

    def get_inventory(self) -> List[Dict[str, Any]]:
        """
        Returnează lista completă de iteme deținute de jucătorul curent în inventar.
        """
        # Contractul returnează un array de inventory items direct
        return self._request("GET", "/players/me/inventory")

    def list_games(self, page: int = 1, page_size: int = 20, category: Optional[str] = None) -> Dict[str, Any]:
        """
        Listează catalogul de jocuri (paginat). Util pentru ca un joc să-și
        descopere la pornire gameId-ul jocului înregistrat în prealabil prin
        portalul de developer. Provizionarea jocurilor se face din portal,
        nu din SDK.
        """
        params: Dict[str, Any] = {"page": page, "pageSize": page_size}
        if category:
            params["category"] = category
        return self._request("GET", "/games", params=params)

    def send_gift(self, recipient_id: str, item_id: str, message: str = "") -> Dict[str, Any]:
        """
        Trimite un item deținut ca și cadou către un alt jucător din sistem.
        """
        if not recipient_id or not item_id:
            raise PlatformValidationError("recipient_id și item_id sunt parametri obligatorii.")

        payload: Dict[str, Any] = {
            "recipientId": recipient_id,
            "type": "ITEM",
            "itemId": item_id
        }
        if message:
            payload["message"] = message

        return self._request("POST", "/gifts/send", json=payload)

    def get_received_gifts(self) -> List[Dict[str, Any]]:
        """
        Aduce istoricul cadourilor primite de jucătorul autentificat (inclusiv cele pending).
        """
        return self._request("GET", "/gifts/received")

    def accept_gift(self, gift_id: str) -> Dict[str, Any]:
        """
        Schimbă statusul unui cadou primit din SENT în ACCEPTED, adăugând item-ul în inventar.
        """
        if not gift_id:
            raise PlatformValidationError("gift_id-ul este obligatoriu pentru acceptare.")

        return self._request("POST", f"/gifts/{gift_id}/accept")
