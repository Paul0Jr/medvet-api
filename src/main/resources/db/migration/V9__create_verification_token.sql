CREATE TABLE IF NOT EXISTS verification_token (
    id BIGSERIAL PRIMARY KEY,
    token VARCHAR(6) NOT NULL,
    email VARCHAR(255) NOT NULL,
    expiry_date TIMESTAMP NOT NULL
);

CREATE INDEX idx_verification_token_email ON verification_token(email);
COMMENT ON TABLE verification_token IS 'Tabela que armazena códigos temporários de verificação de e-mail';
