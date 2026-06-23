-- ============================================================================
-- V002__Create_professor_table.sql
-- Cria a tabela de professores (Professors)
-- ============================================================================

CREATE TABLE IF NOT EXISTS professor (
    id BIGSERIAL PRIMARY KEY,
    code INTEGER NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    created_at DATE NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

-- Índices para buscas por nome e código
CREATE INDEX idx_professor_name ON professor(name);
CREATE INDEX idx_professor_code ON professor(code);

-- Comentários
COMMENT ON TABLE professor IS 'Tabela de professores do sistema';
COMMENT ON COLUMN professor.id IS 'ID único do professor';
COMMENT ON COLUMN professor.code IS 'Código único do professor';
COMMENT ON COLUMN professor.name IS 'Nome completo do professor';
COMMENT ON COLUMN professor.created_at IS 'Data de criação';
COMMENT ON COLUMN professor.updated_at IS 'Data da última atualização';