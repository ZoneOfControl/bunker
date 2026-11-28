# Бункер

Android-додаток для онлайн-гри в «Бункер» з друзями. Кімнати за кодом, автоматичний ведучий, сервер — Firebase Realtime Database.

**Встановити:** завантаж [update/Bunker.apk](update/Bunker.apk) і відкрий на телефоні. Далі додаток оновлюється сам.

## Як випустити оновлення
1. Збільш `versionCode` / `versionName` у `app/build.gradle.kts`.
2. Збери: `./gradlew assembleRelease -PbunkerServer=<адреса Firebase>` (потрібен ключ `app/bunker.jks`, його немає в репозиторії).
3. Поклади APK у `update/Bunker.apk`, онови `update/version.json` (той самий `versionCode`) і запуш у `main`.
