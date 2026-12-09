"""Видаляє старі кімнати з Firebase Realtime Database.

Кімната вважається покинутою, якщо від останньої активності минуло:
  * лобі або фінал — понад LOBBY_HOURS годин;
  * партія в процесі — понад GAME_HOURS годин.
Остання активність — найпізніше з `created` і позначок `seen/<id>`
(їх ставлять версії з перепідключенням; старі версії — лише `created`).

Запуск: BUNKER_SERVER=https://...firebaseio.com python cleanup_rooms.py [--dry-run]
"""
import json
import os
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

LOBBY_HOURS = 24
GAME_HOURS = 48


def request(method, url):
    req = urllib.request.Request(url, method=method)
    with urllib.request.urlopen(req, timeout=60) as r:
        return r.read().decode("utf-8")


PAGE = 100  # правила бази дозволяють читати кімнати лише по 100 за запит


def fetch_old_rooms(base, cutoff):
    """Кімнати, створені раніше за cutoff, сторінками по PAGE (за полем created)."""
    rooms, start = {}, None
    for _ in range(1000):
        params = {"orderBy": '"created"', "endAt": str(cutoff), "limitToFirst": str(PAGE)}
        if start is not None:
            params["startAt"] = str(start)
        page = json.loads(request("GET", f"{base}/rooms.json?{urllib.parse.urlencode(params)}") or "null") or {}
        new = {k: v for k, v in page.items() if k not in rooms}
        rooms.update(page)
        if len(page) < PAGE or not new:
            break
        start = max((v.get("created") for v in page.values()
                     if isinstance(v, dict) and isinstance(v.get("created"), (int, float))), default=None)
        if start is None:
            break
    return rooms


def last_activity(room):
    times = []
    if isinstance(room.get("created"), (int, float)):
        times.append(room["created"])
    seen = room.get("seen")
    if isinstance(seen, dict):
        times += [v for v in seen.values() if isinstance(v, (int, float))]
    return max(times) if times else 0


def main():
    base = os.environ.get("BUNKER_SERVER", "").strip().rstrip("/")
    if not base:
        sys.exit("Немає адреси бази: секрет BUNKER_SERVER порожній")
    if not base.startswith("http"):
        base = "https://" + base
    dry = "--dry-run" in sys.argv

    now_ms = time.time() * 1000
    # Запас 10 хв: якщо годинник машини трохи поспішає, база не відхилить запит.
    cutoff = int(now_ms - LOBBY_HOURS * 3_600_000 - 600_000)
    rooms = fetch_old_rooms(base, cutoff)
    deleted = kept = 0
    for code, room in rooms.items():
        if not isinstance(room, dict):
            room = {}
        age_h = (now_ms - last_activity(room)) / 3_600_000
        limit = GAME_HOURS if room.get("status") == "game" else LOBBY_HOURS
        if age_h > limit:
            print(f"{'[перевірка] ' if dry else ''}видаляю {code}: {room.get('status', '?')}, без активності {age_h:.0f} год")
            if not dry:
                request("DELETE", f"{base}/rooms/{code}.json")
            deleted += 1
        else:
            kept += 1
    print(f"Видалено: {deleted}, лишилось: {kept}")


if __name__ == "__main__":
    main()
