# ДымШер — повторная проверка безопасности

17–18 декабря 2026 г. · Локальные изменения поверх `e8cdb33` · [Первичные результаты](evidence/recheck)

| ID | Исправление | Повторная проверка |
|---|---|---|
| R1 | Старая сборка удалена из target. CI сверяет SHA-256 каждой библиотеки в JAR с CycloneDX и передаёт тот же JAR в Dockerfile, стадия verified. Неиспользуемый jarmode-tools исключён. | [Все 80 библиотек](evidence/recheck/package.txt) найдены среди [91 компонента](evidence/recheck/bom.json). Остальные 11 — стартеры Spring Boot. [Trivy SCA](evidence/recheck/sca.json) не сообщил совпадений. |
| R2 | В [Compose](docker-compose.yml) отдельный сервис migrate создаёт схему и выдаёт права. Для приложения обязателен отдельный DB_PASSWORD. Инициализация схемы приложением отключена. | [Проверка prod](ops/verify-runtime.py) на чистом PostgreSQL 16 подтвердила отсутствие владения таблицами, CREATE в public и UPDATE, DELETE, TRUNCATE аудита. Регистрация записала событие аудита. |
| R3 | Вместо Distroless с 9 High выбран закреплённый по digest Chainguard JRE 27. Сборка и тесты остаются на Java 21. [CI](.github/workflows/server.yml) закрепляет версии действий по SHA и проверяет оба отчёта, наличие пакетов и отсутствие High/Critical. | [ARM64](evidence/recheck/image.json) и [AMD64](evidence/recheck/amd64.json) — по 48 пакетов ОС, 0 совпадений. Процесс работал с UID 10001. Оба прежних отчёта с находками и пустые входные файлы отклонены [проверкой](ops/check-scans.sh). |
| R4 | allAdminOperationsRequireAdmin сопоставляет операции с актуальным OpenAPI. Каждая фикстура проверяется без токена, с токенами клиента, партнёра и администратора. | 22 из 22 операций. Ожидаемые 401, 403, 403 и 200, запись отказа по requestId, число записей аудита изменений не увеличилось при отказах. |
| R5 | Закрытые диагностические маршруты возвращают 404 вошедшему администратору. Публичный health без групп. История имеет фиксированный порядок, непустая строка параметров отклоняется. | 9 маршрутов × 2 состояния входа дали ожидаемые 401 и 404, в теле только code, message, requestId. Health вернул только status UP. historyRejectsUnknownParameters проверяет 400 и штатное чтение. |
| R6 | Вход по известной учётной записи связывается с её ID до ограничения частоты. Неизвестная учётная запись не наследует ID из присланного токена. | securityLogAttributionAndWarning проверяет успешный вход, 401, 429, адрес, маршрут, время, отсутствие секретов, WARN на десятом отказе и безопасное сообщение ERROR при имитации сбоя записи. При сбое хранилища событие может быть утрачено. |

[31 тест](evidence/recheck/ru.dobryaki.dymsher.ServerTest.txt) прошёл без пропусков. [SpotBugs](evidence/recheck/spotbugsXml.xml) — 0 ошибок и находок. Gitleaks не сообщил утечек по [18 доступным коммитам](evidence/recheck/history.json) и [дереву src](evidence/recheck/source.json).

[Пассивная проверка ZAP 2.17.1](evidence/recheck/zap.json) — повторно прошли 31 тест, 356 сообщений, очередь пуста. 12 информационных сигналов и один Low 90022. По идентификатору сообщения подтверждён ответ HTTP 500 на возврат набора при искусственной ошибке в raceReturnAndRollbackForUnexpectedError. В JSON только code, message и requestId, без текста SQL, стека или искусственной ошибки. Повтор прошёл после отката. Активного сканирования не было.

Проверки prod прошли на [ARM64](evidence/recheck/runtime-arm64.txt) и [AMD64 под эмуляцией](evidence/recheck/runtime-amd64.txt), а также для [сборки из исходников](evidence/recheck/runtime-default.txt) на ARM64.

Результаты относятся к локальным файлам, отмеченным в [контрольных суммах](evidence/recheck/inputs.sha256). Проверена стадия verified с готовым JAR. Стадия server по умолчанию компилирует исходники отдельно. GitHub Actions и внешнее развёртывание не выполнялись. Перед поставкой повторить [проверки](README.md) для конкретной ревизии и публикуемого образа. Подтверждение команды остаётся отдельным шагом.

Для более позднего снимка `ac6d448` сохранены [отдельный запуск GitHub Actions](https://github.com/asukhoy/HookahRent/actions/runs/50162961290) и [его артефакт](https://github.com/asukhoy/HookahRent/actions/runs/50162961290/artifacts/17166153695). Область CI исключает [известные дефекты](TESTS-EK3.md#дефекты-и-расхождения). Повторяемый [пассивный DAST](README.md#пассивный-dast) привязывается к checkout и профилю dev. Его покрытие ограничено наблюдавшимися маршрутами, а сигналы ZAP требуют сверки с контрактом.

---

## Исходный обзор до исправлений — 17 навыков безопасности

17 декабря 2026 г. · Git `e8cdb336224b843e12086197632f31f80753bacd` · Java API и PostgreSQL

**Рекомендация — отложить внешний выпуск.** Для учебной демонстрации использовать изолированную БД с синтетическими данными и новую сборку. Существующий локальный JAR исключить из поставки. Решение рекомендательное, исключений и согласованных переносов нет.

## Что проверено

Сверены [требования](security-requirements.md), [модель](threat-model.md), [решения](design-case.md), [код](src/main/java/ru/dobryaki/dymsher), [тесты](src/test/java/ru/dobryaki/dymsher/ServerTest.java), конфигурация и первичные отчёты из [evidence](evidence). Между коммитом с отчётами `8ba8240` и HEAD исходники, тесты, POM, Dockerfile и CI не менялись. Это поддерживает перенос наблюдений о коде. Сборочная аттестация с SHA отсутствует.

В этой проверке разобраны JSON, XML, граф CycloneDX, содержимое локального JAR и HTTP-журнал. Проверка `docker compose config --quiet` с фиктивными значениями прошла. Локально Java 27, Maven и wrapper отсутствуют, сокет Docker недоступен. Повторного запуска Java 21/PostgreSQL, сканеров, CI и контейнера не было. Динамические данные ниже взяты из сохранённого прогона. Внешние системы не проверялись.

## Решения и условия закрытия

Приоритеты и ответственные роли предложены для планирования. Назначенных исполнителей и сроков в материалах нет. Для пунктов 1–4 предлагается закрытие до внешнего выпуска. Правила `release-candidate`, `release-unknown`, `release-denial`, `release-closure`, `findings-register`.

| ID и статус | Наблюдение и значение | Как закрыть |
|---|---|---|
| R1 · высокий · подтверждено локально | Игнорируемый Git файл `target/dymsher.jar` содержит Boot 4.1.1, Tomcat core 11.0.24 и Jackson core/databind 2.21.5 и 3.1.5. Эти пять версий совпадают с [первым отчётом](evidence/before.json), включая четыре Critical для Tomcat. [Текущий POM](pom.xml#L10) задаёт Boot 4.1.4. Чистый результат новой ведомости к этому файлу неприменим. Данных о развёртывании JAR нет. `sca-resolution`, `evidence-version` | Сборка — собрать с чистого состояния, сверить вложенные библиотеки, связать SHA-256 JAR, SBOM и повторный анализ с одним коммитом. |
| R2 · высокий · подтверждено в рецепте | [Compose](docker-compose.yml#L17) по умолчанию выбирает prod и передаёт приложению пароль владельца БД. [Настройки](src/main/resources/application.yml) выбирают того же пользователя и инициализацию схемы. [Триггер](src/main/resources/schema.sql#L142) запрещает изменения записей, но владелец контролирует саму схему. Это ограничивает гарантию SR-DS-18. См. [права PostgreSQL](https://www.postgresql.org/docs/current/ddl-priv.html). `design-least-privilege`, `audit-integrity`, `secrets-delivery` | Эксплуатация — отделить миграции от запуска, подключить [runtime-роль](ops/runtime-grants.sql) с отдельным секретом и отключить инициализацию по [README](README.md#L21). В чистой БД проверить штатную запись аудита, отсутствие владения и отказ CREATE, UPDATE, DELETE, TRUNCATE для защищаемых объектов. |
| R3 · высокий · риск не оценён | [Отчёт ОС](evidence/image.json) связан с [Jib](evidence/jib-image.json) по Image ID. Пять High на libexpat1 2.9.0-1~deb13u1 и четыре на libuuid1 2.41.5-0+deb13u1. В отчёте нет FixedVersion. Достижимость не установлена. [CI](.github/workflows/server.yml#L40) проверяет порог только в sca.json. `image-scan`, `sca-reachability`, `ci-failure` | Сборка и безопасность — обновить базу сканера, проверить актуальный образ, разобрать условия каждого High и сроки SR-DS-06. Для оставшихся рисков документировать решение, владельца и пересмотр. Проверять оба отчёта и их наличие. |
| R4 · высокий · недостаточно свидетельств | SR-DS-04 требует отказа клиенту и партнёру на каждой административной операции. [roles](src/test/java/ru/dobryaki/dymsher/ServerTest.java#L174) проверяет выборку. [swagger](src/test/java/ru/dobryaki/dymsher/ServerTest.java#L429) проверяет описания. В журнале 403 есть только у одной из 22 административных операций. Нарушение доступа этим не доказано. `access-matrix`, `testing-roles`, `dast-session` | QA — для всех 22 операций создать допустимые фикстуры, выполнить анонимный запрос, запросы клиента и партнёра, контроль администратора. Проверить 401, 403, 403 и штатный результат соответственно, неизменность данных после отказа и ожидаемую запись безопасности. |
| R5 · средний · расхождение контракта | По [отчёту сервера](SERVER-REPORT.md) в prod администратор получил 403 на закрытых маршрутах. SR-DS-05 допускает 401 или 404. Доступ был закрыт. SR-DS-10 требует 400 для недопустимых sort/status, но в [контроллере](src/main/java/ru/dobryaki/dymsher/RentalsController.java) нет такого контракта и тест результата не найден. `requirements-acceptance`, `input-catalog`, `http-debug` | API и QA — согласовать коды отказа, проверить полный список prod-маршрутов, тело health и поведение неизвестных параметров. Сохранить результаты до пересмотра требований. |
| R6 · средний · неполная проверка | [SecurityEvents](src/main/java/ru/dobryaki/dymsher/SecurityEvents.java#L34) при сбое записи оставляет сообщение в логе. В [Accounts](src/main/java/ru/dobryaki/dymsher/Accounts.java#L130) ограничение входа срабатывает до назначения actor. [auditIsImmutable](src/test/java/ru/dobryaki/dymsher/ServerTest.java#L419) проверяет непустой список событий, но не полноту SR-DS-19. `errors-diagnostics`, `audit-accountability` | Сервер и QA — определить допустимый идентификатор для неизвестного и ограниченного входа, проверить поля, отсутствие секретов, WARN на десятом отказе за пять минут и оповещение при сбое хранилища. |

SHA-256 локального JAR при проверке — `3ab3ce9497da26a71061fbf4aaa68332ae3b1757b4fdafd34e09e851bbb21965`. Файл не изменялся. Совпадения по версиям показывают область повторной проверки, эксплуатация не исследовалась.

## Связь требований с реализацией

Поток данных — клиент, партнёр или администратор → HTTP API → проверка JWT и актуальной роли → сервис → PostgreSQL. Планировщик меняет состояние через ту же БД. Отдельные границы проходят между CI, реестром образов и запуском. TLS и реальные права размещённого сервиса не установлены. В модели 13 угроз. Для SR-DS-06 стоит добавить сценарий поставки устаревшего артефакта и обновить раздел о запланированных проверках после сверки с отчётом. В требованиях ещё упомянуты Boot 3 и Testcontainers, в проекте Boot 4 и внешняя тестовая БД. Правила `scope-boundary`, `model-trace`, `model-maintenance`, `design-assumptions`. Соответствие ASVS L2 не аттестовано.

| Угроза · SR-DS · решение | Наблюдение и контроль | Граница вывода |
|---|---|---|
| T-01,02,07 · 01–04,16 · D-01 | SecurityConfig закрывает неизвестные пути. Клиенту доступны свои аренды, партнёру выдача на своей точке и сетевой возврат в свою точку, администратору служебные действия. ownerOnly, crossPointReturnAndCleaning, reassignmentAndRevocation проверяют соседнего клиента, другую точку и отзыв. `access-horizontal`, `access-scope` | R4. Проверить отсутствие контактов и кода во всех партнёрских представлениях и схемах. |
| T-03,10 · 07–09,14,15 · D-03/04 | SecurityConfig проверяет длину ключа, BCrypt 11, Accounts выдаёт HS256 на час, вход ограничен по адресу почты и IP. Rentals использует SecureRandom и условную выдачу. loginLimit, signedInvalidTokens, codeLimit, concurrentCodeUse. `identity-password`, `identity-link-replay`, `availability-attempts` | Длина не подтверждает случайность ключа. Проверить запуск без ключа и с коротким ключом, разные соли, границы окна попыток кода. |
| T-04,05 · 11–13,20 · D-02 | [Индексы](src/main/resources/schema.sql#L61) ограничивают открытые аренды клиента и набора. Бронь → выдача → возврат → обработка. race, twoPointsOneClient, queuedIssueMustRecheckExpiry, simultaneousReturnAndDeadline, atomicRollback. `state-concurrency`, `state-stale` | Глобальная блокировка сериализует записи. Пропускная способность не подтверждена. |
| T-06,11,13 · 10,17,21,23 · D-04 | Строгие DTO и настройки Jackson. Cases.open ограничивает описание 1000 символами и передаёт его SQL-параметром. KitCode проверяет код набора. validation, noCoercionAndNoLeakedDetails. `input-sql`, `input-format`, `errors-response` | R5. Проверить лимиты тела и глубины JSON, сохранность допустимого текста, заголовки и отсутствие чувствительных данных после прокси. |
| T-08,09,12 · 05,18,19,22 | Документация ограничена dev. Триггер аудита и регистрационный лимит по IP. guardRegistration, auditIsImmutable. `http-debug`, `availability-volume` | R2, R5, R6. Ограничение одного IP не доказывает защиту от распределённых регистраций. |

## Состав, CI и происхождение

- [CycloneDX](evidence/bom.json) — 91 компонент, из корня достижимы все 91. Все их purl найдены в [SCA](evidence/sca.json), совпадений по уязвимостям в нём нет. Пример цепочки — dymsher → spring-boot-starter-webmvc → spring-boot-starter-tomcat → spring-boot-starter-tomcat-runtime → tomcat-embed-core 11.0.30. В первом отчёте 18 совпадений. Дата базы не установлена. `sbom-graph`, `sca-refresh`.
- [Dockerfile](Dockerfile) копирует JAR из Maven в закреплённый по digest Distroless. Оба рецепта задают 10001:10001. Анализ Jib linux/amd64 не удостоверяет образ Compose. Проверить фактический UID, доступные пути записи, запуск, health и штатную операцию на выбранном для поставки образе. `image-identity`, `image-user`.
- Push, PR или ручной запуск → verify с contents:read, PostgreSQL health check, Maven verify, Jib, SpotBugs, Gitleaks, Trivy, выгрузка отчётов. Вызов SpotBugs формирует отчёт без отдельного порога. Действия используют теги v4. Закрепить их по [рекомендации GitHub](https://docs.github.com/en/actions/reference/security/secure-use), сохранить фактический результат чистого CI, SHA, digest и версию базы. `ci-trigger`, `ci-artifacts`.
- [SpotBugs](evidence/spotbugsXml.xml) — 37 классов, 0 находок и ошибок. [История](evidence/history.json) и [src](evidence/files.json) — пустые списки Gitleaks. Охват нового коммита и слоёв образа этими файлами не установлен. `sast-scope`, `secrets-history`.
- [JUnit](evidence/ru.dobryaki.dymsher.ServerTest.txt) — 28 тестов, без ошибок, падений и пропусков. Сводка не содержит результатов отдельных методов. [Вклад](CONTRIBUTIONS.md) описывает этап mock API. [Использование ИИ](AI_USAGE.md) также описывает серверную итерацию и указывает на отсутствие подтверждения авторства командой. Для текущего этапа нужна отдельная проверка командой. Этот обзор подготовлен с помощью Codex. `testing-evidence`, `evidence-ai`, `evidence-contribution`.

## Покрытие HTTP

[Пассивный ZAP до](evidence/zap-before.json) содержит Medium 10038, [после](evidence/zap-final.json) он отсутствует. Остались 10 информационных сигналов и Low 90022. Отчёт сервера связывает 500 с тестом отката. Тела ответа в журнале нет. Из 218 записей 188 помечены Authenticated, 30 имеют статус 0 и не считаются HTTP-ответами. Все 39 операций получили хотя бы один 2xx. Наличие заголовка не устанавливает роль. Правила `dast-coverage`, `dast-confirmation`, `dast-retest`.

Для повторения сопоставить метод и путь из [журнала](evidence/requests.json) с [OpenAPI](evidence/openapi.json), исключить query и заменить параметры шаблона одним сегментом с ограничением group по CatalogController (points, kits, tariffs). В таблице приведены уникальные ненулевые статусы. В следующем изолированном прогоне добавить проверенную роль, ожидаемый результат, состояние до и после, версию и обезличенный ответ.

| Метод и путь | Без отметки авторизации | С отметкой авторизации |
|---|---|---|
| `GET /api/admin/accounts` | 401 | 200, 403 |
| `GET /api/admin/accounts/{id}` | — | 200 |
| `POST /api/admin/accounts/{id}/debt/clear` | — | 200, 404 |
| `POST /api/admin/accounts/{id}/{operation}` | — | 200 |
| `GET /api/admin/audit-events` | — | 200 |
| `GET /api/admin/disputes` | — | 200 |
| `POST /api/admin/disputes/{id}/resolve` | — | 200, 409 |
| `POST /api/admin/kits` | — | 200 |
| `PUT /api/admin/kits/{code}` | — | 200 |
| `POST /api/admin/kits/{code}/move` | — | 200 |
| `POST /api/admin/partners` | — | 200 |
| `PUT /api/admin/partners/{id}/point` | — | 200 |
| `POST /api/admin/points` | — | 200 |
| `PUT /api/admin/points/{code}` | — | 200 |
| `GET /api/admin/rentals` | — | 200 |
| `POST /api/admin/rentals/{id}/close` | — | 200, 400 |
| `GET /api/admin/security-events` | — | 200 |
| `POST /api/admin/tariffs` | — | 200 |
| `PUT /api/admin/tariffs/{code}` | — | 200 |
| `GET /api/admin/{group}` | — | 200 |
| `GET /api/admin/{group}/{code}` | — | 200, 404 |
| `DELETE /api/admin/{group}/{code}` | — | 200 |
| `POST /api/auth/login` | 200, 401, 429 | — |
| `GET /api/auth/me` | — | 200, 401 |
| `POST /api/auth/register` | 200, 400, 429 | — |
| `POST /api/bookings` | — | 200, 400, 409 |
| `POST /api/bookings/{id}/cancel` | — | 200, 404 |
| `GET /api/disputes` | — | 200 |
| `GET /api/partner/bookings` | — | 200 |
| `POST /api/partner/issue` | — | 200, 400, 403, 404, 429 |
| `GET /api/partner/kits` | 401 | 200, 401, 403 |
| `POST /api/partner/kits/{code}/sanitation` | — | 200, 404 |
| `GET /api/partner/rentals` | — | 200 |
| `POST /api/partner/return` | — | 200, 400, 404, 409, 500 |
| `GET /api/points` | 200 | — |
| `GET /api/rentals` | 401 | 200, 403 |
| `GET /api/rentals/{id}` | — | 200, 404 |
| `POST /api/rentals/{id}/disputes` | — | 200, 404 |
| `GET /api/tariffs` | 200 | — |
