import time
from platform_sdk import GamingPlatformSDK, PlatformSDKError

def run_arcade_simulation():
    print("=======================================================")
    print("👾 STARTING GAME (SDK INTEGRATION DEMO) 👾")
    print("=======================================================\n")

    # Date demonstrative (vor trebui adaptate cu date reale din backend-ul vostru)
    GAME_ID = "e42dcfa4-8317-4fe4-a54a-097e12fae5d4" # Pune un UUID valid aici
    USER_DEMO = "test_parola"
    PASS_DEMO = "parola123"
    FRIEND_ID = "cbacec5a-6991-4e93-9d31-9a66497d7771" # UUID-ul altui jucător

    print(f"[*] Se inițializează engine-ul și SDK-ul (Mediul: Local)...")
    sdk = GamingPlatformSDK(game_id=GAME_ID, environment="local")

    try:
        # --- 1. AUTENTIFICARE ---
        print("\n[1/7] Se afișează ecranul principal. Autentificare în curs...")
        sdk.login(USER_DEMO, PASS_DEMO)
        print(f"  ✅ Autentificare reușită! Bine ai venit, {sdk.get_player_name()} (XP: {sdk.get_player_xp()})")

        # --- 2. DESCOPERIRE JOCURI (NOU) ---
        print("\n[2/7] Se descarcă lista de jocuri disponibile din portal...")
        games_data = sdk.list_games(page=1, page_size=5)
        game_list = games_data.get("items", [])
        print(f"  ✅ S-au găsit {len(game_list)} jocuri în categoria 'arcade'.")

        # --- 3. ACTUALIZARE PROFIL (NOU) ---
        print("\n[3/7] Jucătorul își personalizează profilul...")
        nume_nou = "Arcade Master"
        sdk.update_profile(display_name=nume_nou)
        print(f"  ✅ Profil actualizat! Noul tău nume de scenă este: {sdk.get_player_name()}")

        # --- 4. SIMULARE GAMEPLAY & SCOR ---
        print("\n[4/7] Meciul a început! Jucătorul distruge inamicii...")
        time.sleep(1.5)
        print("  🕹️ [GAMEPLAY] Combo x5! +3000 puncte.")
        time.sleep(1.5)
        print("  🕹️ [GAMEPLAY] Boss învins! +5500 puncte.")
        time.sleep(1)
        print("  🕹️ [GAMEPLAY] Game Over.")
        
        scor_final = 8500
        print(f"  Trimitere scor final ({scor_final} pct) către server...")
        sdk.update_player_score(scor_final)
        print("  ✅ Scorul a fost înregistrat cu succes!")

        # --- 5. LEADERBOARD ---
        print("\n[5/7] Se descarcă clasamentul global al jocului...")
        board = sdk.get_leaderboard(limit=3)
        entries = board.get("entries", [])
        if not entries:
            print("  🏆 Niciun scor înregistrat încă.")
        else:
            print("  🏆 TOP 3 JUCĂTORI:")
            for idx, entry in enumerate(entries):
                print(f"     {idx + 1}. {entry.get('username')} - {entry.get('score')} pct")

        # --- 6. ECONOMIE ȘI INVENTAR ---
        print("\n[6/7] Sistemul de recompense: Adăugare monede și verificare inventar...")
        sdk.update_player_coins(150)
        print("  ✅ Ai primit 150 monede pentru performanța ta!")
        
        inventar = sdk.get_inventory()
        print(f"  🎒 Ai {len(inventar)} iteme în inventar.")

        # --- 7. INTERACȚIUNE SOCIALĂ (CADOURI) ---
        print("\n[7/7] Verificăm centrul de notificări (Cadouri primite)...")
        cadouri_primite = sdk.get_received_gifts()
        cadouri_in_asteptare = [c for c in cadouri_primite if c.get("status") == "SENT"]
        
        if cadouri_in_asteptare:
            cadou = cadouri_in_asteptare[0]
            print(f"  🎁 Ai primit un cadou! Îl acceptăm acum...")
            sdk.accept_gift(cadou.get("id"))
            print("  ✅ Cadoul a fost acceptat și adăugat în inventar.")
        else:
            print("  📪 Nu ai cadouri noi.")
            if inventar:
                item_id = inventar[0].get("itemId")
                print(f"  🎁 Trimitem noi un item cadou unui prieten...")
                # Acest apel ar putea eșua dacă FRIEND_ID nu există, dar block-ul try/except va prinde eroarea elegant!
                sdk.send_gift(recipient_id=FRIEND_ID, item_id=item_id, message="Meci bun!")
                print("  ✅ Cadou trimis cu succes!")

    except PlatformSDKError as e:
        # Aici demonstrăm juriului cum SDK-ul protejează jocul de un "Crash" urât.
        print(f"\n❌ [DEFENSIVE HANDLING ACTIVAT] Platforma a returnat o eroare controlată:")
        print(f"   Detalii: {e}")
        print("   Jocul continuă să ruleze normal (nu s-a închis brusc).")
    except Exception as e:
        print(f"\n🚨 [CRITICAL ERROR] Eroare neprevăzută: {e}")

    finally:
        print("\n[*] Se închide aplicația. Delogare...")
        sdk.logout()
        print("  ✅ Sesiune curățată.")
        print("\n=======================================================")
        print("✨ DEMONSTRAȚIE SDK FINALIZATĂ ✨")
        print("=======================================================")

if __name__ == "__main__":
    run_arcade_simulation()