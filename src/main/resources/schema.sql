-- Схема ДымШер. Выполняется при старте (spring.sql.init.mode=always), поэтому идемпотентна.
-- Ограничения целостности, на которые опираются решения D-02 и D-03, заданы здесь,
-- чтобы они соблюдались независимо от того, какой код меняет данные (API или фоновая задача).
-- Схему создаёт приложение при старте, поэтому его учётной записи нужны права DDL;
-- при переходе на роль с минимальными правами схему будет создавать отдельная учётная запись.

-- Точки выдачи
CREATE TABLE IF NOT EXISTS point (
    id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code    VARCHAR(16)  NOT NULL UNIQUE,          -- публичный идентификатор из QR, например PT-0042
    name    VARCHAR(200) NOT NULL,
    address VARCHAR(300) NOT NULL,
    active  BOOLEAN      NOT NULL DEFAULT TRUE
);

-- Учётные записи всех ролей
CREATE TABLE IF NOT EXISTS app_user (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email            VARCHAR(254) NOT NULL UNIQUE,
    phone            VARCHAR(20)  NOT NULL UNIQUE,
    password_hash    VARCHAR(100) NOT NULL,
    role             VARCHAR(16)  NOT NULL CHECK (role IN ('CLIENT', 'PARTNER', 'ADMIN')),
    status           VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'BLOCKED')),
    adult_confirmed  BOOLEAN      NOT NULL DEFAULT FALSE,
    has_debt         BOOLEAN      NOT NULL DEFAULT FALSE,
    partner_point_id BIGINT       REFERENCES point (id),   -- привязка партнёра к точке (D-01)
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT app_user_point_only_for_partner CHECK (role = 'PARTNER' OR partner_point_id IS NULL)
);

-- Наборы. Новый набор начинает со статуса «требует обработки»: в оборот он попадает только после отметки партнёра.
-- point_id — где набор числится сейчас; у клиента («в аренде») и у утерянного набора точки нет.
CREATE TABLE IF NOT EXISTS kit (
    id       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code     VARCHAR(16) NOT NULL UNIQUE,              -- например KIT-1181; последняя цифра — контрольная (SR-DS-23)
    point_id BIGINT      REFERENCES point (id),
    status   VARCHAR(24) NOT NULL DEFAULT 'NEEDS_SANITATION'
             CHECK (status IN ('READY', 'RESERVED', 'IN_RENT', 'NEEDS_SANITATION', 'REPAIR', 'LOST')),
    CONSTRAINT kit_location_matches_status CHECK ((status IN ('IN_RENT', 'LOST')) = (point_id IS NULL))
);

-- Аренды: от брони до завершения
CREATE TABLE IF NOT EXISTS rental (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    client_id          BIGINT      NOT NULL REFERENCES app_user (id),
    kit_id             BIGINT      NOT NULL REFERENCES kit (id),
    issue_point_id     BIGINT      NOT NULL REFERENCES point (id),
    return_point_id    BIGINT      REFERENCES point (id),
    status             VARCHAR(16) NOT NULL
                       CHECK (status IN ('BOOKED', 'CANCELLED', 'ACTIVE', 'COMPLETED', 'OVERDUE')),
    booking_code       CHAR(6)     NOT NULL,           -- одноразовый код брони (D-03)
    booked_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    booking_expires_at TIMESTAMPTZ NOT NULL,
    started_at         TIMESTAMPTZ,
    ended_at           TIMESTAMPTZ,
    cost               NUMERIC(10, 2),
    penalty            NUMERIC(10, 2)
);

-- D-02: один набор входит не более чем в одну бронь, активную или просроченную аренду
CREATE UNIQUE INDEX IF NOT EXISTS rental_one_open_per_kit
    ON rental (kit_id) WHERE status IN ('BOOKED', 'ACTIVE', 'OVERDUE');

-- D-02: у клиента не более одной брони или активной аренды
CREATE UNIQUE INDEX IF NOT EXISTS rental_one_open_per_client
    ON rental (client_id) WHERE status IN ('BOOKED', 'ACTIVE');

-- D-03: код брони уникален среди действующих броней одной точки
CREATE UNIQUE INDEX IF NOT EXISTS rental_booking_code_per_point
    ON rental (issue_point_id, booking_code) WHERE status = 'BOOKED';

-- D-03: счётчик неверных кодов брони по точке. Строка блокируется (SELECT ... FOR UPDATE) на время
-- проверки кода, поэтому параллельные попытки на одной точке проверяются по очереди.
CREATE TABLE IF NOT EXISTS point_code_guard (
    point_id     BIGINT      PRIMARY KEY REFERENCES point (id),
    failures     INT         NOT NULL DEFAULT 0,
    window_start TIMESTAMPTZ,                         -- начало 10-минутного окна подсчёта ошибок
    locked_until TIMESTAMPTZ                          -- до этого момента ввод кодов на точке отклоняется
);

-- Журнал аудита (SR-DS-18): только дополняется
CREATE TABLE IF NOT EXISTS audit_event (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    occurred_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    actor_id    BIGINT       REFERENCES app_user (id),   -- NULL — фоновая задача
    action      VARCHAR(40)  NOT NULL,
    object_type VARCHAR(20)  NOT NULL,
    object_id   BIGINT       NOT NULL,
    reason      VARCHAR(500),
    details     JSONB        NOT NULL DEFAULT '{}'::jsonb   -- значения до и после
);
