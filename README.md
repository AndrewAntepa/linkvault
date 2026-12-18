# LinkVault

**LinkVault** — локальный менеджер ссылок, статей и GitHub-репозиториев для разработчика. Приложение работает по принципу **offline-first**: все данные хранятся на устройстве, а сеть используется только для обогащения метаданных и фоновой проверки обновлений.

## Возможности

- **Сохранение ссылок**
  - Ручное добавление URL.
  - Приём ссылок из других приложений через системное меню «Поделиться» (`ACTION_SEND`).
  - Типы ресурсов: `GITHUB_REPO`, `ARTICLE`, `DOCS`, `TOOL`, `VIDEO`, `OTHER`.
  - Статусы чтения: `UNREAD`, `READING`, `ARCHIVED`.
  - Избранное и личные заметки.

- **Автопарсинг метаданных**
  - **GitHub:** название, описание, язык, звёзды, топики, дата последнего push, последний релиз и `README.md`, который кэшируется для офлайн-чтения.
  - **Обычные страницы:** `<title>`, OpenGraph/meta-описание, favicon и домен через Jsoup.
  - Краткая выжимка о назначении GitHub-проекта на русском языке: первый осмысленный абзац README переводится через MyMemory и сохраняется локально.
  - Если сеть или парсер недоступны, сама ссылка всё равно сохраняется.

- **Организация и поиск**
  - Теги с many-to-many связями.
  - Коллекции (тематические папки).
  - Мгновенный локальный поиск по заголовку, URL, заметкам, описанию, выжимке, README и тегам.
  - Фильтры по типу, статусу, избранному, тегу и коллекции.

- **Трекер обновлений GitHub**
  - Ручная проверка и периодическая фоновая проверка через WorkManager (каждые 12 часов, только при наличии сети).
  - Отслеживание нового релиза или свежего push.
  - Бейдж «Update» в списке, сброс бейджа при открытии карточки.
  - Локальные уведомления (можно отключить в настройках).

- **Резервное копирование**
  - Экспорт всех ссылок, тегов и коллекций в JSON через Android Storage Access Framework.
  - Импорт JSON с подтверждением замены текущих данных.

## Технологии

- **Язык:** Kotlin, Coroutines, Flow
- **UI:** Jetpack Compose, Material 3, Navigation Compose
- **Архитектура:** Clean Architecture + MVVM (UDF / StateFlow)
- **Локальная БД:** Room + KSP
- **Настройки:** Jetpack DataStore Preferences
- **DI:** Hilt
- **Сеть и парсинг:** OkHttp, Kotlinx Serialization, Jsoup
- **Фоновая работа:** WorkManager + Hilt Worker
- **Тесты:** JUnit 4, kotlinx-coroutines-test, MockK, MockWebServer
- **CI:** GitHub Actions

## Архитектура

```text
com.linkvault/
├── domain/   # Чистый Kotlin: модели, правила, интерфейсы, use-cases
├── data/     # Room, DataStore, GitHub/HTML клиенты, WorkManager, репозитории
├── ui/       # Compose-экраны, ViewModel'и, навигация, тема
└── di/       # Hilt-модули
```

Ключевые принципы:

1. `domain` не зависит от Android, Room, OkHttp, Jsoup и UI.
2. UI читает данные из Room через `Flow`; сетевые ошибки не блокируют сохранение ссылки.
3. У каждого экрана единый иммутабельный `UiState` и `StateFlow` во ViewModel.
4. Тесты парсеров не обращаются в реальный интернет — используется MockWebServer или моки.

## Требования

- **JDK 21**
- **Android SDK** с `compileSdk = 36`
- Android Studio (рекомендуется) или только Gradle Wrapper
- Windows, macOS или Linux

Проверьте, что Android SDK найден. При необходимости создайте `local.properties`:

```properties
sdk.dir=C\:\\Users\\<user>\\AppData\\Local\\Android\\Sdk
```

`local.properties` не коммитится в репозиторий.

## Сборка и запуск

### Windows (PowerShell)

```powershell
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-21.0.13.103-hotspot"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"

.\gradlew.bat testDebugUnitTest assembleDebug
```

### macOS / Linux

```bash
export JAVA_HOME=/path/to/jdk-21
export ANDROID_HOME=$HOME/Android/Sdk

./gradlew testDebugUnitTest assembleDebug
```

Готовый debug APK:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Установка на подключённое устройство:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Тесты

```bash
./gradlew testDebugUnitTest
```

В проекте **130 unit-тестов**: парсеры GitHub API и HTML на MockWebServer, извлечение и перевод README-выжимки, use-case обогащения, трекер обновлений, JSON-бэкап, фильтры и ViewModel'и.

CI workflow `.github/workflows/ci.yml` запускает тесты и сборку debug APK на каждый push в `main` и pull request.

## Настройки и сеть

- **GitHub Token** (опционально) — увеличивает лимит GitHub REST API и позволяет получать приватные данные, если у токена есть соответствующие права. Токен хранится локально в DataStore.
- **Уведомления** — локальный канал для сообщений о новых релизах и push.
- **MyMemory** — бесплатный внешний API, который используется только для перевода короткой выжимки README на русский. При недоступности API показывается исходное описание репозитория.
- **Собственного сервера нет.** Все ссылки, теги, коллекции, заметки и кэш README находятся в локальной базе Room.

## Ограничения

- Без GitHub Token возможны ограничения rate limit публичного GitHub API.
- Бесплатный лимит MyMemory может быть исчерпан; в этом случае русская выжимка не создаётся, но README и описание сохраняются.
- Импорт JSON заменяет текущие ссылки, теги и коллекции.
- Для фоновых уведомлений на Android 13+ требуется разрешение `POST_NOTIFICATIONS`.

## Статус

Реализованы все этапы роадмапа:

1. Каркас проекта, Compose + Material 3, Room, Hilt, CI.
2. CRUD ссылок, теги, коллекции, поиск и фильтры.
3. Share Sheet для сохранения ссылок из других приложений.
4. Автопарсинг HTML и GitHub, кэширование README и настройки.
5. Трекер обновлений GitHub и экспорт/импорт JSON.
6. Русская выжимка README в карточке ссылки.
