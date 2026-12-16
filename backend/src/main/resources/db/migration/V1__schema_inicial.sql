CREATE TABLE users (
    id                    uuid PRIMARY KEY,
    version               bigint       NOT NULL,
    created_at            timestamptz  NOT NULL,
    updated_at            timestamptz  NOT NULL,
    name                  varchar(100) NOT NULL,
    email                 varchar(254) NOT NULL,
    password_hash         varchar(255) NOT NULL,
    phone                 text,
    active                boolean      NOT NULL DEFAULT true,
    email_verified_at     timestamptz,
    token_version         integer      NOT NULL DEFAULT 0,
    failed_login_attempts integer      NOT NULL DEFAULT 0,
    locked_until          timestamptz,
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT ck_users_email_lowercase CHECK (email = lower(email))
);

CREATE TABLE refresh_tokens (
    id         uuid PRIMARY KEY,
    version    bigint      NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    session_id uuid        NOT NULL,
    token_hash char(64)    NOT NULL,
    expires_at timestamptz NOT NULL,
    used_at    timestamptz,
    revoked_at timestamptz,
    CONSTRAINT uk_refresh_tokens_hash UNIQUE (token_hash)
);
CREATE INDEX ix_refresh_tokens_session ON refresh_tokens (session_id);
CREATE INDEX ix_refresh_tokens_user ON refresh_tokens (user_id);
CREATE INDEX ix_refresh_tokens_expires ON refresh_tokens (expires_at);

CREATE TABLE one_time_tokens (
    id         uuid PRIMARY KEY,
    version    bigint      NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    purpose    varchar(30) NOT NULL CHECK (purpose IN ('EMAIL_VERIFICATION', 'PASSWORD_RESET')),
    token_hash char(64)    NOT NULL,
    expires_at timestamptz NOT NULL,
    CONSTRAINT uk_one_time_tokens_hash UNIQUE (token_hash)
);
CREATE INDEX ix_one_time_tokens_user ON one_time_tokens (user_id, purpose);

CREATE TABLE weddings (
    id            uuid PRIMARY KEY,
    version       bigint       NOT NULL,
    created_at    timestamptz  NOT NULL,
    updated_at    timestamptz  NOT NULL,
    title         varchar(120) NOT NULL,
    event_date    date         NOT NULL,
    event_time    time         NOT NULL,
    venue         varchar(150) NOT NULL,
    address       varchar(250),
    welcome_text  varchar(1000),
    rsvp_deadline date         NOT NULL,
    CONSTRAINT ck_weddings_deadline CHECK (rsvp_deadline <= event_date)
);

CREATE TABLE wedding_participations (
    id         uuid PRIMARY KEY,
    version    bigint      NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    wedding_id uuid        NOT NULL REFERENCES weddings (id) ON DELETE CASCADE,
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role       varchar(20) NOT NULL CHECK (role IN ('GROOM', 'BRIDE', 'ORGANIZER')),
    owner      boolean     NOT NULL,
    CONSTRAINT uk_participation UNIQUE (wedding_id, user_id)
);
CREATE INDEX ix_participations_user ON wedding_participations (user_id);
-- Cada casamento tem no máximo um dono.
CREATE UNIQUE INDEX uk_participation_owner ON wedding_participations (wedding_id) WHERE owner;

CREATE TABLE team_invitations (
    id         uuid PRIMARY KEY,
    version    bigint       NOT NULL,
    created_at timestamptz  NOT NULL,
    updated_at timestamptz  NOT NULL,
    wedding_id uuid         NOT NULL REFERENCES weddings (id) ON DELETE CASCADE,
    email      varchar(254) NOT NULL,
    role       varchar(20)  NOT NULL CHECK (role IN ('GROOM', 'BRIDE', 'ORGANIZER')),
    token_hash char(64)     NOT NULL,
    expires_at timestamptz  NOT NULL,
    CONSTRAINT uk_team_invitations_hash UNIQUE (token_hash),
    CONSTRAINT uk_team_invitations_email UNIQUE (wedding_id, email)
);

CREATE TABLE families (
    id            uuid PRIMARY KEY,
    version       bigint       NOT NULL,
    created_at    timestamptz  NOT NULL,
    updated_at    timestamptz  NOT NULL,
    wedding_id    uuid         NOT NULL REFERENCES weddings (id) ON DELETE CASCADE,
    name          varchar(100) NOT NULL,
    contact_email text,
    contact_phone text
);
CREATE INDEX ix_families_wedding ON families (wedding_id, name);

CREATE TABLE guests (
    id                uuid PRIMARY KEY,
    version           bigint       NOT NULL,
    created_at        timestamptz  NOT NULL,
    updated_at        timestamptz  NOT NULL,
    family_id         uuid         NOT NULL REFERENCES families (id) ON DELETE CASCADE,
    position          integer      NOT NULL,
    name              varchar(100) NOT NULL,
    age_group         varchar(10)  NOT NULL CHECK (age_group IN ('ADULT', 'CHILD', 'BABY')),
    rsvp_status       varchar(10)  NOT NULL CHECK (rsvp_status IN ('PENDING', 'CONFIRMED', 'REJECTED')),
    dietary_notes     text,
    rsvp_answered_at  timestamptz
);
CREATE INDEX ix_guests_family ON guests (family_id);

CREATE TABLE invites (
    id            uuid PRIMARY KEY,
    version       bigint      NOT NULL,
    created_at    timestamptz NOT NULL,
    updated_at    timestamptz NOT NULL,
    family_id     uuid        NOT NULL REFERENCES families (id) ON DELETE CASCADE,
    link_version  integer     NOT NULL,
    token_hash    char(64)    NOT NULL,
    status        varchar(10) NOT NULL CHECK (status IN ('PENDING', 'SENT', 'ANSWERED', 'CANCELLED')),
    sent_at       timestamptz,
    answered_at   timestamptz,
    guest_message varchar(500),
    CONSTRAINT uk_invites_family UNIQUE (family_id),
    CONSTRAINT uk_invites_hash UNIQUE (token_hash)
);

CREATE TABLE schedule_items (
    id          uuid PRIMARY KEY,
    version     bigint       NOT NULL,
    created_at  timestamptz  NOT NULL,
    updated_at  timestamptz  NOT NULL,
    wedding_id  uuid         NOT NULL REFERENCES weddings (id) ON DELETE CASCADE,
    starts_at   time         NOT NULL,
    title       varchar(100) NOT NULL,
    description varchar(300)
);
CREATE INDEX ix_schedule_wedding ON schedule_items (wedding_id, starts_at);

CREATE TABLE notifications (
    id         uuid PRIMARY KEY,
    version    bigint       NOT NULL,
    created_at timestamptz  NOT NULL,
    updated_at timestamptz  NOT NULL,
    user_id    uuid         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    wedding_id uuid         REFERENCES weddings (id) ON DELETE CASCADE,
    type       varchar(20)  NOT NULL CHECK (type IN ('RSVP', 'TEAM', 'WEDDING')),
    title      varchar(120) NOT NULL,
    message    varchar(500) NOT NULL,
    read_at    timestamptz
);
CREATE INDEX ix_notifications_user ON notifications (user_id, created_at DESC);

-- Trilha de auditoria: sem FK de propósito, para sobreviver à exclusão da conta.
CREATE TABLE audit_events (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    occurred_at timestamptz  NOT NULL DEFAULT now(),
    user_id     uuid,
    wedding_id  uuid,
    type        varchar(40)  NOT NULL,
    ip_address  varchar(45)
);
CREATE INDEX ix_audit_user ON audit_events (user_id, occurred_at);

-- Privilégio mínimo: a aplicação lê e escreve dados, mas não altera o schema
-- e não consegue editar nem apagar a auditoria.
GRANT USAGE ON SCHEMA public TO "${appUser}";
GRANT SELECT, INSERT, UPDATE, DELETE ON
    users, refresh_tokens, one_time_tokens, weddings, wedding_participations, team_invitations,
    families, guests, invites, schedule_items, notifications
    TO "${appUser}";
GRANT SELECT, INSERT ON audit_events TO "${appUser}";
