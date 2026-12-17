# Вклад участников

## Заготовка для подтверждения вклада в ЭК3

Цепочка проверки поставки по SR-DS-06. [Порог CI](ops/check-scans.sh) требует отчёты с пакетами обоих классов. [Самопроверка](ops/test-check-scans.py) подаёт валидные и неполные синтетические отчёты в тот же скрипт. Валидная пара принята с кодом 0, отсутствие файла отклонено с кодом 2, пустой JSON и High/Critical отклонены с кодом 1. Вывод относится к правилу допуска на синтетических данных.

Для записи личного вклада участник указывает, что он изменил или самостоятельно проверил, команды, свой результат и ссылку на свидетельство.

**Проект:** ДымШер, команда «Добряки».  
**Этап:** первая функциональная версия mock API.  
**Срез истории:** ветка `hw-1`, коммиты с 11 сентября по 7 октября 2026 года, до [89f38b1][c89f38b1] включительно.

Отчёт составлен по изменениям в коммитах и сохранённым артефактам этой версии. История подтверждает происхождение материалов; результаты запусков и проверок не выводятся из одного лишь наличия кода или текста сообщения коммита.

## M1

Основной результат — описание продукта и его безопасности, а также серверная основа, на которой остальные участники построили mock API.

| Результат | Вклад | Проверяемый след |
| --- | --- | --- |
| Паспорт проекта и исходный репозиторий | Создал репозиторий и правила исключения файлов. Описал границу продукта, полномочия клиента, партнёра и администратора, три сквозных сценария, данные и минимальное ядро. Перенёс паспорт из `README.md` в `PROJECT.md`, исправил ссылки и дополнил описание возврата просроченной аренды и задолженности. Это дало команде общую основу для разработки API. | [b8552f0][cb8552f0], [bc18969][cbc18969], [a0412dc][ca0412dc], [3f81a25][c3f81a25], [7de1405][c7de1405]; [PROJECT.md][m1-project] |
| Требования безопасности SR-DS-01…21 | Сформулировал требования и наблюдаемые критерии приёмки для доступа к объектам, защиты данных, входного ввода, состояния аренд, аудита и конфигурации; связал их с категориями OWASP Top 10 и ссылками на ASVS. Получен предметный набор требований для дальнейшего проектирования и проверок. | [72e6f9d][c72e6f9d]; [security-requirements.md][m1-sr] |
| Модель угроз T-01…T-13 и решения D-01…D-04 | Описал архитектуру, границы доверия, активы и приоритетные угрозы T-01…T-07. Подготовил решения о доступе к объектам, согласованности состояния, кодах брони и проверке токенов/полей запроса. В D-02 разобрал контрпример одновременной брони и просрочки, сравнил способы обеспечения согласованности и записал ограничения и будущие проверки. Получен обоснованный план защитных механизмов. | [7de1405][c7de1405]; [threat-model.md][m1-threat], [design-case.md][m1-design] |
| Серверная и инфраструктурная основа | Добавил приложение Java 21 / Spring Boot, Maven-конфигурацию, Dockerfile, Compose и пример окружения. Подготовил PostgreSQL-схему с ограничениями и частичными уникальными индексами, учебные данные и чтение точек через `GET /api/points`. Настроил запрет неразрешённых маршрутов и неизвестных JSON-полей. Это стало основой последующих модулей. | [7de1405][c7de1405]; [pom.xml][m1-pom], [PointController.java][m1-points], [schema.sql][m1-schema], [Dockerfile][m1-docker] |

**Граница результата:** D-01…D-04 содержат проектные решения и планы проверок. Их наличие и ограничения в схеме БД не подтверждают полную реализацию JWT, транзакционных переходов, блокировок или неизменяемого аудита. В этом срезе сам файл требований содержит SR-DS-01…21, хотя паспорт и проектные документы также ссылаются на SR-DS-22/23.

## M2

Основной результат — общие контракты, демонстрационные учётные записи и удобный запуск API, которыми воспользовались модули клиента, партнёра и администратора.

| Результат | Вклад | Проверяемый след |
| --- | --- | --- |
| Mock-регистрация, вход и разграничение маршрутов по ролям | Добавил регистрацию, вход и просмотр текущей учётной записи, DTO и провайдер демонстрационных аккаунтов. Реализовал проверки обязательных полей и подтверждения совершеннолетия, `ActorContext`, фильтр демонстрационных Bearer-токенов и ограничения маршрутов для клиента, партнёра и администратора. Это позволило вызывать API от разных ролей. | [c55ef79][cc55ef79]; [AuthService.java][m2-auth], [ExampleBearerFilter.java][m2-bearer], [SecurityConfig.java][m2-security] |
| Публичные каталоги и общие API-контракты | Разделил модуль точек на контроллер, сервис и провайдеры с примерными данными и JDBC-чтением; добавил публичный API тарифов. Подготовил общие роли и статусы аккаунта, набора и аренды, единый формат ошибок и их обработку, OpenAPI-схемы и Bearer-авторизацию в Swagger. Последующие модули получили общую модель и формат ответов. | [c55ef79][cc55ef79]; [PointService.java][m2-points], [TariffController.java][m2-tariffs], [RentalStatus.java][m2-status], [ApiExceptionHandler.java][m2-errors], [OpenApiConfig.java][m2-openapi] |
| Режимы запуска mock API и актуальный состав команды | Настроил запуск с фиксированными провайдерами без PostgreSQL, сохранил отдельный профиль `db` для чтения точек и вынес запуск БД в `docker-compose.db.yml`. Обновил пример окружения. Ранее добавил M4 в список участников паспорта. Это упростило локальную демонстрацию и отразило состав команды. | [1932ae7][c1932ae7], [c55ef79][cc55ef79]; [application.yml][m2-app], [application-db.yml][m2-db], [docker-compose.db.yml][m2-compose] |

**Граница результата:** регистрация возвращает фиксированный пример аккаунта; вход не проверяет реальный пароль, а Bearer-токены являются фиксированными строками без подписи и срока действия. Это демонстрационная авторизация, не JWT. Профиль `db` добавляет чтение точек, но не хранение аккаунтов и аренд. Общие статусы задают словарь жизненного цикла; обработчики брони, выдачи, возврата и санитарной обработки добавлены M3.

## M3

Основной результат — mock-сценарии аренды для клиента и партнёра, включая возврат в другую точку и санитарный цикл.

| Результат | Вклад | Проверяемый след |
| --- | --- | --- |
| Клиентский контур брони и аренды | Добавил создание и отмену брони, список и просмотр аренды, DTO, сервисы и провайдер примеров. Реализовал проверки роли клиента и фильтрацию аренд по владельцу. Подготовил связанные примеры состояний брони и аренды, чтобы показать клиентскую часть сценария через API. | [a647077][ca647077]; [BookingService.java][m3-booking], [RentalService.java][m3-rental], [ExampleRentalProvider.java][m3-provider] |
| Партнёрский контур выдачи, возврата и обработки | Добавил список броней и наборов точки, выдачу по шестизначному коду брони, возврат набора в точку текущего партнёра и результаты санитарной обработки. Включил проверки привязки к точке и допустимого исходного состояния, отдельные DTO партнёра без персональных данных клиента и кода брони, второго демонстрационного партнёра для другой точки. Это расширило mock API до партнёрской части сквозных сценариев. | [a647077][ca647077]; [PartnerRentalService.java][m3-partner], [SanitationService.java][m3-sanitation], [PartnerRentalView.java][m3-view], [DraftAccess.java][m3-access] |
| Контракты и точки расширения расчёта/обслуживания | Описал новые операции и примеры ответов в OpenAPI, дополнил обработку ошибок параметров. Добавил DTO расчёта стоимости, сервис с фиксированным расчётным примером и предварительные результаты обслуживания броней/просрочек. Получены контракты для последующей реализации расчёта и фоновых процессов. | [a647077][ca647077]; [BookingController.java][m3-controller], [PricingService.java][m3-pricing], [RentalMaintenanceService.java][m3-maintenance] |

**Граница результата:** операции возвращают подготовленные снимки и не сохраняют переходы состояния. Реальное резервирование, одноразовость и срок действия кода, расчёт стоимости, фоновые задачи и изменение задолженности в этом коммите не реализованы. Сообщение коммита упоминает девять HTTP-тестов и `VERIFICATION.md`, но соответствующих файлов и сохранённых результатов в его изменениях нет; выполненные тесты этим отчётом не подтверждаются.

## M4

Основной результат — административная часть mock API и предварительные записи аудита административных действий.

| Результат | Вклад | Проверяемый след |
| --- | --- | --- |
| Администрирование точек, наборов и тарифов | Добавил списки, просмотр и предварительные результаты создания/редактирования точек, наборов и тарифов, а также список наборов на ремонте. Включил проверки роли администратора, кодов, ссылок на объекты, числовых параметров тарифов и допустимых состояний. Это дало оператору API для демонстрации управления каталогом. | [89f38b1][c89f38b1]; [AdminCatalogService.java][m4-catalog], [AdminPointController.java][m4-points], [AdminKitController.java][m4-kits], [AdminTariffController.java][m4-tariffs] |
| Администрирование аккаунтов и партнёров | Добавил просмотр аккаунтов, создание партнёра и назначение точки, блокировку/разблокировку и снятие задолженности как предварительные результаты операций. Реализовал проверки текущего состояния, обязательной причины и привязки к существующей точке. Это дополнило контракты управления полномочиями и задолженностью. | [89f38b1][c89f38b1]; [AdminAccountService.java][m4-accounts], [AdminAccountController.java][m4-account-controller], [AdminPartnerController.java][m4-partners] |
| Mock-аудит и интеграция административных модулей | Добавил типы событий и объектов аудита, чтение фиксированного журнала и предварительную запись для каждой административной команды создания или изменения с субъектом, объектом, причиной и значениями до/после. Исключил контакты из снимков аккаунтов. Подключил административные представления к существующим провайдерам, перенёс примеры аренд и наборов в провайдеры и уточнил OpenAPI-описания mock-ответов. Это связало административные действия с наглядным результатом и его происхождением. | [89f38b1][c89f38b1]; [AdminOperationsService.java][m4-operations], [AuditProvider.java][m4-audit], [AdminAuditController.java][m4-audit-controller], [ExampleRentalProvider.java][m4-provider] |

**Граница результата:** административные команды не изменяют сохранённые каталоги, аккаунты, привязки партнёров, задолженность или журнал. Записи аудита являются примерами и предварительными результатами, а не постоянным журналом с гарантией неизменяемости. Коммит не содержит автоматизированных тестов.

[cb8552f0]: https://github.com/asukhoy/HookahRent/commit/b8552f0139791df348f2de72397a7631f0a74630
[cbc18969]: https://github.com/asukhoy/HookahRent/commit/bc18969ac0d672a23eceee594555d3af1368abee
[c72e6f9d]: https://github.com/asukhoy/HookahRent/commit/72e6f9d2f0b3ec7bc282009621d28446312c6408
[ca0412dc]: https://github.com/asukhoy/HookahRent/commit/a0412dc8c7281a9bf6f527843967e56080489810
[c1932ae7]: https://github.com/asukhoy/HookahRent/commit/1932ae719e449f20e066977f3b612bc2b6617a4a
[c3f81a25]: https://github.com/asukhoy/HookahRent/commit/3f81a25d9fe811cafca1e8c76b62d56dd8a0ebeb
[c7de1405]: https://github.com/asukhoy/HookahRent/commit/7de1405903a6353f519fded9d744fafd1062128a
[cc55ef79]: https://github.com/asukhoy/HookahRent/commit/c55ef79c720ece6bc81af56aac9e307bfb58e90e
[ca647077]: https://github.com/asukhoy/HookahRent/commit/a647077474719bba0e575a4f8e92726ddf9a3bbe
[c89f38b1]: https://github.com/asukhoy/HookahRent/commit/89f38b1406d92d4a8c2ad4f274a21f9a3f17a512
[m1-project]: https://github.com/asukhoy/HookahRent/blob/7de1405903a6353f519fded9d744fafd1062128a/PROJECT.md
[m1-sr]: https://github.com/asukhoy/HookahRent/blob/72e6f9d2f0b3ec7bc282009621d28446312c6408/security-requirements.md
[m1-threat]: https://github.com/asukhoy/HookahRent/blob/7de1405903a6353f519fded9d744fafd1062128a/threat-model.md
[m1-design]: https://github.com/asukhoy/HookahRent/blob/7de1405903a6353f519fded9d744fafd1062128a/design-case.md
[m1-pom]: https://github.com/asukhoy/HookahRent/blob/7de1405903a6353f519fded9d744fafd1062128a/pom.xml
[m1-points]: https://github.com/asukhoy/HookahRent/blob/7de1405903a6353f519fded9d744fafd1062128a/src/main/java/ru/dobryaki/dymsher/point/PointController.java
[m1-schema]: https://github.com/asukhoy/HookahRent/blob/7de1405903a6353f519fded9d744fafd1062128a/src/main/resources/schema.sql
[m1-docker]: https://github.com/asukhoy/HookahRent/blob/7de1405903a6353f519fded9d744fafd1062128a/Dockerfile
[m2-auth]: https://github.com/asukhoy/HookahRent/blob/c55ef79c720ece6bc81af56aac9e307bfb58e90e/src/main/java/ru/dobryaki/dymsher/auth/AuthService.java
[m2-bearer]: https://github.com/asukhoy/HookahRent/blob/c55ef79c720ece6bc81af56aac9e307bfb58e90e/src/main/java/ru/dobryaki/dymsher/security/ExampleBearerFilter.java
[m2-security]: https://github.com/asukhoy/HookahRent/blob/c55ef79c720ece6bc81af56aac9e307bfb58e90e/src/main/java/ru/dobryaki/dymsher/config/SecurityConfig.java
[m2-points]: https://github.com/asukhoy/HookahRent/blob/c55ef79c720ece6bc81af56aac9e307bfb58e90e/src/main/java/ru/dobryaki/dymsher/point/PointService.java
[m2-tariffs]: https://github.com/asukhoy/HookahRent/blob/c55ef79c720ece6bc81af56aac9e307bfb58e90e/src/main/java/ru/dobryaki/dymsher/tariff/TariffController.java
[m2-status]: https://github.com/asukhoy/HookahRent/blob/c55ef79c720ece6bc81af56aac9e307bfb58e90e/src/main/java/ru/dobryaki/dymsher/shared/model/RentalStatus.java
[m2-errors]: https://github.com/asukhoy/HookahRent/blob/c55ef79c720ece6bc81af56aac9e307bfb58e90e/src/main/java/ru/dobryaki/dymsher/shared/api/ApiExceptionHandler.java
[m2-openapi]: https://github.com/asukhoy/HookahRent/blob/c55ef79c720ece6bc81af56aac9e307bfb58e90e/src/main/java/ru/dobryaki/dymsher/config/OpenApiConfig.java
[m2-app]: https://github.com/asukhoy/HookahRent/blob/c55ef79c720ece6bc81af56aac9e307bfb58e90e/src/main/resources/application.yml
[m2-db]: https://github.com/asukhoy/HookahRent/blob/c55ef79c720ece6bc81af56aac9e307bfb58e90e/src/main/resources/application-db.yml
[m2-compose]: https://github.com/asukhoy/HookahRent/blob/c55ef79c720ece6bc81af56aac9e307bfb58e90e/docker-compose.db.yml
[m3-booking]: https://github.com/asukhoy/HookahRent/blob/a647077474719bba0e575a4f8e92726ddf9a3bbe/src/main/java/ru/dobryaki/dymsher/booking/BookingService.java
[m3-rental]: https://github.com/asukhoy/HookahRent/blob/a647077474719bba0e575a4f8e92726ddf9a3bbe/src/main/java/ru/dobryaki/dymsher/rental/RentalService.java
[m3-provider]: https://github.com/asukhoy/HookahRent/blob/a647077474719bba0e575a4f8e92726ddf9a3bbe/src/main/java/ru/dobryaki/dymsher/rental/ExampleRentalProvider.java
[m3-partner]: https://github.com/asukhoy/HookahRent/blob/a647077474719bba0e575a4f8e92726ddf9a3bbe/src/main/java/ru/dobryaki/dymsher/partner/PartnerRentalService.java
[m3-sanitation]: https://github.com/asukhoy/HookahRent/blob/a647077474719bba0e575a4f8e92726ddf9a3bbe/src/main/java/ru/dobryaki/dymsher/kit/SanitationService.java
[m3-view]: https://github.com/asukhoy/HookahRent/blob/a647077474719bba0e575a4f8e92726ddf9a3bbe/src/main/java/ru/dobryaki/dymsher/partner/PartnerRentalView.java
[m3-access]: https://github.com/asukhoy/HookahRent/blob/a647077474719bba0e575a4f8e92726ddf9a3bbe/src/main/java/ru/dobryaki/dymsher/shared/api/DraftAccess.java
[m3-controller]: https://github.com/asukhoy/HookahRent/blob/a647077474719bba0e575a4f8e92726ddf9a3bbe/src/main/java/ru/dobryaki/dymsher/booking/BookingController.java
[m3-pricing]: https://github.com/asukhoy/HookahRent/blob/a647077474719bba0e575a4f8e92726ddf9a3bbe/src/main/java/ru/dobryaki/dymsher/rental/PricingService.java
[m3-maintenance]: https://github.com/asukhoy/HookahRent/blob/a647077474719bba0e575a4f8e92726ddf9a3bbe/src/main/java/ru/dobryaki/dymsher/rental/RentalMaintenanceService.java
[m4-catalog]: https://github.com/asukhoy/HookahRent/blob/89f38b1406d92d4a8c2ad4f274a21f9a3f17a512/src/main/java/ru/dobryaki/dymsher/admin/catalog/AdminCatalogService.java
[m4-points]: https://github.com/asukhoy/HookahRent/blob/89f38b1406d92d4a8c2ad4f274a21f9a3f17a512/src/main/java/ru/dobryaki/dymsher/admin/catalog/AdminPointController.java
[m4-kits]: https://github.com/asukhoy/HookahRent/blob/89f38b1406d92d4a8c2ad4f274a21f9a3f17a512/src/main/java/ru/dobryaki/dymsher/admin/catalog/AdminKitController.java
[m4-tariffs]: https://github.com/asukhoy/HookahRent/blob/89f38b1406d92d4a8c2ad4f274a21f9a3f17a512/src/main/java/ru/dobryaki/dymsher/admin/catalog/AdminTariffController.java
[m4-accounts]: https://github.com/asukhoy/HookahRent/blob/89f38b1406d92d4a8c2ad4f274a21f9a3f17a512/src/main/java/ru/dobryaki/dymsher/admin/account/AdminAccountService.java
[m4-account-controller]: https://github.com/asukhoy/HookahRent/blob/89f38b1406d92d4a8c2ad4f274a21f9a3f17a512/src/main/java/ru/dobryaki/dymsher/admin/account/AdminAccountController.java
[m4-partners]: https://github.com/asukhoy/HookahRent/blob/89f38b1406d92d4a8c2ad4f274a21f9a3f17a512/src/main/java/ru/dobryaki/dymsher/admin/account/AdminPartnerController.java
[m4-operations]: https://github.com/asukhoy/HookahRent/blob/89f38b1406d92d4a8c2ad4f274a21f9a3f17a512/src/main/java/ru/dobryaki/dymsher/admin/AdminOperationsService.java
[m4-audit]: https://github.com/asukhoy/HookahRent/blob/89f38b1406d92d4a8c2ad4f274a21f9a3f17a512/src/main/java/ru/dobryaki/dymsher/audit/AuditProvider.java
[m4-audit-controller]: https://github.com/asukhoy/HookahRent/blob/89f38b1406d92d4a8c2ad4f274a21f9a3f17a512/src/main/java/ru/dobryaki/dymsher/admin/AdminAuditController.java
[m4-provider]: https://github.com/asukhoy/HookahRent/blob/89f38b1406d92d4a8c2ad4f274a21f9a3f17a512/src/main/java/ru/dobryaki/dymsher/rental/ExampleRentalProvider.java
