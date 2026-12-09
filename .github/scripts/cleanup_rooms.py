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
    # Лише кімнати, створені понад LOBBY_HOURS тому: суворіші правила бази
    # дозволяють читати /rooms тільки таким запитом (і він не тягне свіжі кімнати).
    # Запас 10 хв: якщо годинник машини трохи поспішає, база не відхилить запит.
    cutoff = int(now_ms - LOBBY_HOURS * 3_600_000 - 600_000)
    query = urllib.parse.urlencode({"orderBy": '"created"', "endAt": str(cutoff)})
    try:
        rooms = json.loads(request("GET", f"{base}/rooms.json?{query}") or "null") or {}
    except urllib.error.HTTPError as e:
        if e.code != 400:
            raise
        # Старі правила без ".indexOn": ["created"] — читаємо всі кімнати
        print("У правилах немає індексу за created, читаю всі кімнати")
        rooms = json.loads(request("GET", f"{base}/rooms.json") or "null") or {}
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
