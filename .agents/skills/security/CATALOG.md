# DevSecOps · каталог навыков

Для выбора по задаче найдите нужный результат в таблице. Чтобы найти навык для конкретного правила, ищите по его ID в разделе «Покрытие». Каждый каталог навыка содержит собственные инструкции и локальные карточки правил.

Примеры запросов используют имена навыков после их подключения. Для работы прямо из этой папки можно указать путь к нужному SKILL.md.

| Навык | Пример задачи | Правил | Основа |
|---|---|---:|---|
| [Контекст и требования безопасности](security-requirements/SKILL.md) | $security-requirements · Сформулируй требования для выдачи оборудования и критерии приёмки. | 11 | Авторский |
| [Модель угроз](security-threat-model/SKILL.md) | $security-threat-model · Обнови модель угроз после подключения внешней доставки уведомлений. | 7 | [GitHub · threat-model-analyst](https://github.com/github/awesome-copilot/blob/66ba5f9707b703ba5e699f5361e29ec86040b580/skills/threat-model-analyst/SKILL.md) |
| [Проектирование защиты](security-design/SKILL.md) | $security-design · Сравни варианты проверки подлинности справки без раскрытия её реквизитов. | 12 | Авторский |
| [Обработка внешних данных](secure-input/SKILL.md) | $secure-input · Защити поиск по фамилии и добавь тест для имени с апострофом. | 11 | [GitHub · security-review](https://github.com/github/awesome-copilot/blob/66ba5f9707b703ba5e699f5361e29ec86040b580/skills/security-review/SKILL.md) |
| [Ответы, журналы и приватность](secure-disclosure/SKILL.md) | $secure-disclosure · Раздели сообщения об ошибках для клиента и оператора, сохранив возможность расследования. | 9 | Авторский |
| [Аутентификация и временные ссылки](secure-identity/SKILL.md) | $secure-identity · Проверь логику перевыпуска и однократного использования ссылки восстановления. | 13 | Авторский |
| [Контроль доступа и аудит](secure-authorization/SKILL.md) | $secure-authorization · Разбери чтение обращения и его вложений для владельца, коллеги и руководителя. | 11 | Авторский |
| [Целостность и доступность операций](secure-state/SKILL.md) | $secure-state · Предложи безопасную запись бронирования при двух одновременных запросах. | 7 | Авторский |
| [Проверка исправлений](security-regression/SKILL.md) | $security-regression · Проверь, что отказ в отмене чужой брони вызван проверкой прав. | 10 | Авторский |
| [Воспроизводимый CI](secure-ci/SKILL.md) | $secure-ci · Проверь, что ошибка обязательного теста делает запуск неуспешным и отчёт сохраняется. | 7 | [GitHub · github-actions-hardening](https://github.com/github/awesome-copilot/blob/66ba5f9707b703ba5e699f5361e29ec86040b580/skills/github-actions-hardening/SKILL.md) |
| [Обращение с секретами](secure-secrets/SKILL.md) | $secure-secrets · Составь план действий для ключа, удалённого только из последнего коммита. | 4 | Авторский |
| [Зависимости и SBOM](secure-dependencies/SKILL.md) | $secure-dependencies · Сопоставь граф пакетов, ведомость поставки и уведомление об уязвимости. | 10 | Авторский |
| [Контейнерная поставка](secure-containers/SKILL.md) | $secure-containers · Проверь, что в рабочей стадии нет SDK и приложение запускается с минимальными правами. | 7 | [GitHub · multi-stage-dockerfile](https://github.com/github/awesome-copilot/blob/66ba5f9707b703ba5e699f5361e29ec86040b580/skills/multi-stage-dockerfile/SKILL.md) |
| [Покрытие динамических проверок](dast-evidence/SKILL.md) | $dast-evidence · Сравни два обезличенных отчёта и установи, достигнута ли закрытая операция. | 8 | Авторский |
| [Разбор результатов анализа](security-triage/SKILL.md) | $security-triage · Объясни расхождение двух отчётов и предложи записи в реестре. | 9 | Авторский |
| [Индекс свидетельств](security-evidence/SKILL.md) | $security-evidence · Составь индекс свидетельств для кандидата и отметь неподтверждённые свойства. | 7 | Авторский |
| [Решение о выпуске](release-gate/SKILL.md) | $release-gate · Оцени выпуск, если обязательный запрет не проверен, а обновление библиотеки отложено. | 12 | Авторский |

# Покрытие

155 правил, 24 направлений. Указан основной навык для каждого правила. Покрытие означает наличие инструкции и критерия проверки, а не доказательство соответствия конкретного проекта.

## Контекст и требования безопасности · security-requirements

| ID | Правило | Карточки |
|---|---|---|
| `scope-assets` | Определите активы и последствия нарушения | [scope](security-requirements/references/scope.md) |
| `scope-boundary` | Определите границу защищаемого продукта | [scope](security-requirements/references/scope.md) |
| `scope-lifecycle` | Проверяйте безопасность при каждом существенном изменении | [scope](security-requirements/references/scope.md) |
| `scope-ownership` | Назначайте ответственность за внешние взаимодействия | [scope](security-requirements/references/scope.md) |
| `scope-standards` | Сопоставляйте практики со стандартом по фактическим результатам | [scope](security-requirements/references/scope.md) |
| `scope-transfer` | Пересмотрите допущения при переносе решения на новый продукт | [scope](security-requirements/references/scope.md) |
| `requirements-acceptance` | Задавайте наблюдаемые критерии приёмки | [requirements](security-requirements/references/requirements.md) |
| `requirements-asvs` | Проверяйте применимость пункта ASVS | [requirements](security-requirements/references/requirements.md) |
| `requirements-mechanism` | Отделяйте обязательное поведение от выбранной технологии | [requirements](security-requirements/references/requirements.md) |
| `requirements-property` | Формулируйте требования через защищаемые свойства | [requirements](security-requirements/references/requirements.md) |
| `requirements-register` | Сохраняйте устойчивые идентификаторы и приоритеты требований | [requirements](security-requirements/references/requirements.md) |

## Модель угроз · security-threat-model

| ID | Правило | Карточки |
|---|---|---|
| `model-flows` | Моделируйте движение данных по реальному сценарию | [model](security-threat-model/references/model.md) |
| `model-maintenance` | Обновляйте модель при изменении продукта | [model](security-threat-model/references/model.md) |
| `model-priority` | Обоснуйте применимость и приоритет угрозы отдельно | [model](security-threat-model/references/model.md) |
| `model-scenario` | Описывайте угрозы как конкретные сценарии ущерба | [model](security-threat-model/references/model.md) |
| `model-stride` | Проверяйте потоки по шести категориям STRIDE | [model](security-threat-model/references/model.md) |
| `model-trace` | Свяжите угрозу с требованием через общее свойство | [model](security-threat-model/references/model.md) |
| `model-trust` | Обозначайте границы доверия | [model](security-threat-model/references/model.md) |

## Проектирование защиты · security-design

| ID | Правило | Карточки |
|---|---|---|
| `design-alternatives` | Сравнивайте меры для одного и того же свойства | [design](security-design/references/design.md) |
| `design-assumptions` | Явно задайте предпосылки и пределы защиты | [design](security-design/references/design.md) |
| `design-decision` | Обосновывайте выбор защитного механизма | [design](security-design/references/design.md) |
| `design-defaults` | Определите безопасное поведение по умолчанию и при сбое | [design](security-design/references/design.md) |
| `design-defense` | Проверяйте совместное действие защитных мер | [design](security-design/references/design.md) |
| `design-document-binding` | Связывайте проверочный код с предъявленным документом | [design](security-design/references/design.md) |
| `design-least-privilege` | Выдавайте только необходимые полномочия | [design](security-design/references/design.md) |
| `design-response` | Ограничивайте состав ответа на сервере | [design](security-design/references/design.md) |
| `design-review` | Ищите контрпример и обновляйте всю цепочку | [design](security-design/references/design.md) |
| `design-separation` | Разделяйте критические обязанности | [design](security-design/references/design.md) |
| `design-surface` | Убирайте лишние точки воздействия | [design](security-design/references/design.md) |
| `design-verification` | Спроектируйте проверку выбранного механизма | [design](security-design/references/design.md) |

## Обработка внешних данных · secure-input

| ID | Правило | Карточки |
|---|---|---|
| `input-catalog` | Принимайте только разрешённые значения справочника | [input](secure-input/references/input.md) |
| `input-command` | Не собирайте команды оболочки из пользовательских строк | [input](secure-input/references/input.md) |
| `input-depth` | Ограничивайте глубину вложенных данных при разборе | [input](secure-input/references/input.md) |
| `input-format` | Ограничьте размер и проверяйте структуру до использования | [input](secure-input/references/input.md) |
| `input-normalization` | Нормализуйте по контракту до проверки и сохранения | [input](secure-input/references/input.md) |
| `input-path` | Ограничьте доступ к файлам разрешённым каталогом | [input](secure-input/references/input.md) |
| `input-semantics` | Проверяйте смысл значений и отношения полей | [input](secure-input/references/input.md) |
| `input-sql-identifiers` | Выбирайте имена полей SQL из фиксированного набора | [input](secure-input/references/input.md) |
| `input-sql` | Передавайте значения в SQL через параметры | [input](secure-input/references/input.md) |
| `input-trust` | Проверяйте недоверенный ввод на сервере | [input](secure-input/references/input.md) |
| `input-uniqueness` | Защитите уникальность канонического значения в хранилище | [input](secure-input/references/input.md) |

## Ответы, журналы и приватность · secure-disclosure

| ID | Правило | Карточки |
|---|---|---|
| `errors-diagnostics` | Сохраняйте защищённую диагностику сбоя | [errors](secure-disclosure/references/errors.md) |
| `errors-redaction` | Исключите чувствительные данные из журналов и ответов | [errors](secure-disclosure/references/errors.md) |
| `errors-response` | Не раскрывайте внутренности сервиса в ошибках | [errors](secure-disclosure/references/errors.md) |
| `http-cache` | Запрещайте хранение чувствительных ответов, если этого требует политика | [http](secure-disclosure/references/http.md) |
| `http-debug` | Ограничьте доступ к служебной диагностике | [http](secure-disclosure/references/http.md) |
| `http-fingerprint` | Сокращайте раскрытие технических сведений в ответах | [http](secure-disclosure/references/http.md) |
| `http-nosniff` | Проверяйте требуемый заголовок `nosniff` | [http](secure-disclosure/references/http.md) |
| `privacy-public` | Не публикуйте персональные сведения участников | [privacy](secure-disclosure/references/privacy.md) |
| `privacy-test-data` | Используйте синтетические данные в учебных и тестовых сценариях | [privacy](secure-disclosure/references/privacy.md) |

## Аутентификация и временные ссылки · secure-identity

| ID | Правило | Карточки |
|---|---|---|
| `identity-authentication` | Отделяйте установление личности от проверки полномочий | [identity](secure-identity/references/identity.md) |
| `identity-context` | Получайте роль и владельца из доверенного контекста | [identity](secure-identity/references/identity.md) |
| `identity-device` | Привяжите телеметрию к проверенному устройству | [identity](secure-identity/references/identity.md) |
| `identity-enumeration` | Не выдавайте существование учётной записи при входе | [identity](secure-identity/references/identity.md) |
| `identity-link-disclosure` | Не раскрывайте состояние ссылки при отказе | [identity](secure-identity/references/identity.md) |
| `identity-link-lifetime` | Проверяйте срок и отзыв маркера при обращении | [identity](secure-identity/references/identity.md) |
| `identity-link-randomness` | Исключите предсказуемую генерацию публичных кодов | [identity](secure-identity/references/identity.md) |
| `identity-link-recipient` | Учитывайте передачу персональной ссылки постороннему | [identity](secure-identity/references/identity.md) |
| `identity-link-replacement` | Отзывайте старую ссылку при перевыпуске | [identity](secure-identity/references/identity.md) |
| `identity-link-replay` | Погашайте одноразовую ссылку при первом успешном использовании | [identity](secure-identity/references/identity.md) |
| `identity-password` | Хешируйте пароли адаптивной функцией с индивидуальной солью | [identity](secure-identity/references/identity.md) |
| `identity-salt` | Генерируйте отдельную случайную соль для каждого пароля | [identity](secure-identity/references/identity.md) |
| `identity-verifier` | Проверяйте пароль библиотечной функцией | [identity](secure-identity/references/identity.md) |

## Контроль доступа и аудит · secure-authorization

| ID | Правило | Карточки |
|---|---|---|
| `access-existence` | Скрывайте существование недоступного объекта, когда это чувствительно | [access](secure-authorization/references/access.md) |
| `access-horizontal` | Проверяйте доступ к каждому объекту в пределах одной роли | [access](secure-authorization/references/access.md) |
| `access-matrix` | Определите матрицу полномочий до реализации | [access](secure-authorization/references/access.md) |
| `access-paths` | Обеспечьте проверку на каждом пути к ресурсу | [access](secure-authorization/references/access.md) |
| `access-scope` | Проверяйте принадлежность подразделению и область выборки | [access](secure-authorization/references/access.md) |
| `access-server` | Применяйте ограничения на сервере независимо от интерфейса | [access](secure-authorization/references/access.md) |
| `access-side-effects` | Не допускайте побочных изменений при отказе | [access](secure-authorization/references/access.md) |
| `access-state` | Разделяйте право на действие и допустимость перехода состояния | [access](secure-authorization/references/access.md) |
| `access-vertical` | Проверяйте право на каждую привилегированную операцию | [access](secure-authorization/references/access.md) |
| `audit-accountability` | Обеспечьте прослеживаемость привилегированного действия | [audit](secure-authorization/references/audit.md) |
| `audit-integrity` | Защитите историю событий от переписывания | [audit](secure-authorization/references/audit.md) |

## Целостность и доступность операций · secure-state

| ID | Правило | Карточки |
|---|---|---|
| `state-concurrency` | Предотвращайте конфликт бронирований при конкурентной записи | [state](secure-state/references/state.md) |
| `state-interval` | Отклоняйте недопустимые интервалы бронирования | [state](secure-state/references/state.md) |
| `state-stale` | Проверяйте актуальное состояние в момент операции | [state](secure-state/references/state.md) |
| `state-transition` | Меняйте владельца только через подтверждённую предметную операцию | [state](secure-state/references/state.md) |
| `availability-attempts` | Ограничьте серию неверных обращений | [availability](secure-state/references/availability.md) |
| `availability-isolation` | Локализуйте исчерпание ресурсов вспомогательной функцией | [availability](secure-state/references/availability.md) |
| `availability-volume` | Ограничьте объём и частоту входящего потока | [availability](secure-state/references/availability.md) |

## Проверка исправлений · security-regression

| ID | Правило | Карточки |
|---|---|---|
| `testing-cause` | Устраняйте причину нарушения | [testing](security-regression/references/testing.md) |
| `testing-confidence` | Отличайте уверенность инструмента от тяжести и приоритета | [testing](security-regression/references/testing.md) |
| `testing-evidence` | Собирайте доказательство исправления от причины до результата | [testing](security-regression/references/testing.md) |
| `testing-existing` | Подтверждайте работающую защиту без искусственной уязвимости | [testing](security-regression/references/testing.md) |
| `testing-negative` | Докажите, что негативная проверка обнаруживает нарушение | [testing](security-regression/references/testing.md) |
| `testing-positive` | Подтверждайте сохранение разрешённой операции | [testing](security-regression/references/testing.md) |
| `testing-preconditions` | Подтверждайте предусловия негативного теста | [testing](security-regression/references/testing.md) |
| `testing-regression` | Определяйте область регрессии из изменённого механизма | [testing](security-regression/references/testing.md) |
| `testing-reproduction` | Воспроизводите нарушение на известной версии | [testing](security-regression/references/testing.md) |
| `testing-roles` | Проверяйте запрет для вошедшего пользователя без нужной роли | [testing](security-regression/references/testing.md) |

## Воспроизводимый CI · secure-ci

| ID | Правило | Карточки |
|---|---|---|
| `ci-artifacts` | Сохраняйте паспорт прогона и первичные результаты | [ci](secure-ci/references/ci.md) |
| `ci-clean` | Собирайте из чистого состояния с зафиксированной средой | [ci](secure-ci/references/ci.md) |
| `ci-failure` | Завершайте запуск CI ошибкой при сбое обязательной проверки | [ci](secure-ci/references/ci.md) |
| `ci-fixtures` | Восстанавливайте исходное состояние стенда | [ci](secure-ci/references/ci.md) |
| `ci-readiness` | Дожидайтесь готовности зависимостей по наблюдаемому признаку | [ci](secure-ci/references/ci.md) |
| `ci-runtime` | Различайте сборку образа и работу запущенного экземпляра | [ci](secure-ci/references/ci.md) |
| `ci-trigger` | Свяжите обязательные запуски CI с изменениями | [ci](secure-ci/references/ci.md) |

## Обращение с секретами · secure-secrets

| ID | Правило | Карточки |
|---|---|---|
| `secrets-delivery` | Отделяйте секреты от исходников и публичных параметров | [secrets](secure-secrets/references/secrets.md) |
| `secrets-history` | Проверяйте историю изменений на секреты | [secrets](secure-secrets/references/secrets.md) |
| `secrets-image` | Не допускайте попадания секретов в образ и слои | [secrets](secure-secrets/references/secrets.md) |
| `secrets-revoke` | Отзывайте скомпрометированные ключи в первую очередь | [secrets](secure-secrets/references/secrets.md) |

## Зависимости и SBOM · secure-dependencies

| ID | Правило | Карточки |
|---|---|---|
| `sca-advisory` | Сверяйте идентичность пакета и затронутые версии | [sca](secure-dependencies/references/sca.md) |
| `sca-graph` | Восстанавливайте прямые и транзитивные зависимости | [sca](secure-dependencies/references/sca.md) |
| `sca-priority` | Не подменяйте приоритет продукта числом CVSS | [sca](secure-dependencies/references/sca.md) |
| `sca-reachability` | Установите достижимость уязвимой функции | [sca](secure-dependencies/references/sca.md) |
| `sca-refresh` | Пересматривайте поставленные версии при появлении новых сведений | [sca](secure-dependencies/references/sca.md) |
| `sca-remediation` | Проверяйте результат обновления или удаления зависимости | [sca](secure-dependencies/references/sca.md) |
| `sca-resolution` | Проверяйте фактический состав сборки | [sca](secure-dependencies/references/sca.md) |
| `sbom-generation` | Формируйте ведомость для определённого объекта | [sbom](secure-dependencies/references/sbom.md) |
| `sbom-graph` | Проверяйте идентификаторы и связи CycloneDX | [sbom](secure-dependencies/references/sbom.md) |
| `sbom-limits` | Различайте состав, уязвимость и риск | [sbom](secure-dependencies/references/sbom.md) |

## Контейнерная поставка · secure-containers

| ID | Правило | Карточки |
|---|---|---|
| `image-base` | Выбирайте поддерживаемую основу по потребностям выполнения | [image](secure-containers/references/image.md) |
| `image-identity` | Идентифицируйте образ по неизменяемому значению | [image](secure-containers/references/image.md) |
| `image-multistage` | Отделите инструменты сборки от рабочей поставки | [image](secure-containers/references/image.md) |
| `image-rebuild` | Обновляйте свидетельства после пересборки | [image](secure-containers/references/image.md) |
| `image-scan` | Сканируйте конкретный финальный образ в CI | [image](secure-containers/references/image.md) |
| `image-update` | Управляйте обновлением базового образа | [image](secure-containers/references/image.md) |
| `image-user` | Запускайте приложение с ограниченными правами | [image](secure-containers/references/image.md) |

## Покрытие динамических проверок · dast-evidence

| ID | Правило | Карточки |
|---|---|---|
| `dast-authorization` | Согласуйте границы динамической проверки | [dast](dast-evidence/references/dast.md) |
| `dast-confirmation` | Подтверждайте предупреждения по наблюдаемому поведению | [dast](dast-evidence/references/dast.md) |
| `dast-coverage` | Измеряйте фактическое покрытие интерфейсов | [dast](dast-evidence/references/dast.md) |
| `dast-isolation` | Изолируйте данные и внешние эффекты проверок | [dast](dast-evidence/references/dast.md) |
| `dast-retest` | Повторите динамический сценарий на исправленной поставке | [dast](dast-evidence/references/dast.md) |
| `dast-roles` | Проверяйте доступ с разными личностями и ролями | [dast](dast-evidence/references/dast.md) |
| `dast-session` | Доказывайте действительность сессии в ходе проверки | [dast](dast-evidence/references/dast.md) |
| `dast-technique` | Выбирайте технику динамической проверки по угрозе | [dast](dast-evidence/references/dast.md) |

## Разбор результатов анализа · security-triage

| ID | Правило | Карточки |
|---|---|---|
| `sast-flow` | Проследите данные от источника до чувствительной операции | [sast](security-triage/references/sast.md) |
| `sast-rerun` | Повторяйте анализ после исправления в сопоставимых условиях | [sast](security-triage/references/sast.md) |
| `sast-scope` | Фиксируйте правила и область статического анализа | [sast](security-triage/references/sast.md) |
| `findings-classification` | Различайте подтверждение, ошибочный сигнал и неприменимость | [findings](security-triage/references/findings.md) |
| `findings-combination` | Оценивайте общий риск взаимосвязанных недостатков | [findings](security-triage/references/findings.md) |
| `findings-conflict` | Разбирайте противоречия между проверками | [findings](security-triage/references/findings.md) |
| `findings-duplicates` | Объединяйте сигналы по общей причине | [findings](security-triage/references/findings.md) |
| `findings-exception` | Ограничивайте область и срок исключения из анализа | [findings](security-triage/references/findings.md) |
| `findings-register` | Ведите общий реестр наблюдений и решений | [findings](security-triage/references/findings.md) |

## Индекс свидетельств · security-evidence

| ID | Правило | Карточки |
|---|---|---|
| `evidence-ai` | Проверяйте и раскрывайте существенное использование ИИ | [evidence](security-evidence/references/evidence.md) |
| `evidence-claim` | Ограничивайте утверждение наблюдаемыми фактами | [evidence](security-evidence/references/evidence.md) |
| `evidence-contribution` | Фиксируйте личный вклад в подтверждение безопасности | [evidence](security-evidence/references/evidence.md) |
| `evidence-coverage` | Проверяйте полноту по угрозам и достаточность по свойствам | [evidence](security-evidence/references/evidence.md) |
| `evidence-index` | Обеспечьте воспроизводимость ключевых выводов | [evidence](security-evidence/references/evidence.md) |
| `evidence-provenance` | Отделяйте реальные проверки от учебных и чужих результатов | [evidence](security-evidence/references/evidence.md) |
| `evidence-version` | Обосновывайте перенос результатов между версиями | [evidence](security-evidence/references/evidence.md) |

## Решение о выпуске · release-gate

| ID | Правило | Карточки |
|---|---|---|
| `release-alternatives` | Сравнивайте способы обработки существенного риска | [release](release-gate/references/release.md) |
| `release-blockers` | Обоснуйте блокирующие и неблокирующие условия | [release](release-gate/references/release.md) |
| `release-candidate` | Зафиксируйте однозначного кандидата на выпуск | [release](release-gate/references/release.md) |
| `release-closure` | Закрывайте обязательство только после проверки результата | [release](release-gate/references/release.md) |
| `release-compensation` | Докажите действие компенсирующей меры | [release](release-gate/references/release.md) |
| `release-conditional` | Разрешайте условный выпуск только с обоснованной отсрочкой | [release](release-gate/references/release.md) |
| `release-decision` | Выводите решение о выпуске из заранее заданных условий | [release](release-gate/references/release.md) |
| `release-denial` | Откажите в выпуске при неподтверждённой обязательной защите | [release](release-gate/references/release.md) |
| `release-freeze` | Ограничивайте изменения после фиксации объёма выпуска | [release](release-gate/references/release.md) |
| `release-gate` | Установите критерий допуска до выбора итога | [release](release-gate/references/release.md) |
| `release-residual` | Опишите остаточный риск и основание допустимости | [release](release-gate/references/release.md) |
| `release-unknown` | Различайте отсутствие доказательств и доказанное нарушение | [release](release-gate/references/release.md) |
