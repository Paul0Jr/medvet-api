-- ============================================================================
-- V7__create_student_subject.sql
-- Cria a tabela de progresso do estudante (StudentSubject)
-- ============================================================================

CREATE TABLE IF NOT EXISTS student_subject (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES student(id) ON DELETE CASCADE,
    subject_id BIGINT NOT NULL REFERENCES subject(id) ON DELETE CASCADE,
    status VARCHAR(50) NOT NULL,
    CONSTRAINT uk_student_subject UNIQUE (student_id, subject_id)
);

-- Índices para buscas rápidas
CREATE INDEX idx_student_subject_student ON student_subject(student_id);
CREATE INDEX idx_student_subject_subject ON student_subject(subject_id);

-- Comentários
COMMENT ON TABLE student_subject IS 'Tabela que armazena a relação de progresso do estudante nas disciplinas';
COMMENT ON COLUMN student_subject.id IS 'ID único do progresso';
COMMENT ON COLUMN student_subject.student_id IS 'ID do aluno (chave estrangeira)';
COMMENT ON COLUMN student_subject.subject_id IS 'ID da disciplina (chave estrangeira)';
COMMENT ON COLUMN student_subject.status IS 'Status da matrícula/progresso (CURSANDO ou CONCLUIDA)';
