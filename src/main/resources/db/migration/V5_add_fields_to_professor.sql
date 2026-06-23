-- ============================================================================
-- V5_add_fields_to_professor.sql
-- Adiciona campos status, position e email à tabela professor
-- ============================================================================

-- 1. Criar colunas como anuláveis temporariamente para poder atualizar os dados existentes
ALTER TABLE professor ADD COLUMN status VARCHAR(50);
ALTER TABLE professor ADD COLUMN position VARCHAR(100);
ALTER TABLE professor ADD COLUMN email VARCHAR(255);

-- 2. Atualizar dados existentes do V4
UPDATE professor SET status = 'ACTIVE', position = 'Adjunto', email = 'roberto.cavalcante@medvet.edu' WHERE code = 1001;
UPDATE professor SET status = 'ACTIVE', position = 'Associado', email = 'maria.julia@medvet.edu' WHERE code = 1002;
UPDATE professor SET status = 'ACTIVE', position = 'Titular', email = 'carlos.eduardo@medvet.edu' WHERE code = 1003;

-- 3. Garantir fallback para qualquer outro registro órfão
UPDATE professor SET status = 'ACTIVE' WHERE status IS NULL;
UPDATE professor SET position = 'Professor' WHERE position IS NULL;
UPDATE professor SET email = LOWER(REPLACE(name, ' ', '.')) || '@medvet.edu' WHERE email IS NULL;

-- 4. Aplicar restrição NOT NULL agora que todos os dados estão preenchidos
ALTER TABLE professor ALTER COLUMN status SET NOT NULL;
ALTER TABLE professor ALTER COLUMN position SET NOT NULL;
ALTER TABLE professor ALTER COLUMN email SET NOT NULL;

-- 5. Adicionar comentários para documentação do esquema
COMMENT ON COLUMN professor.status IS 'Status de atividade do professor (ex: ACTIVE, INACTIVE)';
COMMENT ON COLUMN professor.position IS 'Cargo ou titulação do professor';
COMMENT ON COLUMN professor.email IS 'E-mail de contato institucional';
