# ДымШер · проверки ЭК3: подтверждение свойств, дефекты и пробелы

[Требования](security-requirements.md) · [Угрозы](threat-model.md) · [Решения](design-case.md) · [Повторная проверка автора сервера](SECURITY-REVIEW.md) · [Сохранённые результаты](evidence/ek3-tests/)

## Версия и стенд

| Что | Значение |
|---|---|
| Кандидат | коммит с этим файлом в `hw-2` поверх [51fd698](https://github.com/asukhoy/HookahRent/commit/51fd698d25232db0ba98886d5e1a598329d47d77) «fix: secutiry violations». `src/main` совпадает с 51fd698: серверный код не менялся |
| Исходный снимок задачи | [8ba8240](https://github.com/asukhoy/HookahRent/commit/8ba824048dd25aa49423b54dd91ebc439cd92d1a). Работа начата на [e8cdb33](https://github.com/asukhoy/HookahRent/commit/e8cdb336224b843e12086197632f31f80753bacd) (8ba8240 + только `.agents/skills`), затем перенесена на 51fd698 — см. [перенос между версиями](#перенос-результатов-с-e8cdb33-на-51fd698) |
| CI | [8ba8240 — success](https://github.com/asukhoy/HookahRent/actions/runs/50142833963), [e8cdb33 — success](https://github.com/asukhoy/HookahRent/actions/runs/50144187861), [51fd698 — success](https://github.com/asukhoy/HookahRent/actions/runs/50157841659), [ac6d448 — success](https://github.com/asukhoy/HookahRent/actions/runs/50162961290) и [его артефакт](https://github.com/asukhoy/HookahRent/actions/runs/50162961290/artifacts/17166153695). Прогон ac6d448 относится к исходному снимку до доработки CI. |
| Среда | WSL2 Ubuntu 24.04, OpenJDK 21.0.12.1, Maven 3.8.7 (README требует 3.9; сборка на 3.8.7 прошла), Docker 28.0.1 |
| БД | отдельный контейнер `postgres:16-alpine@sha256:e7642ac3e515e24afb33f63eb6a21f3326e4c0ae6110129f5ef206ee48502c93` (тот же digest, что в CI), PostgreSQL 16.16, 127.0.0.1:55438, база `server_tests`. Каждый контекст Spring получает свою схему `t_…`, удаляемую при завершении JVM |

## Как повторить

Переменные `TEST_DB_URL`, `TEST_DB_USER`, `TEST_DB_PASSWORD` — как в [README](README.md). Без них тесты сами поднимают PostgreSQL 16 через Testcontainers (нужен Docker).

```bash
mvn -B clean verify
python3 ops/verification.py check-tests
mvn '-Dtest=StaleAuthorityRaceTest,PointCodeLimitTest' test   # выборочный запуск, как в test-local-changes
git apply evidence/ek3-tests/mutations/M1-stale-authority.patch   # проверка чувствительности тестов
mvn '-Dtest=StaleAuthorityRaceTest,ServerTest#reassignmentAndRevocation' test
git checkout -- src/main                                  # обязательно вернуть исходный код
```

Выборочный прогон может заменить XML основного набора. Для отдельного ручного запуска `known-defect` сохраняйте XML в новый каталог и передавайте фактический код Maven классификатору.

```bash
reports="$(mktemp -d)"
if mvn -B -ntp -Dgroups=known-defect -Dtest.excludedGroups= \
    '-Dtest=KnownDefectsTest,ProdProfileTest' "-Dtest.reportsDirectory=$reports" test; then
  mvn_status=0
else
  mvn_status=$?
fi
python3 ops/known-defects-report.py "$reports" "$mvn_status"
```

`expected_defect` требует совпадения теста и ожидаемого утверждения. `unexpected_pass` требует повторной проверки и согласования снятия тега с автором исправления. `test_or_environment_error`, `missing_or_skipped` и `unexpected_failure` оставляют дефект неподтверждённым для этого прогона. Нулевой код классификатора означает, что ожидаемые дефекты воспроизвелись. Исходный Maven при этом завершился с кодом 1.

## Итог прогонов

Строки Maven — в [runs.txt](evidence/ek3-tests/runs.txt), отчёты Surefire финального прогона — в [surefire/](evidence/ek3-tests/surefire/).

| Прогон на кандидате (51fd698) | Результат |
|---|---|
| **Финальный полный** `mvn -B clean verify`, один раз в конце | **132 теста** (31 у автора + 101 новый), 0 отказов, 0 пропусков |
| Выборочный, по затронутому изменениями 51fd698 и правками тестов: RouteMatrix, ProdProfile, AuditAndSecurityLog, StartupKey, ServerTest | 51 тест, 1 отказ — новый дефект D7. После выделения D7 ProdProfileTest: 2/2 |
| Только тесты автора с покрытием | 31 тест, успешно; 97,9% строк, 72,9% ветвей |
| `known-defect` | 6 из 6 падают ожидаемым образом — см. [дефекты](#дефекты-и-расхождения) |
| Мутации M1–M3 | новые тесты обнаруживают все три, тесты автора — ни одну — см. [почему](#почему-прежние-тесты-это-пропускали) |

| Прогон на e8cdb33 (до переноса) | Результат |
|---|---|
| Нетронутый e8cdb33, `mvn -B clean verify` | 28 тестов автора воспроизведены, 0 отказов |
| Полный с новыми тестами | 131 тест, 0 отказов. Первая попытка дала 2 отказа: ошибка в моём `tenDenialsRaiseWarn` (исправлена) и расхождение D6 (вынесено в `known-defect`) |
| Гонки 5 раз подряд, каждый новый тест гонки — `@RepeatedTest(3)` | 5 × 50 тестов, 0 отказов: каждый сценарий гонки выполнен 15 раз. Пятый повтор однажды прерван пользователем и запущен заново |
| Testcontainers без `TEST_DB_URL` | контейнер поднят за 3 с, 4 теста успешно |

## Перенос результатов с e8cdb33 на 51fd698

Правило `evidence-version`. 51fd698 изменил:

| Изменение | Затронутые проверки | Что сделано |
|---|---|---|
| `Accounts.login` | все тесты, использующие вход | вошли в финальный прогон |
| `SecurityConfig`: отказ на `/actuator/**`, `/swagger-ui`, `/v3/api-docs` для вошедшего — 404 | ProdProfileTest | ожидание ужесточено до точного 404; найден D7 |
| probes health выключены | ProdProfileTest | D6 закрыт, дословный критерий перенесён в обычные тесты как регрессионный |
| история аренд отвергает параметры | RouteMatrixTest.sqlTextIsData | моя проверка «параметры игнорируются» удалена; это покрывает `historyRejectsUnknownParameters` автора |
| новые тесты автора `securityLogAttributionAndWarning`, `allAdminOperationsRequireAdmin` | мои `loginAttemptsAreJournaledWithoutSecrets`, `tenDenialsRaiseWarn`, админская часть матрицы ролей | дубли удалены, матрица ролей сокращена до 17 неадминистративных операций |

`Store`, `Rentals`, `Cases`, `schema.sql` и метод `ServerTest#simultaneousReturnAndDeadline` между версиями не менялись. Поэтому пятикратный повтор гонок и десятикратный повтор старого теста под M3 с e8cdb33 не повторялись. Гонки один раз вошли в финальный прогон (3 повтора каждой), мутации M1–M3 выполнены на 51fd698 заново.

## Изоляция и порядок

- **Фикстуры на тест** (`ci-fixtures`). Новые тесты не используют учебные данные и `reset()`. Каждый тест создаёт свои точки, наборы с верной цифрой Дамма и учётные записи. Аккаунты вставляются в БД, чтобы не расходовать лимит регистраций, а токен берётся через настоящий `/api/auth/login`. Порядок методов не важен.
- **Фоновая задача.** В тестовом контексте `@Scheduled maintain()` не планируется (подменён `TaskScheduler`), тест вызывает `rentals.maintain()` в нужный момент. Схема своя на каждый контекст Spring.
- **Правки `ServerTest`.** Тела тестов не менялись, правок две:
  - БД берётся через `TestDatabase` — нужно для Testcontainers;
  - добавлен `@DirtiesContext`: после `cleanup()` его контекст оставался в кэше, и задача брала ту же advisory-блокировку 740721 на удалённой схеме во время следующих классов.
- **Порядок в гонках** (`state-concurrency`, управляемый барьер). Для T-04/05 и спора тест держит `SELECT … FOR UPDATE` на конкретной строке в отдельном соединении. Затем запускает операцию X и ждёт по `pg_locks`, пока она заблокирована или завершилась, потом запускает Y и освобождает строку. Способ не опирается на глобальную блокировку сервера. Для T-07 тест держит саму серверную блокировку `pg_advisory_xact_lock(740721)`: сценарий как раз про запрос, ожидающий *до* проверки полномочий. Каждое ожидание ограничено 10 с.

## Сценарии P0

| Связь | Тест | Ожидание | Факт HTTP | Состояние БД после |
|---|---|---|---|---|
| T-03 · SR-DS-09 · D-03 | `PointCodeLimitTest.parallelWrongCodesLockOnlyTheirPoint` ×3 | 8 неверных кодов от трёх партнёров точки A одновременно с верной выдачей в B: проверено ровно 5 | 5 × 404, 3 × 429; выдача в B — 200. Верный код в A во время блокировки — 429. Новая выдача в B во время блокировки A — 200. После сдвига окна: неверный — 404, верный — 200 | `failures=5`, `locked_until > now()` у A; у B счётчика нет. Бронь A `BOOKED`, `started_at` пуст, набор `RESERVED` в A, после 429 счётчик не вырос. После окна `failures=1`, затем `ACTIVE`/`IN_RENT`. 429 записаны в журнал без кода брони |
| T-04 · SR-DS-13 · D-02 | `LifecycleRaceTest.issueBeforeCancel` / `cancelBeforeIssue` ×3 | выдача и отмена одной брони в двух порядках | 200 / 409; отмена 200 / выдача 404 | `ACTIVE`+`IN_RENT`, ISSUE в аудите 1 раз / `CANCELLED`+`READY` в своей точке; код отменённой брони засчитан как неверный |
| T-03/04 · SR-DS-09 | `issueBeforeExpiryJob` / `expiryJobBeforeIssue` ×3 | истёкшая неотменённая бронь: выдача и задача в двух порядках | выдача 404 в обоих порядках | `CANCELLED`, набор `READY`, `started_at` пуст |
| T-05 · SR-DS-13/20 · D-02 | `returnBeforeOverdueJob` / `overdueJobBeforeReturn` ×3 | возврат аренды 25-часовой давности в другой точке и просрочка в двух порядках: одинаковый итог | 200, `cost=1500`, `penalty=500`, `late=true` в обоих | `COMPLETED`, штраф 500 (не 10000), точка возврата B, набор `NEEDS_SANITATION` в B, долг есть, RETURN 1 раз. Во втором порядке аудит подтверждает промежуточный `OVERDUE` |
| T-04 · SR-DS-12 · контрпример D-02 | `bookingBeforeOverdueJob` / `overdueJobBeforeBooking` ×3 | бронь должника одновременно с просрочкой | 409 в обоих порядках | брони нет, свободный набор `READY`; аренда `OVERDUE`, набор `LOST`, долг есть |
| SR-DS-20 | `overdueJobIsIdempotentUnderContention` ×3 | две задачи на одну аренду | — | штраф 10000 один раз, один переход аренды |
| T-07 · SR-DS-02 · D-01 | `StaleAuthorityRaceTest.reassignmentCommittedWhileIssueWaits` ×3 | партнёр A ждёт блокировку, в отдельной транзакции его переводят в B | старый токен: выдача в A — 404, выдача по брони B — 200; другой партнёр A — 200 | обе брони не изменились до разрешённых выдач; отказ засчитан в счётчике B, у A — 0 |
| T-07 · SR-DS-16 · D-01 | `blockCommittedWhileIssueWaits` ×3 | партнёра блокируют, пока запрос ждёт | 404 (не 401 — D3); следующий запрос — 401 | бронь и набор не изменились |
| T-07 через API | `adminReassignmentQueuedAheadOfIssue`, `adminBlockQueuedAheadOfIssue` ×3 | запрос администратора в очереди перед выдачей | администратор 200, выдача 404; после блокировки 401 | без изменений до разрешённой выдачи |

## Сценарии P1

| Связь | Тест | Факт |
|---|---|---|
| SR-DS-18 | `AuditAndSecurityLogTest.adminOperationIsAuditedWithReasonAndSnapshots` | Блокировка без причины — 400: аккаунт `ACTIVE`, токен действует, аудита нет. С причиной — запись `block`/`ACCOUNT`/причина/исполнитель и снимок `app_user` ACTIVE→BLOCKED от того же исполнителя в то же время (одна транзакция). В снимке нет e-mail, телефона, хеша и версии токена |
| SR-DS-18 | `partnerIssueAndReturnAreAudited` | ISSUE и RETURN с исполнителями-партнёрами. Переходы BOOKED→ACTIVE→COMPLETED от выдавшего и принявшего партнёра, без кода брони и столбца `booking_code` |
| SR-DS-18 | `auditCannotBeChanged`, `runtimeRoleCannotAlterAudit` | Владелец: UPDATE, DELETE, TRUNCATE — `immutable audit`, запись и число строк не меняются. Роль с правами из [runtime-grants.sql](ops/runtime-grants.sql): INSERT проходит; UPDATE, DELETE, TRUNCATE, `CREATE TABLE`, `DROP TRIGGER` — SQLSTATE 42501. Дополняет `ops/verify-runtime.py` автора: проверка идёт при каждом `mvn verify` |
| SR-DS-21 | `errorBodiesCarryTheResponseRequestId` | 400, 401, 403, 404, 405, 409, 429, 500: тело ровно `{code,message,requestId}`, requestId совпадает с заголовком, нет `org.springframework`, `java.`, `SQL`, `Exception`, текста ошибки. Для 401/403/404/429 есть запись с тем же `request_id`; для 500 в логе `request=<id> error=…`. Сорвавшийся возврат откатился, повтор — 200 |
| SR-DS-21 | `bindingCheckFailureFailsClosed` | Сбой SQL при проверке точки партнёра — обобщённый 500; бронь `BOOKED`, набор `RESERVED`, счётчик кодов не вырос, ISSUE нет; после восстановления выдача 200 |
| SR-DS-05 | `ProdProfileTest.documentationAndActuatorAreClosed` | prod без учебных аккаунтов. Swagger UI, `/v3/api-docs`, swagger-config, env, heapdump, configprops, beans, mappings, loggers, threaddump, `health/db`, `health/liveness`, `health/readiness`: гость 401, клиент и администратор 404, тело — только объект ошибки, без ключа, пароля БД и HTML. Корень `/actuator`: гость 401, вошедший 403 (D7). `/actuator/health` — ровно `{"status":"UP"}`. Пересекается с R5 автора (9 маршрутов × 2 состояния) и добавляет клиента, 5 путей и проверку утечек |
| SR-DS-15 | `forgedTokensAreRejectedWithoutSideEffects` | Варианты, которых нет у автора: `alg:none`, подмена `sub` на администратора со старой подписью, HS512 и RS256 на ключе сервера, усечённая и пустая подпись, `ver` строкой. Все 401 на блокировке клиента и `/auth/me`; аккаунт `ACTIVE`, аудит не изменился; настоящий токен администратора — 200 |
| SR-DS-07 | `StartupKeyTest` | Настоящий запуск в prod без ключа, с пустым, 16- и 31-байтным ключом и не-Base64: запуск прерван с причиной (`Could not resolve placeholder 'JWT_SECRET'` / `JWT_SECRET requires 256 bits` / `Illegal base64`), порт не открыт, ключа нет ни в исключении, ни в логе. Контроль с 32 байтами: health 200, после остановки порт закрыт |
| Тариф | `BillingAndDisputeTest.partnerReturnBoundaries` (8) | Через партнёра, запас ±10 с: 0 с → 150; 59:50 → 150; 60:10 → 300; 8:59:50 → 1350; 9:00:10 → 1500 (лимит); 10:00:10 → 1500; 23:59:50 → без штрафа и долга; 24:00:10 → штраф 500 и долг |
| Тариф | `forcedCloseExactBoundaries` (5) | Закрытие администратором с точным временем: 0 → 150; ровно 1 ч → 150; 1 ч + 1 мкс → 300; 24 ч − 1 мкс → без опоздания; ровно 24 ч → штраф 500 и долг. Граница 24 ч совпадает с SQL-условием `<=` у партнёра |
| Споры | `repeatedDecisionDoesNotChangeState`, `concurrentDecisionsHaveOneWinner` ×3 | Повторный отказ и запоздалое принятие — 409; спор, аренда и аудит без изменений. Два администратора одновременно: 200 и 409, решение и `resolved_by` первого, один RESOLVE |
| Корректировка | `correctionOfClosedRental`, `invalidCorrectionsAreRejected`, `closedOrBookedRentalsCannotBeClosedAgain` | Поздняя закрытая аренда исправлена на +2 ч: 300, штраф 0. Набор, уже забронированный другим, не тронут. Долг остаётся до `debt/clear`, как в README. Позже факта, другая точка, до начала, в будущем, без точки — 400 без изменений и аудита. Повторное закрытие — 409; спор по брони её не переписывает — 409 |
| Санитария | `damageRepairAndRepeatedSanitation`, `rentedKitIsOutOfReach` | DAMAGED → `REPAIR`; повторная отметка и CLEANED на ремонте — 404; бронь в точке — 409; администратор не может сразу перевести в READY (400), только в NEEDS_SANITATION; после обработки READY, повтор 404, бронь 200. Набор в аренде: обработка, ремонт, перемещение — 404, удаление — 409. Возврат по брони — 404 |

Пробелы на границе API закрыты в `RouteMatrixTest`:

- **SR-DS-04** (`testing-roles`, `testing-preconditions`, `access-side-effects`). 17 неадминистративных операций × чужие роли = 31 проверка на **настоящих объектах**: бронь клиента и набор точки партнёра, с корректными телами запросов. Гость 401, чужая роль 403. После отказов бронь, набор, счётчик кодов, споры и аудит не изменились; затем та же выдача уполномоченным партнёром — 200. 22 админ-операции покрывает `allAdminOperationsRequireAdmin` автора. Маршрут вне спецификации закрыт, `/api/admin/app_user` — 404 без данных.
- **SR-DS-03**: ответы партнёру без контактов и кодов брони; администратор их видит.
- **SR-DS-17**: `cost`, `returnedAt`, `@class`, `status`, обёртка типа — 400 без изменений.
- **SR-DS-10**: SQL в тексте спора сохраняется дословно; `/api/rentals/1 OR 1=1` — 400.
- **SR-DS-14**: соседний аккаунт с того же IP входит; после окна вход проходит.
- **SR-DS-08**: разные хеши `$2a$11$` для одинаковых паролей, пароля нет в БД и логе.

Модульные тесты без БД: `KitCodeTest` (Дамм на всех 1000 телах, более 36 000 опечаток и перестановок, неверные форматы, самопроверка эталонной таблицы) и `BookingCodeTest` (10 000 кодов, алфавит, частоты ±7σ, повтор при совпадении, `SecureRandom`).

## Почему прежние тесты это пропускали

Тесты автора на 51fd698 покрывают **97,9% строк и 72,9% ветвей**; со всеми тестами — 98,8% и 85,6% ([CSV](evidence/ek3-tests/)). Покрытые строки не доказывают поведение при другом порядке событий (`evidence-coverage`).

Свойства подтверждены на **неизменённом** сервере (`testing-existing`). Чтобы показать, что негативные проверки ловят нарушение (`testing-negative`), выполнены три временные мутации. Это проверка чувствительности тестов, а не исправление дефекта: патчи не применяются при сборке и не попадают в `src` ([патчи и результаты](evidence/ek3-tests/mutations/)).

| Мутация | Гипотеза | Тесты автора | Новые тесты |
|---|---|---|---|
| **M1** · `actor()` читает аккаунт и привязку до ожидания блокировки | последовательный тест меняет привязку *до* запроса, поэтому место чтения не важно | `reassignmentAndRevocation`, `createPartnerAndPreventPrivilegeEscalation` **проходят** | `StaleAuthorityRaceTest` 12/12 падают: выдача со старыми полномочиями — **200**, набор `IN_RENT` |
| **M2** · `lock()` пустой | последовательный `codeLimit` не видит гонку «проверил счётчик — записал» | `codeLimit`, `race`, `twoPointsOneClient`, `concurrentCodeUse` **проходят** | `PointCodeLimitTest` 3/3: **8 проверенных кодов вместо 5**; `concurrentDecisionsHaveOneWinner` 3/3: второй администратор получил **200 и перезаписал ACCEPTED на REJECTED** |
| **M3** · задача выбирает строки, потом пишет `OVERDUE` по id без условия статуса и без блокировки (D-02, шаг 6) | `simultaneousReturnAndDeadline` не управляет порядком | `overdue`, `simultaneousReturnAndDeadline` проходят; на e8cdb33 второй повторён 10 раз — **10 из 10 зелёные** | `returnBeforeOverdueJob` 3/3: принятый набор остаётся **`OVERDUE`** со штрафом за утерю. `overdueJobBeforeReturn` проходит: опасен только первый порядок |

Ещё два наблюдения из экспериментов.

- **Защита на уровне схемы.** Под M2 тесты «выдача против отмены» не упали: ответ 409, итог корректен. По коду причина — CHECK `kit_location_matches_status`: запоздавшая отмена ставит `READY` набору без точки и откатывается (`design-defense`). Это объяснение по чтению кода, отдельно не проверено.
- **Условие M3.** Ради той же CHECK наивная задача M3 обнуляет `point_id`; иначе она упала бы на ограничении, и дефект остался бы невидим.

**Влияние на допуск.** До этих тестов свойства T-07, общий лимит T-03 и итог T-05 в опасном порядке подтверждались только проверками, которые проходят и на заведомо неверной реализации. На кандидате они подтверждены проверками, отличающими правильный механизм от наивного; нарушений этих свойств не найдено. Гарантия держится на одной глобальной блокировке. При её изменении M1–M3 нужно повторить: это готовый регрессионный критерий.

## Дефекты и расхождения

Воспроизводятся тестами с тегом `known-defect`, по умолчанию исключены из сборки. На 51fd698 все 6 падают ([факт](evidence/ek3-tests/known-defects.txt)). Серверная логика не менялась: решение за автором сервера. Серьёзность — моя оценка.

| # | Требование | Ожидание | Факт | Серьёзность и предложение |
|---|---|---|---|---|
| D1 | SR-DS-13, общее правило design-case | возврат по аренде в статусе «бронь» — 409 | 404 | низкая, переход не происходит. 409 для найденного набора или уточнить SR-DS-13 |
| D2 | SR-DS-13 | отметка «обработан» набора в аренде — 409 | 404 | низкая, то же |
| D3 | D-01, SR-DS-16 | заблокированный получает 401 | запрос, ожидавший блокировку, получает 404: аккаунт после ожидания не найден | низкая, fail closed соблюдён. Возвращать 401, если аккаунт пропал после фильтра |
| D4 | README, D-02 (долг) | корректировка оплаченной поздней аренды не возвращает долг | опоздание погашено `debt/clear`, затем по спору время возврата исправлено на час раньше, но после срока: `has_debt` снова `true` при том же штрафе 500 | **средняя**: ошибочный долг блокирует бронирование. В `Cases.finish` не трогать `has_debt` закрытой аренды, как обещает README, или ставить долг только при росте штрафа |
| D5 | SR-DS-21 | полный стек-трейс в журнале под requestId | `request=<id> error=<класс>`, без причины и стека | низкая для клиента, мешает расследованию (`errors-diagnostics`). Логировать исключение целиком |
| D7 | SECURITY-REVIEW R5 | вошедший получает 404 на всех закрытых диагностических путях | `/actuator` без слэша — 403 `FORBIDDEN`: правило проверяет префикс `/actuator/` | очень низкая: отказ без содержимого. Неполнота исправления R5 на соседнем пути (`testing-regression`); добавить `/actuator` в условие |

**D6 закрыт.** На e8cdb33 `/actuator/health` в prod отдавал `{"groups":["liveness","readiness"],"status":"UP"}` вместо критерия SR-DS-05. Закрыт в 51fd698; дословная проверка теперь входит в регрессионный набор и проходит.

Наблюдения без требования:

- отклонённая попытка партнёра после перевода засчитывается в счётчике **новой** точки;
- код отменённой брони считается неверным;
- задача берёт `now()` начала своей транзакции, поэтому бронь, истёкшая во время ожидания блокировки, отменяется в следующем запуске — выдачу по ней не пропускает проверка `clock_timestamp()`.

## Покрытие SR-DS-01…23

«Автор» — 31 тест `ServerTest` на 51fd698; «новые» — эта работа.

| SR | Автор | Новые | Состояние |
|---|---|---|---|
| 01 | ownerOnly | — | покрыто |
| 02 | crossPointReturnAndCleaning, adminActsAtSelectedPoint, reassignmentAndRevocation | StaleAuthorityRaceTest | покрыто, включая ожидающий запрос |
| 03 | crossPointReturnAndCleaning | partnerSeesNoClientContactsOrCodes | покрыто; ответы партнёру в OpenAPI не типизированы |
| 04 | allAdminOperationsRequireAdmin (22), roles | everyDocumentedRouteRejectsForeignRoles (17) | все 39 операций |
| 05 | — (R5 вне JUnit) | ProdProfileTest | покрыто; D7 |
| 06 | — | — | вне тестов: SBOM и Trivy в CI |
| 07 | signedInvalidTokens (конструктор) | StartupKeyTest | покрыто; поиск секретов — gitleaks в CI |
| 08 | validation | passwordsAreSaltedAndNotLogged | покрыто |
| 09 | codeLimit, concurrentCodeUse, queuedIssueMustRecheckExpiry | PointCodeLimitTest, BookingCodeTest, LifecycleRaceTest | покрыто |
| 10 | historyRejectsUnknownParameters | sqlTextIsData | покрыто; Semgrep не запускался |
| 11 | race | — | покрыто |
| 12 | twoPointsOneClient, simultaneousReturnAndDeadline | бронь/просрочка в обоих порядках | покрыто, включая контрпример D-02 |
| 13 | — | LifecycleRaceTest, BillingAndDisputeTest | покрыто; D1, D2 |
| 14 | loginLimit, securityLogAttributionAndWarning (429) | loginLimitIsPerAccountAndExpires | частично: «другой IP» не проверен, сервер слушает только 127.0.0.1 |
| 15 | signedInvalidTokens (6 вариантов) | forgedTokens (7 вариантов) | покрыто |
| 16 | reassignmentAndRevocation, createPartnerAndPreventPrivilegeEscalation | StaleAuthorityRaceTest | покрыто; D3 |
| 17 | validation, noCoercionAndNoLeakedDetails, differentRolesCannotReuseClientInput | undeclaredFieldsAreRejected | покрыто |
| 18 | auditIsImmutable, forcedCloseAndRejection | 4 теста аудита, роль приложения | покрыто |
| 19 | securityLogAttributionAndWarning | (журнал отказов в errorBodies…) | покрыто |
| 20 | atomicRollback, raceReturnAndRollbackForUnexpectedError, overdue | возврат/просрочка в обоих порядках, идемпотентность, откат с повтором | покрыто |
| 21 | raceReturnAndRollbackForUnexpectedError, noCoercionAndNoLeakedDetails | errorBodies…, bindingCheckFailureFailsClosed | покрыто; D5 |
| 22 | guardRegistration | — | покрыто |
| 23 | crossPointReturnAndCleaning | KitCodeTest | покрыто |

## Изменения

- **Новые тестовые классы** в `src/test/java/ru/dobryaki/dymsher/`:
  - инфраструктура: `TestDatabase`, `ApiTestBase`;
  - интеграционные: `PointCodeLimitTest`, `LifecycleRaceTest`, `StaleAuthorityRaceTest`, `AuditAndSecurityLogTest`, `ProdProfileTest`, `StartupKeyTest`, `BillingAndDisputeTest`, `RouteMatrixTest`, `KnownDefectsTest`;
  - модульные: `KitCodeTest`, `BookingCodeTest`.
- **`ServerTest`**: две строки инфраструктуры, см. «Изоляция».
- **`pom.xml`**: JaCoCo 0.8.13 (отчёт на `verify`); `testcontainers-postgresql` (версия из Spring Boot, 2.0.5); исключение тега `known-defect`.
- **`.github/workflows/server.yml`**: в артефакт добавлен `jacoco.csv`.
- **`README.md`**: ссылка на этот отчёт.
- **`evidence/ek3-tests/`**: сводка прогонов, Surefire, CSV покрытия, патчи и результаты мутаций.
- Серверный код не менялся.

## Ограничения

- Всё выполнено локально; запуска CI по кандидату нет.
- Порядок в T-07 задаётся через внутреннюю блокировку сервера: при смене механизма тест нужно адаптировать.
- Нагрузочного испытания нет.
- SR-DS-14 «вход с другого IP» не проверен.
- Объяснение поведения M2 на «выдаче против отмены» — по коду, без отдельного эксперимента.

## Черновики записей о вкладе

Человеческую проверку подтверждает сам участник — заполните поля в угловых скобках. 31 тест `ServerTest` в эти записи не входит.

**CONTRIBUTIONS.md**

| Результат | Вклад | Проверяемый след |
|---|---|---|
| Подтверждение свойств T-03, T-05, T-07 при конкурентных запросах | <участник> поставил задачу и проверил тесты с управляемым порядком операций: общий лимит кодов точки; оба порядка выдачи/отмены/истечения, возврата/просрочки и брони/просрочки; смена привязки и блокировка партнёра во время ожидания. Мутации M1–M3 показали, что тесты автора проходят на неверной реализации, а новые её обнаруживают. На кандидате свойства подтверждены; найдено 6 открытых расхождений (D1–D5, D7), D6 закрыт автором | <коммит>; [TESTS-EK3.md](TESTS-EK3.md), [mutations/](evidence/ek3-tests/mutations/) |
| Автоматизированная проверка API и конфигурации | Профиль prod, запуск без стойкого ключа JWT, матрица ролей на настоящих объектах, аудит и роль приложения в БД, расчёты и споры, модульные тесты кодов; Testcontainers и JaCoCo в сборке. Итог: `mvn -B clean verify` — 132 теста, 0 отказов | <коммит>; [runs.txt](evidence/ek3-tests/runs.txt), <ссылка на запуск CI> |

**AI_USAGE.md**

- **Задача:** дополнить проверки REST API по задаче ЭК3 (P0/P1), найти пробелы и дефекты, не повторяя существующие тесты.
- **Использование ИИ:**
  - Claude (Claude Code, Opus 5.5) изучил документацию, код и навыки `.agents/skills`, написал тестовые классы, инфраструктуру, изменения `pom.xml` и мутационные патчи, запустил прогоны на локальной тестовой БД и составил этот отчёт.
  - После выхода 51fd698 перенёс работу, убрал дубли тестов автора и перепроверил затронутые свойства.
  - В ходе работы ИИ допустил и сам обнаружил ошибки: опечатку в эталонной таблице Дамма теста (добавлена самопроверка таблицы), слишком широкую проверку журнала и завышенное покрытие из-за накопленного `jacoco.exec` (замер повторён на чистом файле).
- **В проект вошло:** тестовые классы, изменения `pom.xml`, `ServerTest`, workflow, README, `evidence/ek3-tests`, `TESTS-EK3.md`. Серверный код не менялся.
- **Проверка человеком:** <что именно участник прочитал, перезапустил и с чем сверил; заполняет участник>.
