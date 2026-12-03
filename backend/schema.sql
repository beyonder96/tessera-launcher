-- Schema do banco D1 (SQLite) para licenças e restauração OTP do Tessera Launcher
CREATE TABLE IF NOT EXISTS licenses (
    payment_id TEXT PRIMARY KEY,
    external_reference TEXT UNIQUE,
    email TEXT NOT NULL,
    plan_id TEXT NOT NULL,
    method TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'pending',
    license_token TEXT,
    activated_at INTEGER NOT NULL DEFAULT 0,
    expires_at INTEGER,
    updated_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_licenses_email_status
    ON licenses (email, status);

CREATE INDEX IF NOT EXISTS idx_licenses_external_ref
    ON licenses (external_reference);

-- Códigos OTP temporários (10 min) e rate-limiting para restauração segura por e-mail
CREATE TABLE IF NOT EXISTS restore_otp_codes (
    email TEXT PRIMARY KEY,
    code_hash TEXT NOT NULL,
    expires_at INTEGER NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    requested_at INTEGER NOT NULL
);

-- Usuários autenticados via Entrar com o Google (Credential Manager / OIDC RS256)
CREATE TABLE IF NOT EXISTS users (
    google_sub TEXT PRIMARY KEY,
    email TEXT NOT NULL UNIQUE,
    display_name TEXT,
    avatar_url TEXT,
    created_at INTEGER NOT NULL,
    last_login_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_users_email
    ON users (email);
