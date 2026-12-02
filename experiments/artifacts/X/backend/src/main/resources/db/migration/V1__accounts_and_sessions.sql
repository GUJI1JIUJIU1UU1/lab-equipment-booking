CREATE TABLE sys_user (
    user_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_name VARCHAR(64) NOT NULL,
    password VARCHAR(100) NOT NULL,
    nick_name VARCHAR(30) NOT NULL,
    email VARCHAR(50),
    phonenumber VARCHAR(11),
    sex VARCHAR(1) NOT NULL DEFAULT '2',
    role VARCHAR(10) NOT NULL DEFAULT 'user',
    status VARCHAR(1) NOT NULL DEFAULT '0',
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uk_sys_user_username UNIQUE (user_name),
    CONSTRAINT ck_sys_user_role CHECK (role IN ('admin', 'user')),
    CONSTRAINT ck_sys_user_status CHECK (status IN ('0', '1')),
    CONSTRAINT ck_sys_user_sex CHECK (sex IN ('0', '1', '2'))
);

-- Only SHA-256 token digests are stored, never raw bearer tokens.
CREATE TABLE auth_session (
    token_hash VARCHAR(64) NOT NULL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_session_user FOREIGN KEY (user_id) REFERENCES sys_user(user_id)
);
CREATE INDEX ix_session_user ON auth_session(user_id);
CREATE INDEX ix_session_expires ON auth_session(expires_at);
