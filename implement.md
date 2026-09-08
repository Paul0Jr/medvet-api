**Plano De Execução**
Objetivo: estabilizar segurança, banco, simulador e processo de entrega antes de evoluir funcionalidades.

### Fase 0: Contenção Imediata
Prazo: 1 dia  
Prioridade: P0

| Ação | Resultado esperado |
|---|---|
| Remover `DbMigrationHelper` da suíte | `mvn test` não acessa bancos externos | 
| Rotacionar banco, administrador e Resend | Credenciais expostas deixam de funcionar |
| Criar `.env.example` sem valores reais | Contrato local documentado |
| Criar `.dockerignore` | `.env`, `.git` e `target` fora do build |
| Remover tokens e links dos logs | Logs não concedem acesso a contas |
| Tornar `JWT_SECRET` obrigatório | Aplicação falha ao iniciar sem segredo seguro |

Critérios de aceite:

- Nenhum teste abre conexão usando `DATABASE_URL` externo.
- Nenhum segredo aparece no Git, imagem ou logs.
- Inicialização sem segredo obrigatório falha com mensagem clara.

### Fase 1: Segurança Dos Tokens
Prazo: 2 a 3 dias  
Prioridade: P0

1. Substituir AES/ECB por tokens criptograficamente autenticados.
2. Separar tokens de `ACCOUNT_ACTIVATION` e `PASSWORD_RESET`.
3. Adicionar `jti`, finalidade, emissão e expiração.
4. Persistir somente o hash do token.
5. Consumir tokens atomicamente e uma única vez.
6. Invalidar tokens após ativação ou troca de senha.
7. Retornar resposta uniforme na recuperação para evitar enumeração.
8. Normalizar e-mails com `trim().toLowerCase()`.

Testes obrigatórios:

- Token adulterado.
- Token expirado.
- Token reutilizado.
- Token de ativação usado para recuperação.
- Token de recuperação usado para ativação.
- Token invalidado após troca de senha.
- E-mail com diferenças de caixa.
- Requisições concorrentes consumindo o mesmo token.

Critério de aceite: nenhum token pode ser forjado, reutilizado ou empregado fora de sua finalidade.

### Fase 2: Flyway E Banco
Prazo: 2 a 4 dias  
Prioridade: P0

1. Inventariar `flyway_schema_history` de todos os bancos existentes.
2. Não renomear migrations aplicadas antes desse inventário.
3. Definir estratégia de compatibilidade para V1-V6.
4. Integrar Flyway corretamente ao Spring Boot 4.
5. Remover versão manual e usar a versão gerenciada pelo Boot.
6. Usar `ddl-auto=validate` em desenvolvimento e testes de integração.
7. Criar testes com PostgreSQL 16 via Testcontainers.
8. Separar fixtures de `V4_insert_test_data.sql` das migrations produtivas.
9. Adicionar `NOT NULL` e `CHECK` para regras essenciais.
10. Preparar procedimento de backup e rollback.

Cenários obrigatórios:

- Banco vazio até V11.
- Banco existente com V1-V6 já registradas.
- Atualização de versão intermediária.
- Schema incompatível detectado pelo Hibernate.
- Execução idempotente do processo de deploy.

Critério de aceite: uma instância nova cria o banco corretamente e uma existente é atualizada sem perda de dados.

### Fase 3: Simulador E Matrícula
Prazo: 3 a 4 dias  
Prioridade: P0/P1

1. Corrigir a posição/inicialização do modal.
2. Eliminar `innerHTML` com dados externos.
3. Criar um método de aplicação único para efetivar matrícula.
4. Validar IDs inexistentes, duplicados e já concluídos.
5. Aplicar limites de 12 a 36 créditos também ao salvar.
6. Validar todos os pré-requisitos antes de persistir.
7. Executar o lote em uma única transação.
8. Garantir rollback integral em qualquer falha.
9. Injetar `Clock` no `SimulationService`.
10. Separar semestre atual e próximo semestre.
11. Detectar projeções incompletas ou cadeias impossíveis.
12. Tratar sessão expirada nos `fetch`.

Testes obrigatórios:

- Matrícula válida.
- Menos de 12 e mais de 36 créditos.
- ID inexistente ou repetido.
- Pré-requisito não concluído.
- Falha no meio do lote com rollback completo.
- Sessão expirada.
- Simulação em ambos os semestres do ano.
- Projeção com dependência impossível.
- Nome de disciplina contendo HTML malicioso.

Critério de aceite: matrícula nunca fica parcialmente salva e a previsão não retorna sucesso quando estiver incompleta.

### Fase 4: Integridade Acadêmica
Prazo: 2 a 3 dias  
Prioridade: P1

1. Definir transições permitidas para `EnrollmentStatus`.
2. Bloquear rebaixamento de pré-requisito já utilizado.
3. Bloquear remoção que invalide disciplinas dependentes.
4. Substituir exclusão física de disciplinas por desativação.
5. Remover ou restringir cascatas destrutivas.
6. Adicionar `@Version` às entidades editadas concorrentemente.
7. Traduzir violações de unicidade para HTTP `409`.
8. Adicionar auditoria para mudanças administrativas.

Critério de aceite: nenhuma operação pode deixar o histórico acadêmico logicamente inconsistente ou apagar progresso silenciosamente.

### Fase 5: Testes E CI
Prazo: 3 a 5 dias  
Prioridade: P1

1. Criar workflow para pull requests e pushes.
2. Executar Java 21 com `./mvnw verify`.
3. Rodar PostgreSQL/Testcontainers no CI.
4. Validar migrations antes do empacotamento.
5. Remover `-DskipTests` do fluxo de release.
6. Adicionar JaCoCo com meta inicial realista.
7. Adicionar análise estática e scanner de dependências.
8. Testar `SecurityFilterChain`, CSRF e roles.
9. Renderizar Thymeleaf em testes de integração.
10. Adicionar Playwright para fluxos críticos.
11. Executar axe ou equivalente para acessibilidade.
12. Construir e analisar a imagem Docker.

Gates mínimos:

- Compilação sem erro.
- Todos os testes aprovados.
- Flyway aprovado em PostgreSQL vazio.
- Nenhuma vulnerabilidade crítica conhecida.
- Imagem Docker construída com sucesso.
- Cobertura mínima progressiva, começando em 60% e evoluindo para 80%.

### Fase 6: Infraestrutura E Observabilidade
Prazo: 2 a 3 dias  
Prioridade: P1/P2

1. Unificar nomes de variáveis entre Spring, Compose e deploy.
2. Criar perfil explícito de produção.
3. Tornar `APP_BASE_URL` obrigatória em produção.
4. Executar o container com usuário não privilegiado.
5. Fixar portas locais em `127.0.0.1`.
6. Remover Redis até existir uso real.
7. Adicionar Actuator com health, readiness e liveness.
8. Implementar logs estruturados com ID de correlação.
9. Configurar métricas e alertas.
10. Definir backup, restauração, RPO e RTO.
11. Documentar rollback de aplicação e migrations.
12. Atualizar a documentação para a arquitetura real.

Critério de aceite: o deploy pode ser reproduzido somente com arquivos versionados e segredos da plataforma.

### Fase 7: Frontend E Acessibilidade
Prazo: 3 a 5 dias  
Prioridade: P2

1. Corrigir labels, controles por teclado e foco dos modais.
2. Aplicar padrões ARIA em tabs, filtros e acordeões.
3. Adicionar estilo global de `:focus-visible`.
4. Implementar `prefers-reduced-motion`.
5. Corrigir overflows em telas de 320 px.
6. Centralizar o JavaScript do menu.
7. Reduzir scripts e handlers inline.
8. Implantar Content Security Policy gradualmente.
9. Hospedar ou fixar dependências externas.
10. Remover templates e assets órfãos.

Critério de aceite: fluxos essenciais funcionam com teclado, leitor de tela e viewports de 320 a 1440 px.

**Sequência De PRs**
| PR | Escopo |
|---|---|
| PR 1 | Remoção do teste destrutivo, `.dockerignore`, `.env.example` e logs seguros |
| PR 2 | Redesenho completo dos tokens |
| PR 3 | Flyway, PostgreSQL/Testcontainers e estratégia de migrations |
| PR 4 | Correções funcionais e XSS do simulador |
| PR 5 | Matrícula transacional e integridade acadêmica |
| PR 6 | Security tests, CI, JaCoCo e build Docker |
| PR 7 | Configuração de produção, health checks e observabilidade |
| PR 8 | Acessibilidade, CSP e manutenção do frontend |
| PR 9 | Atualização integral da documentação |

**Estimativa**
- Estabilização mínima para produção: 8 a 12 dias úteis.
- Plano completo: 18 a 25 dias úteis.
- Primeiro marco seguro: conclusão das fases 0 a 3.
- Primeiro marco operacional confiável: conclusão das fases 0 a 6.