-- ============================================================================
-- V4_insert_test_data.sql
-- Insere dados de teste para professores, disciplinas e relacionamentos
-- ============================================================================

-- 1. Inserir Professores
INSERT INTO professor (code, name, created_at, updated_at) VALUES
(1001, 'Dr. Roberto Cavalcante', CURRENT_DATE, CURRENT_TIMESTAMP),
(1002, 'Dra. Maria Julia Silva', CURRENT_DATE, CURRENT_TIMESTAMP),
(1003, 'Dr. Carlos Eduardo Lima', CURRENT_DATE, CURRENT_TIMESTAMP)
ON CONFLICT (code) DO NOTHING;

-- 2. Inserir Disciplinas
INSERT INTO subject (code, name, workload, description, semester, optative, credits, created_at, updated_at) VALUES
-- 1º Semestre
(101, 'Anatomia dos Animais Domésticos I', 90, 'Estudo sistemático e topográfico do aparelho locomotor e tegumento de mamíferos domésticos.', 1, FALSE, 6, CURRENT_DATE, CURRENT_TIMESTAMP),
(102, 'Histologia e Embriologia Veterinária', 60, 'Estudo comparado dos tecidos e do desenvolvimento embrionário inicial dos animais domésticos.', 1, FALSE, 4, CURRENT_DATE, CURRENT_TIMESTAMP),
(103, 'Introdução à Medicina Veterinária', 30, 'Histórico, áreas de atuação do médico veterinário, deontologia e ética profissional.', 1, FALSE, 2, CURRENT_DATE, CURRENT_TIMESTAMP),

-- 2º Semestre
(201, 'Anatomia dos Animais Domésticos II', 90, 'Estudo sistemático e topográfico do sistema esplâncnico, circulatório e nervoso dos animais domésticos.', 2, FALSE, 6, CURRENT_DATE, CURRENT_TIMESTAMP),
(202, 'Fisiologia Veterinária I', 75, 'Estudo do funcionamento celular, biofísica e dos sistemas nervoso, muscular e endócrino.', 2, FALSE, 5, CURRENT_DATE, CURRENT_TIMESTAMP),
(203, 'Bioquímica Veterinária', 60, 'Fundamentos bioquímicos, metabolismo de carboidratos, lipídeos e proteínas nos animais.', 2, FALSE, 4, CURRENT_DATE, CURRENT_TIMESTAMP),

-- 3º Semestre
(301, 'Fisiologia Veterinária II', 75, 'Estudo da fisiologia renal, respiratória, digestória, cardiovascular e termorregulação animal.', 3, FALSE, 5, CURRENT_DATE, CURRENT_TIMESTAMP),
(302, 'Patologia Geral Veterinária', 60, 'Processos patológicos gerais: distúrbios circulatórios, degenerações, inflamação e neoplasias.', 3, FALSE, 4, CURRENT_DATE, CURRENT_TIMESTAMP),
(303, 'Nutrição de Não-Ruminantes', 45, 'Exigências nutricionais e formulação de rações para suínos, aves e cães/gatos.', 3, TRUE, 3, CURRENT_DATE, CURRENT_TIMESTAMP)
ON CONFLICT (code) DO NOTHING;

-- 3. Inserir Pré-requisitos
-- Anatomia II (201) exige Anatomia I (101)
INSERT INTO subject_prerequisites (subject_id, prerequisite_id)
SELECT s.id, p.id FROM subject s, subject p
WHERE s.code = 201 AND p.code = 101;

-- Fisiologia I (202) exige Histologia (102)
INSERT INTO subject_prerequisites (subject_id, prerequisite_id)
SELECT s.id, p.id FROM subject s, subject p
WHERE s.code = 202 AND p.code = 102;

-- Fisiologia II (301) exige Fisiologia I (202)
INSERT INTO subject_prerequisites (subject_id, prerequisite_id)
SELECT s.id, p.id FROM subject s, subject p
WHERE s.code = 301 AND p.code = 202;

-- Patologia Geral (302) exige Histologia (102) e Anatomia II (201)
INSERT INTO subject_prerequisites (subject_id, prerequisite_id)
SELECT s.id, p.id FROM subject s, subject p
WHERE s.code = 302 AND p.code = 102;

INSERT INTO subject_prerequisites (subject_id, prerequisite_id)
SELECT s.id, p.id FROM subject s, subject p
WHERE s.code = 302 AND p.code = 201;

-- 4. Alocar Professores às Disciplinas
-- Dr. Roberto em Anatomia I e II
INSERT INTO professor_subject (professor_id, subject_id)
SELECT pr.id, s.id FROM professor pr, subject s
WHERE pr.code = 1001 AND s.code IN (101, 201);

-- Dra. Maria Julia em Histologia e Patologia
INSERT INTO professor_subject (professor_id, subject_id)
SELECT pr.id, s.id FROM professor pr, subject s
WHERE pr.code = 1002 AND s.code IN (102, 302);

-- Dr. Carlos Eduardo em Fisiologia I e II
INSERT INTO professor_subject (professor_id, subject_id)
SELECT pr.id, s.id FROM professor pr, subject s
WHERE pr.code = 1003 AND s.code IN (202, 301);
