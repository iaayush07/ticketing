-- Movie ticket booking platform: initial schema (PostgreSQL 16+)
-- Conventions: money is in paise (BIGINT), all times are TIMESTAMPTZ (stored as UTC).

CREATE EXTENSION IF NOT EXISTS btree_gist;  -- overlap check on shows
CREATE EXTENSION IF NOT EXISTS pg_trgm;     -- partial title search

-- ---------------------------------------------------------------- users
-- Refresh tokens are kept in Redis, so they have no table here.
CREATE TABLE users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         TEXT        NOT NULL,
    password_hash TEXT        NOT NULL,
    full_name     TEXT        NOT NULL,
    phone         TEXT,
    role          TEXT        NOT NULL CHECK (role IN ('CUSTOMER', 'PARTNER', 'ADMIN')),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX uq_users_email ON users (lower(email));

-- ------------------------------------------------------------ catalogue
CREATE TABLE cities (
    id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name  TEXT NOT NULL,
    state TEXT NOT NULL,
    UNIQUE (name, state)
);

CREATE TABLE movies (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title            TEXT        NOT NULL,
    description      TEXT,
    duration_minutes INT         NOT NULL CHECK (duration_minutes > 0),
    certificate      TEXT,
    genres           TEXT[]      NOT NULL DEFAULT '{}',
    languages        TEXT[]      NOT NULL DEFAULT '{}',
    release_date     DATE,
    poster_url       TEXT,
    active           BOOLEAN     NOT NULL DEFAULT TRUE,  -- "delete" sets this to false
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_movies_title  ON movies USING gin (title gin_trgm_ops);
CREATE INDEX ix_movies_genres ON movies USING gin (genres);

CREATE TABLE theatres (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    partner_id BIGINT      NOT NULL REFERENCES users (id),
    city_id    BIGINT      NOT NULL REFERENCES cities (id),
    name       TEXT        NOT NULL,
    address    TEXT        NOT NULL,
    status     TEXT        NOT NULL DEFAULT 'PENDING'
               CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_theatres_city    ON theatres (city_id) WHERE status = 'APPROVED';
CREATE INDEX ix_theatres_partner ON theatres (partner_id);

CREATE TABLE screens (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    theatre_id BIGINT NOT NULL REFERENCES theatres (id),
    name       TEXT   NOT NULL,
    UNIQUE (theatre_id, name)
);

CREATE TABLE seats (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    screen_id   BIGINT NOT NULL REFERENCES screens (id),
    row_label   TEXT   NOT NULL,
    seat_number INT    NOT NULL CHECK (seat_number > 0),
    category    TEXT   NOT NULL CHECK (category IN ('REGULAR', 'PREMIUM', 'RECLINER')),
    UNIQUE (screen_id, row_label, seat_number),
    UNIQUE (id, screen_id)  -- target of the composite key in show_seats
);

CREATE TABLE shows (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    movie_id   BIGINT      NOT NULL REFERENCES movies (id),
    screen_id  BIGINT      NOT NULL REFERENCES screens (id),
    language   TEXT        NOT NULL,
    starts_at  TIMESTAMPTZ NOT NULL,
    ends_at    TIMESTAMPTZ NOT NULL,  -- includes cleaning time
    status     TEXT        NOT NULL DEFAULT 'SCHEDULED'
               CHECK (status IN ('SCHEDULED', 'CANCELLED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (ends_at > starts_at),
    UNIQUE (id, screen_id),
    -- Two live shows can never overlap on one screen.
    CONSTRAINT ex_shows_no_overlap EXCLUDE USING gist (
        screen_id WITH =, tstzrange(starts_at, ends_at) WITH &&
    ) WHERE (status = 'SCHEDULED')
);
CREATE INDEX ix_shows_movie_time ON shows (movie_id, starts_at) WHERE status = 'SCHEDULED';

-- --------------------------------------------------- holds and bookings
CREATE TABLE holds (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id      BIGINT      NOT NULL REFERENCES users (id),
    show_id      BIGINT      NOT NULL REFERENCES shows (id),
    status       TEXT        NOT NULL DEFAULT 'ACTIVE'
                 CHECK (status IN ('ACTIVE', 'CONVERTED', 'RELEASED', 'EXPIRED')),
    seat_count   INT         NOT NULL CHECK (seat_count BETWEEN 1 AND 10),
    amount_paise BIGINT      NOT NULL CHECK (amount_paise >= 0),
    expires_at   TIMESTAMPTZ NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (id, user_id, show_id)
);
-- One active hold per customer per show.
CREATE UNIQUE INDEX uq_holds_one_active ON holds (user_id, show_id) WHERE status = 'ACTIVE';
CREATE INDEX ix_holds_expiry ON holds (expires_at) WHERE status = 'ACTIVE';

CREATE TABLE bookings (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    booking_ref   TEXT        NOT NULL UNIQUE,  -- shown to the customer
    user_id       BIGINT      NOT NULL,
    show_id       BIGINT      NOT NULL,
    hold_id       BIGINT      NOT NULL UNIQUE,  -- one booking per hold
    status        TEXT        NOT NULL DEFAULT 'PENDING_PAYMENT'
                  CHECK (status IN ('PENDING_PAYMENT', 'CONFIRMED', 'EXPIRED', 'CANCELLED')),
    amount_paise  BIGINT      NOT NULL CHECK (amount_paise >= 0),
    confirmed_at  TIMESTAMPTZ,
    cancelled_at  TIMESTAMPTZ,
    checked_in_at TIMESTAMPTZ,                  -- set when the QR code is scanned
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (id, show_id),
    -- The booking must match its hold's customer and show.
    FOREIGN KEY (hold_id, user_id, show_id) REFERENCES holds (id, user_id, show_id),
    CHECK (status <> 'CONFIRMED' OR confirmed_at IS NOT NULL),
    CHECK (status <> 'CANCELLED' OR cancelled_at IS NOT NULL)
);
CREATE INDEX ix_bookings_user ON bookings (user_id, created_at DESC);
CREATE INDEX ix_bookings_show ON bookings (show_id, status);

-- One row per seat per show. This table decides who owns a seat.
CREATE TABLE show_seats (
    show_id     BIGINT NOT NULL,
    seat_id     BIGINT NOT NULL,
    screen_id   BIGINT NOT NULL,
    price_paise BIGINT NOT NULL CHECK (price_paise >= 0),
    status      TEXT   NOT NULL DEFAULT 'AVAILABLE'
                CHECK (status IN ('AVAILABLE', 'HELD', 'BOOKED')),
    hold_id     BIGINT REFERENCES holds (id),
    held_until  TIMESTAMPTZ,
    booking_id  BIGINT,
    PRIMARY KEY (show_id, seat_id),
    -- Together these guarantee the seat belongs to the show's own screen.
    FOREIGN KEY (show_id, screen_id) REFERENCES shows (id, screen_id),
    FOREIGN KEY (seat_id, screen_id) REFERENCES seats (id, screen_id),
    FOREIGN KEY (booking_id, show_id) REFERENCES bookings (id, show_id),
    CONSTRAINT ck_show_seats_state CHECK (
        (status = 'AVAILABLE' AND hold_id IS NULL AND held_until IS NULL AND booking_id IS NULL) OR
        (status = 'HELD' AND hold_id IS NOT NULL AND held_until IS NOT NULL AND booking_id IS NULL) OR
        (status = 'BOOKED' AND hold_id IS NULL AND held_until IS NULL AND booking_id IS NOT NULL)
    )
);
CREATE INDEX ix_show_seats_hold    ON show_seats (hold_id)    WHERE hold_id IS NOT NULL;
CREATE INDEX ix_show_seats_booking ON show_seats (booking_id) WHERE booking_id IS NOT NULL;

-- Seats and prices as they were when the hold was made. Kept after expiry,
-- so a late payment still knows which seats it was for.
CREATE TABLE hold_seats (
    hold_id     BIGINT NOT NULL,
    user_id     BIGINT NOT NULL,
    show_id     BIGINT NOT NULL,
    seat_id     BIGINT NOT NULL,
    price_paise BIGINT NOT NULL CHECK (price_paise >= 0),
    PRIMARY KEY (hold_id, seat_id),
    FOREIGN KEY (hold_id, user_id, show_id) REFERENCES holds (id, user_id, show_id),
    FOREIGN KEY (show_id, seat_id) REFERENCES show_seats (show_id, seat_id)
);

-- ------------------------------------------------------------- payments
-- A booking may have several attempts. Two can both succeed at the gateway,
-- so that is recorded here and the extra one is refunded.
CREATE TABLE payments (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    booking_id         BIGINT      NOT NULL REFERENCES bookings (id),
    gateway            TEXT        NOT NULL,
    gateway_order_id   TEXT        NOT NULL,
    gateway_payment_id TEXT,
    status             TEXT        NOT NULL DEFAULT 'CREATED'
                       CHECK (status IN ('CREATED', 'SUCCEEDED', 'FAILED')),
    amount_paise       BIGINT      NOT NULL CHECK (amount_paise > 0),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (gateway, gateway_order_id),
    UNIQUE (gateway, gateway_payment_id)
);
CREATE INDEX ix_payments_booking ON payments (booking_id);
CREATE INDEX ix_payments_pending ON payments (created_at) WHERE status = 'CREATED';

CREATE TABLE refunds (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    payment_id        BIGINT      NOT NULL UNIQUE REFERENCES payments (id),  -- at most one refund each
    amount_paise      BIGINT      NOT NULL CHECK (amount_paise > 0),
    reason            TEXT        NOT NULL CHECK (reason IN
                      ('CUSTOMER_CANCELLED', 'SHOW_CANCELLED', 'SEATS_UNAVAILABLE', 'DUPLICATE_PAYMENT')),
    status            TEXT        NOT NULL DEFAULT 'PENDING'
                      CHECK (status IN ('PENDING', 'SUCCEEDED', 'FAILED')),
    gateway_refund_id TEXT UNIQUE,
    attempts          INT         NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_refunds_open ON refunds (created_at) WHERE status <> 'SUCCEEDED';

-- ---------------------------------------------------------- reliability
-- Repeated gateway messages hit the primary key and are ignored.
CREATE TABLE webhook_events (
    gateway      TEXT        NOT NULL,
    event_id     TEXT        NOT NULL,
    payload      JSONB       NOT NULL,
    received_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    processed_at TIMESTAMPTZ,
    PRIMARY KEY (gateway, event_id)
);

CREATE TABLE idempotency_keys (
    user_id         BIGINT      NOT NULL REFERENCES users (id),
    endpoint        TEXT        NOT NULL,
    idempotency_key TEXT        NOT NULL,
    request_hash    TEXT        NOT NULL,  -- same key with a different body is rejected
    response_status INT,                   -- NULL while the first request is running
    response_body   JSONB,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, endpoint, idempotency_key)
);
CREATE INDEX ix_idempotency_created ON idempotency_keys (created_at);

-- Written in the same transaction as the business change, then sent to Kafka.
CREATE TABLE outbox_events (
    id             UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    aggregate_type TEXT        NOT NULL,
    aggregate_id   BIGINT      NOT NULL,
    event_type     TEXT        NOT NULL,
    payload        JSONB       NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at   TIMESTAMPTZ
);
CREATE INDEX ix_outbox_unpublished ON outbox_events (created_at) WHERE published_at IS NULL;

-- Kafka can deliver twice; each consumer records what it has handled.
CREATE TABLE processed_events (
    consumer     TEXT        NOT NULL,
    event_id     UUID        NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (consumer, event_id)
);
