# AGENTS.md — LinkVault (Android)

Этот файл содержит обязательные инструкции для ИИ-агента (OpenCode). Следуй им при любых изменениях в репозитории.

## 1. О проекте
**LinkVault** — полностью автономное (offline-first, без собственного сервера) Android-приложение для разработчика: личный менеджер ссылок, статей и GitHub-репозиториев с автопарсингом метаданных и README, тегами, коллекциями и фоновым отслеживанием обновлений.

### Ключевая функциональность
1. **Быстрое сохранение и Share Sheet:**
   - Ручное добавление URL + приём ссылок из любых приложений через системное меню Android «Поделиться» (`Intent.ACTION_SEND`).
   - Типы ресурсов: `GITHUB_REPO`, `ARTICLE`, `DOCS`, `TOOL`, `VIDEO`, `OTHER`.
   - Статусы чтения (`UNREAD`, `READING`, `ARCHIVED`), избранное (`isFavorite`), личные заметки (`notes`).
2. **Автопарсинг прямо на устройстве (Enrichment):**
   - **GitHub-репозитории** (через GitHub REST API, с опциональным личным `GitHub Token` в настройках): название, описание, язык, звёзды (`stars`), топики, дата последнего обновления/релиза (`pushed_at`, `latestRelease`) и текст `README.md` (кэшируется локально для оффлайн-чтения).
   - **Обычные ссылки/статьи** (через OkHttp + Jsoup): `<title>`, OpenGraph/meta `description`, `favicon` и домен.
3. **Организация и поиск:**
   - **Теги** (many-to-many, быстрый фильтр, автопредложение тегов из GitHub topics).
   - **Коллекции** (тематические папки, например «Kotlin», «Architecture», «Read Later»).
   - Мгновенный локальный поиск по заголовку, URL, заметкам и README.
4. **Трекер обновлений (Update Tracker):**
   - Ручная и фоновая периодическая проверка (`WorkManager`) сохранённых GitHub-репозиториев на новые релизы или свежие коммиты.
   - Бейдж «Есть обновления» (`hasUpdates`) + опциональное локальное уведомление Android.
5. **Резервное копирование:**
   - Экспорт и импорт всей базы ссылок, тегов и коллекций в JSON через стандартный Android Storage Access Framework (SAF).

## 2. Окружение и технологический стек

### Локальное окружение (Windows)
- **JDK 21:** `C:\Users\andre\.jdks\ms-21.0.13.0.2` (используй явно через `JAVA_HOME`, так как в системном PATH может быть Java 8).
- **Сборка:** Gradle Wrapper (`./gradlew.bat` / `./gradlew`), Kotlin DSL (`build.gradle.kts`), Version Catalog (`gradle/libs.versions.toml`).
- **Android SDK:** проверь наличие `ANDROID_HOME` или `%LOCALAPPDATA%\Android\Sdk` (и `local.properties`). Если Android SDK не найден — остановись и сообщи пользователю.

### Технологический стек
- **Язык:** Kotlin (Coroutines + Flow)
- **UI:** Jetpack Compose, Material 3 (тёмная тема по умолчанию + поддержка системной темы), Navigation Compose
- **Рендеринг Markdown:** лёгкая Compose-библиотека (или кастомный парсер) для локального просмотра `README.md`
- **Локальная БД:** Room (SQLite) с KSP (без KAPT)
- **Настройки:** Jetpack DataStore (Preferences)
- **Сеть и парсинг:** OkHttp + Kotlinx Serialization (для GitHub API) + Jsoup (для HTML-метаданных)
- **Фоновые задачи:** WorkManager
- **DI:** Hilt (или Koin — выбери один и используй последовательно во всём проекте)
- **Тестирование:** JUnit 4/5, MockK, `kotlinx-coroutines-test`, OkHttp `MockWebServer` (для тестов парсеров без реального интернета)

## 3. Архитектура и ограничения

### Структура пакетов (`app/src/main/java/com/linkvault/`)
Приложение строится по **Clean Architecture + MVVM (UDF / StateFlow)**:
```text
com.linkvault/
├── domain/          # Чистый Kotlin: модели, бизнес-правила, интерфейсы репозиториев и парсеров, use-cases
├── data/            # Room (entities, DAO, DB), DataStore, GitHub/HTML клиенты, реализации репозиториев, WorkManager
├── ui/              # Jetpack Compose экраны, ViewModel (StateFlow), компоненты, навигация, тема
└── di/              # Модули внедрения зависимостей
```

### Жёсткие архитектурные правила
1. **Чистый `domain`:** пакет `domain` НЕ имеет права зависеть от `android.*`, `androidx.*`, Room, OkHttp, Jsoup и `ui`. Только чистый Kotlin и `kotlinx.coroutines`.
2. **Offline-First:** UI всегда читает данные из локальной БД (`Flow` из Room). Ошибка сети при парсинге никогда не должна мешать сохранить саму ссылку.
3. **Никакого реального интернета в тестах:** все тесты парсеров GitHub и HTML обязаны использовать `MockWebServer` или моки.
4. **Чистота UI-состояний:** каждый экран имеет единый иммутабельный `UiState` и `StateFlow` во `ViewModel`.

## 4. Правила разработки (Workflow)

1. **Вертикальные срезы:** каждую фичу реализуй целиком:
   `domain (модель/интерфейс) -> data (Room/сеть) -> ui (ViewModel + Compose) -> unit-тесты`.
2. **Без кода «впрок»:** реализуй только то, что требуется в текущей задаче.
3. **Обязательная проверка:** перед каждым коммитом запускай:
   ```powershell
   .\gradlew.bat testDebugUnitTest assembleDebug
   ```
   Задача считается выполненной **только** если unit-тесты зелёные и debug APK собирается без ошибок.
4. **Краткость отчётов:** по завершении задачи отвечай кратко — список созданных/изменённых файлов, результат Gradle-сборки и тестов, статус Git и ссылка на PR.

## 5. Git & GitHub Workflow

Агент самостоятельно управляет версионированием:
1. **Фильтрация файлов (`.gitignore`):**
   - Перед коммитом проверяй `git status`.
   - НИКОГДА не коммить `local.properties`, `*.keystore`, `*.jks`, секреты/токены, `.gradle/`, `build/`, `*.apk`, `.idea/`.
2. **Коммиты:**
   - Атомарные коммиты в формате Conventional Commits (`feat: ...`, `fix: ...`, `chore: ...`, `docs: ...`) **только после зелёных тестов и сборки**.
3. **Ветки, Push и PR:**
   - Для каждой фичи создавай ветку `feat/<short-name>`, пушь в `origin` и открывай PR через `gh pr create` (если настроен `origin` и `gh`).
   - Если `origin` не настроен — делай локальный коммит и сообщи пользователю.

## 6. Стартовый Roadmap
1. Каркас Android-проекта (Gradle Kotlin DSL, `libs.versions.toml`, Compose + Material 3, Room, Hilt/Koin, GitHub Actions CI, проверка `assembleDebug` и `testDebugUnitTest`).
2. CRUD ссылок + теги + коллекции + локальный поиск и фильтры (Room + Compose UI).
3. Системный Share Sheet (`ACTION_SEND`) для сохранения ссылок из других приложений в один тап.
4. Автопарсинг HTML-метаданных (Jsoup) и GitHub API (звёзды, язык, топики, локальный просмотр `README.md`).
5. Трекер обновлений GitHub (`WorkManager` + бейджи + уведомления) + экспорт/импорт базы в JSON.