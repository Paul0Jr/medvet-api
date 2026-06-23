-- ============================================================================
-- V3_create_subject.sql
-- Cria a tabela de disciplinas (Subject) e tabelas de associação
-- ============================================================================

CREATE TABLE IF NOT EXISTS subject (
    id BIGSERIAL PRIMARY KEY,
    code INTEGER NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    workload INTEGER NOT NULL,
    description TEXT NOT NULL,
    semester INTEGER NOT NULL,
    optative BOOLEAN NOT NULL,
    credits INTEGER NOT NULL,
    created_at DATE NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

-- Tabela de relacionamento de pré-requisitos
CREATE TABLE IF NOT EXISTS subject_prerequisites (
    subject_id BIGINT NOT NULL REFERENCES subject(id) ON DELETE CASCADE,
    prerequisite_id BIGINT NOT NULL REFERENCES subject(id) ON DELETE CASCADE,
    PRIMARY KEY (subject_id, prerequisite_id)
);

-- Tabela de relacionamento de professores e disciplinas
CREATE TABLE IF NOT EXISTS professor_subject (
    professor_id BIGINT NOT NULL REFERENCES professor(id) ON DELETE CASCADE,
    subject_id BIGINT NOT NULL REFERENCES subject(id) ON DELETE CASCADE,
    PRIMARY KEY (professor_id, subject_id)
);

-- Índices para buscas rápidas
CREATE INDEX idx_subject_name ON subject(name);
CREATE INDEX idx_subject_code ON subject(code);
CREATE INDEX idx_subject_semester ON subject(semester);

-- Comentários
COMMENT ON TABLE subject IS 'Tabela de disciplinas do sistema';
COMMENT ON COLUMN subject.id IS 'ID único da disciplina';
COMMENT ON COLUMN subject.code IS 'Código único da disciplina';
COMMENT ON COLUMN subject.name IS 'Nome da disciplina';
COMMENT ON COLUMN subject.workload IS 'Carga horária em horas';
COMMENT ON COLUMN subject.description IS 'Descrição e ementa da disciplina';
COMMENT ON COLUMN subject.semester IS 'Semestre letivo da disciplina';
COMMENT ON COLUMN subject.optative IS 'Indica se a disciplina é optativa';
COMMENT ON COLUMN subject.credits IS 'Créditos da disciplina';
COMMENT ON COLUMN subject.created_at IS 'Data de criação';
COMMENT ON COLUMN subject.updated_at IS 'Data da última atualização';
