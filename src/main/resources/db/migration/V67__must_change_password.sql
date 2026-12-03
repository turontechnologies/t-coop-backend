-- On while someone still uses a password they were given (a co-op's starting password, or one an
-- admin set). They must choose their own before they can do anything else.
ALTER TABLE members ADD must_change_password BIT NOT NULL CONSTRAINT DF_members_must_change_password DEFAULT 0;