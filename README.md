# ДымШер · сервер аренды

[API и роли](API.md) · [Паспорт](PROJECT.md) · [Повторная проверка](SECURITY-REVIEW.md) · [Исходный отчёт](SERVER-REPORT.md) · [Тесты ЭК3](TESTS-EK3.md)

Для разработки нужны Java 21, Maven 3.9 и PostgreSQL 15 или 16. Образ приложения использует закреплённый по digest Chainguard JRE 27. Не используйте реальные данные. Интерфейс приложения отсутствует. В профиле dev включены Swagger UI, спецификация OpenAPI, две учебные точки и тестовые аккаунты. На текущем компьютере [Swagger](http://127.0.0.1:18080/swagger-ui/index.html) работает на порту 18080.

## Новый стенд

В PowerShell 7 создайте локальный .env один раз. Не публикуйте его. При перезапуске используйте те же значения. Пароль учебных пользователей применяется при создании.

```powershell
if (!(Test-Path .env)) {
  function New-DymSecret { [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32)) }
  @("SPRING_PROFILES_ACTIVE=dev","POSTGRES_PASSWORD=$(New-DymSecret)","DB_PASSWORD=$(New-DymSecret)","JWT_SECRET=$(New-DymSecret)","DEMO_PASSWORD=$(New-DymSecret)") | Set-Content .env -Encoding ascii
}
docker compose up --build -d
```

В Compose сервис migrate готовит схему от владельца, затем приложение запускается с правами dymsher_runtime. Для ранее созданного .env добавьте отдельный случайный DB_PASSWORD. Существующую учебную БД с демо-данными не переводите в prod.

Без Docker создайте отдельную базу dymsher с владельцем dymsher. Передайте DB_URL (например, jdbc:postgresql://127.0.0.1:5432/dymsher), DB_USER, DB_PASSWORD, JWT_SECRET (Base64 от 32 случайных байт), DEMO_PASSWORD (12–72 байта) и SPRING_PROFILES_ACTIVE=dev через переменные окружения. Запустите `mvn spring-boot:run`. Стандартный порт 8080, меняется через SERVER_PORT. GET /actuator/health должен показать UP. Для ручной проверки откройте /swagger-ui/index.html. GET /v3/api-docs возвращает JSON.

Для отдельной роли приложения подготовьте схему от владельца, создайте роль dymsher_runtime со своим паролем, примените [права](ops/runtime-grants.sql) и задайте SPRING_SQL_INIT_MODE=never, DB_USER=dymsher_runtime и её DB_PASSWORD. Для новой схемы при первом запуске нужны права на создание таблиц и триггеров. Схема должна быть выделена приложению. Вне dev учебные аккаунты не создаются. Администратора и каталог нужно подготовить отдельно. Не используйте общий пароль dev и учебную базу в эксплуатации.

## Ручная проверка

1. В POST /api/auth/login используйте client@demo.dymsher и DEMO_PASSWORD. Вставьте accessToken в Authorize. На текущем компьютере пароль лежит в локальном файле .demo-password вне контроля версий.
2. GET /api/points покажет readyKits. Отправьте в POST /api/bookings тело `{"pointCode":"PT-0001","tariffCode":"TF-BASE"}`. Сохраните booking_code и kit_code. Для проверки отказа создайте ещё одну бронь. Ожидается 409.
3. Под partner@demo.dymsher вызовите POST /api/partner/issue с полем bookingCode. Партнёру не передавайте X-Point-Code. Повторная выдача с этим кодом отклоняется.
4. Под partner-b@demo.dymsher вызовите POST /api/partner/return с полем kitCode. Затем POST /api/partner/kits/{code}/sanitation с `{"result":"CLEANED"}`. Счётчик в точке Б увеличится после обработки.
5. Клиент проверяет GET /api/rentals, администратор admin@demo.dymsher проверяет GET /api/admin/audit-events. Для работы от имени точки администратор задаёт X-Point-Code.
6. Для проверки спора клиент вызывает POST /api/rentals/{id}/disputes. Администратор отвечает через POST /api/admin/disputes/{id}/resolve. Решение без корректировки содержит accepted и reason. Для пересчёта укажите accepted=true, фактическое returnedAt в UTC и pointCode. Для закрытой аренды допустима коррекция на более раннее время в той же точке. Решение по долгу закрытой аренды оформляется отдельно через debt/clear.

## Повторить проверки

Укажите TEST_DB_URL (JDBC без параметров), TEST_DB_USER и TEST_DB_PASSWORD для отдельной тестовой базы PostgreSQL. Нужны права создать собственную схему. Тесты поднимают сервис на случайном loopback-порту и удаляют свою уникальную схему после прогона. Другие схемы не очищаются.

```powershell
mvn -B clean verify com.github.spotbugs:spotbugs-maven-plugin:4.9.8.2:check
python3 ops/verify-package.py
docker build --target verified -t hrverify-app .
docker save hrverify-app -o target/server.tar
gitleaks git --log-opts=--all --redact --report-path target/history.json .
gitleaks dir --redact --report-path target/source.json src
trivy sbom --format json -o target/sca.json target/classes/META-INF/sbom/application.cdx.json
trivy image --scanners vuln --pkg-types os --format json -o target/image.json --input target/server.tar
sh ops/check-scans.sh
python3 ops/verify-runtime.py
```

Для скриптов нужны Python 3, sh, jq и Docker Compose v2. Скрипт verify-runtime.py создаёт отдельный проект со случайным именем, учётными данными и временным томом. После проверки он удаляет только этот проект и его том. Проверять следует образ из того же JAR, который прошёл сверку с ведомостью.

Перед clean остановите процесс, использующий target/dymsher.jar. Для пассивной проверки запустите собственный ZAP с локальным прокси 127.0.0.1:18652 и пустой сессией, затем `mvn "-DlocalZap=true" test`. Дождитесь окончания очереди passive scan. Используйте только тестовую БД. Не публикуйте исходную историю HTTP, в ней есть токены и пароли. В evidence оставлены только статусы, адреса без параметров и обезличенные сигналы.
