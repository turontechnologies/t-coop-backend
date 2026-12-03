-- The code emailed at login, after the password is right. Only its hash is kept.
CREATE TABLE login_challenges (
    id          UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    member_id   NVARCHAR(50)     NOT NULL,
    code_hash   NVARCHAR(200)    NOT NULL,
    attempts    INT              NOT NULL CONSTRAINT DF_login_challenges_attempts DEFAULT 0,
    used        BIT              NOT NULL CONSTRAINT DF_login_challenges_used DEFAULT 0,
    expires_at  DATETIME2        NOT NULL,
    created_at  DATETIME2        NOT NULL
);
GO
CREATE INDEX IX_login_challenges_member ON login_challenges(member_id, created_at);
GO

-- kind 'Web': a computer remembered for 30 days, so it skips the code.
-- kind 'Phone': the one phone set up with a PIN (and fingerprint or face) for daily login.
CREATE TABLE trusted_devices (
    id              UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    member_id       NVARCHAR(50)     NOT NULL,
    kind            NVARCHAR(10)     NOT NULL,
    name            NVARCHAR(100)    NULL,
    secret_hash     NVARCHAR(64)     NOT NULL,
    pin_hash        NVARCHAR(200)    NULL,
    pin_attempts    INT              NOT NULL CONSTRAINT DF_trusted_devices_pin_attempts DEFAULT 0,
    biometric_hash  NVARCHAR(64)     NULL,
    revoked         BIT              NOT NULL CONSTRAINT DF_trusted_devices_revoked DEFAULT 0,
    expires_at      DATETIME2        NULL,
    last_used_at    DATETIME2        NOT NULL,
    created_at      DATETIME2        NOT NULL
);
GO
CREATE INDEX IX_trusted_devices_member ON trusted_devices(member_id, kind, revoked);
