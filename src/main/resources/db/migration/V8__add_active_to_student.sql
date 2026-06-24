ALTER TABLE student ADD COLUMN active BOOLEAN DEFAULT TRUE;
COMMENT ON COLUMN student.active IS 'Indica se a conta do aluno foi ativada via código de verificação';
