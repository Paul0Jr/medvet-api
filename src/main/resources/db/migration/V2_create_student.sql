CREATE TABLE IF NOT EXISTS student (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    created_at DATE NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

-- Índice para buscas rápidas por email
CREATE INDEX idx_student_email ON student(email);

-- Comentários para documentação
COMMENT ON TABLE student IS 'Tabela de alunos do sistema';
COMMENT ON COLUMN student.id IS 'ID único do aluno';
COMMENT ON COLUMN student.name IS 'Nome completo do aluno';
COMMENT ON COLUMN student.email IS 'Email único do aluno';
COMMENT ON COLUMN student.password IS 'Senha hash do aluno';
COMMENT ON COLUMN student.created_at IS 'Data de criação';
COMMENT ON COLUMN student.updated_at IS 'Data da última atualização';
