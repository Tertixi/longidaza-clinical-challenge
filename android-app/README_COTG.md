# Лонгидаза: проверь себя — Android v2.0

Проект для Code On The Go и для облачной сборки GitHub Actions.

## Параметры
- Kotlin 2.0.21 + Compose Compiler Gradle Plugin 2.0.21
- AGP 8.7.2, Gradle 8.9, JDK 17
- Compose BOM 2024.12.01, Material 3
- compileSdk/targetSdk 35, minSdk 26, arm64-v8a
- Нет INTERNET permission, рекламы, аналитики, БД или внешних сетевых ресурсов во время работы.

## CoGo
1. Открой папку `android-app` как отдельный проект.
2. Выбери JDK 17 и Android SDK Platform 35.
3. Синхронизируй Gradle, затем нажми Run.
4. Стандартная команда: `./gradlew :app:assembleDebug`.
5. Для CoGo с ABI flavor используй вариант сборки, показанный в настройках CoGo.

## Облачная сборка
В репозитории есть workflow `.github/workflows/build-android-apk.yml`. При push в ветку `android-app-v1` он собирает Debug APK и прикрепляет его к GitHub Actions как artifact `LongidazaQuiz-debug-apk`.

## Медицинская оговорка
Квиз образовательный и не заменяет консультацию врача. Разделы про возраст 12–18 лет, путь введения, хранение и отдельные ограничения относятся к суппозиториям; для лиофилизата действует отдельная инструкция.

## Pixel Expedition (v2.1)
- Изометрическая сетка 18 × 18, процедурная пиксельная отрисовка Compose Canvas.
- Tap-to-move, три моба, автоатака, HP, частицы, лут и minimap с Fog of War.
- Прогресс мира (уровень, опыт, осколки и победы) сохраняется локально.
- Полное техническое описание: docs/TDD_PIXEL_EXPEDITION.md.

Это одиночный офлайн-прототип, а не сетевой MMO-клиент. Фиксированные 60 FPS не заявляются без профилирования на физическом устройстве.


## CRPG art pipeline
- Assets in `app/src/main/assets` are local Base64 PNG files decoded to ARGB_8888 bitmaps at runtime: forest scene, village scene and 8-direction sprite atlas.
- Sprite atlas: 8 facing columns × 4 animation frames × 3 archetypes (ranger, medic, beholder), 32×40 px frames; nearest-neighbour scaling preserves crisp edges.
- Tile projection uses a 2:1 isometric ratio. Actors are depth-sorted by Y then X. The world is an offline single-player prototype.


## CRPG art bundle
The APK packages local Base64 PNG files under `app/src/main/assets`: `forest_scene_png.b64`, `village_scene_png.b64`, `sprite_atlas_png.b64`. They are decoded locally to ARGB_8888 bitmaps at startup; runtime network access is not required. Sprite atlas has 8 facing columns × 4 frames × 3 archetypes. Base tile projection: 64×32 px.

- HUD follows the CRPG reference: parchment/stone hotbar with gold borders, bottom-right circular minimap, bottom-left dialogue/event line, location toggle for forest/village.
