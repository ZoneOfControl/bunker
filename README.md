# Бункер

Android-додаток для онлайн-гри в «Бункер» з друзями. Кімнати за кодом, автоматичний ведучий, сервер — Firebase Realtime Database.

**Встановити:** завантаж [update/Bunker.apk](update/Bunker.apk) і відкрий на телефоні. Далі додаток оновлюється сам.

## Як випустити оновлення
1. Збільш `versionCode` / `versionName` у `app/build.gradle.kts`.
2. Запуш у `main`. GitHub Actions сам збере й підпише APK, покладе його в `update/Bunker.apk` і оновить `update/version.json`.
   Щоб додати текст «що нового» — запусти вручну: **Actions → Release APK → Run workflow**.

Потрібні Secrets (Settings → Secrets and variables → Actions):
`BUNKER_KEYSTORE_BASE64`, `BUNKER_STORE_PASSWORD`, `BUNKER_KEY_PASSWORD`, `BUNKER_SERVER` (адреса Firebase).
Сам ключ `bunker.jks` у репозиторій не додавати.
