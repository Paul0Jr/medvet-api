# MEDVET SYSTEM
## Documentação Técnica de Projeto
**Arquitetura Full Stack**

Sistema acadêmico de gestão curricular e acompanhamento de progresso para o curso de Medicina Veterinária

> **Stack:** React 19 · TypeScript · Spring Boot 3 · Java 21 · PostgreSQL

---

## Sumário

1. [Visão Geral do Projeto](#1-visão-geral-do-projeto)
2. [Arquitetura do Sistema](#2-arquitetura-do-sistema)
3. [Modelagem do Banco de Dados](#3-modelagem-do-banco-de-dados)
4. [Backend — Spring Boot 3 / Java 21](#4-backend--spring-boot-3--java-21)
5. [Frontend — React 19 / TypeScript](#5-frontend--react-19--typescript)
6. [DevOps, Infraestrutura e Deploy](#6-devops-infraestrutura-e-deploy)
7. [Estratégia de Testes](#7-estratégia-de-testes)
8. [Plano de Desenvolvimento](#8-plano-de-desenvolvimento)
9. [Diferenciais Técnicos para o Portfólio](#9-diferenciais-técnicos-para-o-portfólio)
10. [Glossário e Referências](#10-glossário-e-referências)

---

## 1. Visão Geral do Projeto

### 1.1 Contexto e Motivação

O Medvet Project nasceu como uma landing page estática para apoiar alunos de Medicina Veterinária da UECE/FAVET na visualização da matriz curricular por semestre. A versão original, desenvolvida em React com TypeScript e Vite, entrega funcionalidades básicas: exibição de semestres, modal com disciplinas e pré-requisitos, seção de links úteis e contato.

Embora funcional, a arquitetura atual apresenta limitações estruturais importantes para um projeto de portfólio robusto:

- A grade curricular está hardcoded, impossibilitando atualizações sem intervenção no código-fonte;
- Não há autenticação ou perfis de usuário — qualquer visitante vê o mesmo conteúdo estático;
- Não existe persistência de dados: o aluno não pode marcar disciplinas concluídas nem acompanhar seu progresso;
- A validação de pré-requisitos ocorre apenas no front-end, sem nenhuma regra de negócio no servidor;
- A ausência de backend torna impossível implementar funcionalidades como painel administrativo, notificações ou relatórios.

O **Medvet System V2** reescreve o projeto do zero com uma arquitetura full stack completa, transformando a landing page em um sistema web robusto com backend Java/Spring Boot, banco de dados PostgreSQL, autenticação JWT, painel administrativo e CI/CD automatizado.

### 1.2 Objetivos do Projeto

#### 1.2.1 Objetivos técnicos

- Demonstrar domínio de arquitetura full stack com separação clara de responsabilidades;
- Implementar autenticação e autorização robustas com Spring Security e JWT;
- Modelar um banco de dados relacional bem estruturado com PostgreSQL e versionamento via Flyway;
- Construir uma API REST completa, documentada com OpenAPI 3 / Swagger;
- Entregar uma interface React moderna, responsiva e acessível;
- Configurar pipeline de CI/CD com GitHub Actions e deploy automatizado.

#### 1.2.2 Objetivos de produto

- Permitir visualização da grade curricular do curso, onde cada disciplina tem um professor associado e outras informações adicionais;
- Permitir que alunos criem perfis e acompanhem seu progresso na grade curricular;
- Validar pré-requisitos automaticamente no servidor antes de registrar aprovação;
- Disponibilizar painel administrativo para gestão da grade (disciplinas, semestres, pré-requisitos);
- Calcular e exibir métricas de progresso: carga horária cumprida, coeficiente de rendimento estimado, disciplinas pendentes (futura implementação)

### 1.3 Escopo do Sistema

O Medvet System V2 é composto por três grandes módulos funcionais:

| Módulo | Descrição | Usuários |
|---|---|---|
| Grade Curricular | Visualização da matriz por semestre, disciplinas e pré-requisitos (acesso público) | Todos |
| Portal do Aluno | Cadastro, login, marcação de progresso, visualização de métricas personalizadas | Alunos autenticados |
| Painel Admin | CRUD completo de cursos, semestres, disciplinas e usuários | Administradores |

---

## 2. Arquitetura do Sistema

### 2.1 Visão Arquitetural

A arquitetura do Medvet System V2 segue o padrão de aplicação web em três camadas com separação completa entre frontend e backend, comunicação via API REST e banco de dados relacional centralizado.

**Modelo arquitetural adotado:**

```
Frontend (SPA) → API REST com JWT → Backend (Spring Boot) → PostgreSQL
```

- O frontend é uma Single Page Application (SPA) hospedada separadamente no Vercel.
- O backend é um servidor Spring Boot stateless expondo endpoints REST autenticados.
- A comunicação usa JSON sobre HTTPS com autenticação via Bearer Token (JWT).
- O banco de dados PostgreSQL é gerenciado pelo Railway em produção.

### 2.2 Diagrama de Camadas

| Camada | Tecnologia | Responsabilidade |
|---|---|---|
| Apresentação | React 19 + TypeScript + Vite | UI/UX, roteamento, gerenciamento de estado |
| Comunicação | Axios + TanStack Query | Requisições HTTP, cache, tratamento de erros |
| API | Spring Boot 3 + Java 21 | Controllers REST, validação, serialização |
| Negócio | Spring Services + Domínio | Regras de negócio, validações, lógica de pré-requisitos |
| Persistência | Spring Data JPA + Hibernate | Mapeamento ORM, queries, transações |
| Banco | PostgreSQL 16 | Armazenamento relacional, constraints, índices |
| Migrations | Flyway | Versionamento e evolução do schema do banco |
| Segurança | Spring Security + JWT | Autenticação, autorização, CORS |

### 2.3 Decisões Arquiteturais

#### 2.3.1 Por que separar frontend e backend?

A separação total entre SPA e API REST permite que cada camada evolua independentemente, seja testada isoladamente e seja hospedada em infraestruturas otimizadas para seu propósito. O Vercel oferece CDN global e deploy instantâneo para o React. O Railway oferece runtime Java gerenciado com banco incluído para o Spring Boot.

#### 2.3.2 Por que Java 21 com Virtual Threads?

Java 21 é a LTS mais recente e introduz Virtual Threads (Project Loom) como feature estável. Isso elimina a necessidade de programação reativa (WebFlux) para obter alta concorrência, mantendo o modelo de programação imperativo familiar do Spring MVC. É um excelente diferencial técnico para demonstrar em entrevistas.

#### 2.3.3 Por que JWT stateless?

Tokens JWT stateless eliminam a necessidade de armazenar sessões no servidor, facilitando o escalonamento horizontal. O backend valida o token a cada requisição sem consultar banco de dados de sessões, tornando cada instância completamente independente.

#### 2.3.4 Por que Flyway e não execução manual de SQL?

O Flyway garante que todo ambiente (dev, staging, produção) sempre tenha o mesmo schema, com histórico auditável de cada mudança. Qualquer colaborador que clone o projeto e execute a aplicação terá automaticamente o banco na versão correta.

---

## 3. Modelagem do Banco de Dados

### 3.1 Entidades Implementadas Atualmente

O esquema atual do projeto está centrado em três entidades JPA e uma tabela de junção. Ainda não há modelo de cursos, pré-requisitos ou progresso do aluno no backend construído até agora.

#### 3.1.1 `student`

Representa o aluno cadastrado no sistema.

| Coluna | Tipo | Constraints | Descrição |
|---|---|---|---|
| id | BIGINT | PK, auto incremento | Identificador único |
| name | VARCHAR | NOT NULL | Nome do aluno |
| email | VARCHAR | NOT NULL | E-mail do aluno |
| password | VARCHAR | NOT NULL | Senha do aluno |
| created_at | DATE | NOT NULL | Data de criação |
| updated_at | TIMESTAMP | NOT NULL | Data da última atualização |

#### 3.1.2 `professor`

Representa o professor associado às disciplinas.

| Coluna | Tipo | Constraints | Descrição |
|---|---|---|---|
| id | BIGINT | PK, auto incremento | Identificador único |
| name | VARCHAR | NOT NULL | Nome do professor |
| created_at | DATE | NOT NULL | Data de criação |
| updated_at | TIMESTAMP | NOT NULL | Data da última atualização |

#### 3.1.3 `subject`

Representa a disciplina do curso.

| Coluna | Tipo | Constraints | Descrição |
|---|---|---|---|
| id | BIGINT | PK, auto incremento | Identificador único |
| code | INTEGER | NOT NULL | Código da disciplina |
| name | VARCHAR | NOT NULL | Nome da disciplina |
| workload | INTEGER | NOT NULL | Carga horária |
| description | VARCHAR | NOT NULL | Descrição da disciplina |
| semester | INTEGER | NOT NULL | Semestre em que a disciplina aparece |
| optative | BOOLEAN | NOT NULL | Indica se é optativa |
| credits | INTEGER | NOT NULL | Quantidade de créditos |
| created_at | DATE | NOT NULL | Data de criação |
| updated_at | DATE | NOT NULL | Data da última atualização |

#### 3.1.4 `professor_subject`

Tabela de junção que relaciona professores e disciplinas.

| Coluna | Tipo | Constraints | Descrição |
|---|---|---|---|
| professor_id | BIGINT | FK → tbl_professor.id | Professor vinculado |
| subject_id | BIGINT | FK → tbl_subject.id | Disciplina vinculada |
| PK composta | — | (professor_id, subject_id) | Evita registros duplicados |

### 3.2 Relacionamentos

| Entidade A | Cardinalidade | Entidade B | Descrição |
|---|---|---|---|
| professor | N → N | tbl_subject | Um professor pode lecionar várias disciplinas e uma disciplina pode ter mais de um professor |
| student | 1 → 0..N | — | O aluno ainda não possui relação persistida com outras entidades no modelo atual |

### 3.3 Estado do Schema

O schema ainda está sendo definido diretamente pelas entidades JPA. Nesta fase do projeto, não há migrations Flyway versionadas nem tabelas adicionais para curso, pré-requisitos ou progresso acadêmico.

> Quando essa camada evoluir, a próxima etapa natural é adicionar migrations para garantir que o banco acompanhe o modelo com rastreabilidade.

---

## 4. Backend — Spring Boot 3 / Java 21

### 4.1 Estrutura de Pacotes

O projeto backend segue arquitetura em camadas com separação por responsabilidade:

```
medvet-api/
  src/main/java/com/medvet/
    config/       → Spring Security, CORS, OpenAPI, JWT
    controller/   → REST Controllers (camada de entrada)
    dto/          → Data Transfer Objects (request e response)
    entity/       → Entidades JPA
    exception/    → Exceções customizadas e handler global
    repository/   → Interfaces Spring Data JPA
    service/      → Lógica de negócio
    util/         → Utilitários (JWT, validações)
  src/main/resources/
    application.yml       → Configuração principal
    application-dev.yml
    application-prod.yml
    db/migration/         → Scripts Flyway
```

### 4.2 API REST — Endpoints

#### 4.2.1 Autenticação (`/api/auth`)

| Método | Endpoint | Auth | Descrição |
|---|---|---|---|
| POST | /api/auth/register | Público | Cria novo aluno. Valida e-mail único, hashe a senha |
| POST | /api/auth/login | Público | Autentica credenciais e retorna access token + refresh token |
| POST | /api/auth/refresh | Refresh Token | Emite novo access token a partir do refresh token |
| POST | /api/auth/logout | Bearer | Invalida o refresh token do usuário |

#### 4.2.2 Cursos (`/api/courses`)

| Método | Endpoint | Auth | Descrição |
|---|---|---|---|
| GET | /api/courses | Público | Lista todos os cursos disponíveis |
| GET | /api/courses/{id} | Público | Detalhes de um curso específico |
| POST | /api/courses | ADMIN | Cria novo curso |
| PUT | /api/courses/{id} | ADMIN | Atualiza dados do curso |
| DELETE | /api/courses/{id} | ADMIN | Remove curso (soft delete) |

#### 4.2.3 Disciplinas (`/api/subjects`)

| Método | Endpoint | Auth | Descrição |
|---|---|---|---|
| GET | /api/subjects?courseId=&semester= | Público | Lista disciplinas com filtros opcionais |
| GET | /api/subjects/{id} | Público | Detalhes da disciplina + seus pré-requisitos |
| GET | /api/subjects/{id}/prerequisites | Público | Lista os pré-requisitos de uma disciplina |
| POST | /api/subjects | ADMIN | Cria nova disciplina |
| PUT | /api/subjects/{id} | ADMIN | Atualiza disciplina |
| POST | /api/subjects/{id}/prerequisites | ADMIN | Adiciona pré-requisito |
| DELETE | /api/subjects/{id}/prerequisites/{prereqId} | ADMIN | Remove pré-requisito |
| DELETE | /api/subjects/{id} | ADMIN | Remove disciplina |

#### 4.2.4 Progresso do Aluno (`/api/progress`)

| Método | Endpoint | Auth | Descrição |
|---|---|---|---|
| GET | /api/progress/me | STUDENT | Retorna todo o progresso do aluno autenticado |
| GET | /api/progress/me/summary | STUDENT | Resumo: % concluído, créditos, CH total |
| POST | /api/progress | STUDENT | Registra progresso em uma disciplina |
| PUT | /api/progress/{id} | STUDENT | Atualiza status/nota de um registro |
| DELETE | /api/progress/{id} | STUDENT | Remove um registro de progresso |
| GET | /api/progress/students/{userId} | ADMIN | Visualiza progresso de qualquer aluno |

#### 4.2.5 Usuários (`/api/users` — ADMIN)

| Método | Endpoint | Auth | Descrição |
|---|---|---|---|
| GET | /api/users | ADMIN | Lista todos os usuários com paginação |
| GET | /api/users/{id} | ADMIN | Detalhes de um usuário |
| PUT | /api/users/{id}/role | ADMIN | Altera role do usuário |
| DELETE | /api/users/{id} | ADMIN | Desativa conta do usuário |

### 4.3 Regras de Negócio Críticas

#### 4.3.1 Validação de pré-requisitos

Quando um aluno tenta registrar progresso em uma disciplina com status `PASSED` ou `IN_PROGRESS`, o backend executa a seguinte validação:

1. Busca todos os pré-requisitos da disciplina alvo na tabela `subject_prerequisites`;
2. Para cada pré-requisito, verifica se existe um registro em `student_progress` para aquele aluno com `status = PASSED`;
3. Se algum pré-requisito não estiver cumprido, lança `PrerequisiteNotSatisfiedException` com HTTP 422;
4. Apenas se todos os pré-requisitos estiverem cumpridos, o registro é persistido.

> **Esta é a regra de negócio mais importante do sistema** e o principal diferencial em relação ao projeto original, que fazia essa validação apenas no front-end.

#### 4.3.2 Imutabilidade de e-mail

O e-mail de um usuário não pode ser alterado após o cadastro. Tentativas de update no campo `email` retornam HTTP 400 com mensagem explícita.

#### 4.3.3 Unicidade de progresso

A constraint `UNIQUE(user_id, subject_id)` no banco garante que um aluno só pode ter um registro de progresso por disciplina. O endpoint POST verifica esta condição antes de tentar inserir, retornando HTTP 409 se já existir um registro.

#### 4.3.4 Deleção em cascata controlada

A remoção de uma disciplina só é permitida se não existirem registros de progresso de alunos associados a ela. Caso contrário, o sistema retorna HTTP 409 informando quantos alunos seriam afetados.

### 4.4 Tratamento de Erros

Um `GlobalExceptionHandler` centraliza o tratamento de todos os erros da API, garantindo respostas consistentes no formato:

```json
{
  "timestamp": "2026-05-26T14:32:00Z",
  "status": 422,
  "error": "Unprocessable Entity",
  "message": "Pré-requisito não cumprido: Anatomia I (ZOO001)",
  "path": "/api/progress"
}
```

| Exceção | HTTP | Situação |
|---|---|---|
| ResourceNotFoundException | 404 | Entidade não encontrada pelo ID |
| ValidationException | 400 | Dados de entrada inválidos (Bean Validation) |
| EmailAlreadyExistsException | 409 | Tentativa de cadastro com email existente |
| PrerequisiteNotSatisfiedException | 422 | Pré-requisito não cumprido |
| ProgressAlreadyExistsException | 409 | Progresso duplicado para mesma disciplina |
| AccessDeniedException | 403 | Ação não permitida para o role do usuário |
| AuthenticationException | 401 | Token inválido, expirado ou ausente |

### 4.5 Segurança

#### 4.5.1 Autenticação JWT

O fluxo de autenticação funciona da seguinte forma:

1. O cliente envia `POST /api/auth/login` com `email` e `password`;
2. O servidor valida as credenciais, consultando o banco e comparando o hash BCrypt;
3. Em caso de sucesso, gera um **access token JWT** (validade: 15 minutos) e um **refresh token** (validade: 7 dias);
4. O access token é retornado no corpo da resposta; o refresh token é armazenado em cookie HttpOnly;
5. Requisições subsequentes incluem o access token no header `Authorization: Bearer {token}`;
6. Quando o access token expira, o cliente usa o refresh token para obter um novo par de tokens.

#### 4.5.2 Autorização por roles

| Role | Acesso |
|---|---|
| Público (sem auth) | Grade curricular, detalhes de disciplinas, pré-requisitos |
| STUDENT | Tudo público + gerenciar próprio progresso + visualizar próprio perfil |
| ADMIN | Tudo do STUDENT + CRUD de cursos, disciplinas, usuários; visualizar progresso de todos os alunos |

#### 4.5.3 Configuração CORS

O backend permite requisições apenas das origens configuradas via variável de ambiente `ALLOWED_ORIGINS`. Em produção, apenas o domínio Vercel do frontend é permitido. Em desenvolvimento, `localhost:5173` é incluído.

---

## 5. Frontend — React 19 / TypeScript

### 5.1 Estrutura de Pastas

```
medvet-web/
  src/
    features/       → Módulos por domínio
      auth/         → Login, cadastro, contexto de auth
      grade/        → Grade curricular (pública)
      progress/     → Progresso do aluno
      admin/        → Painel administrativo
      profile/      → Perfil do usuário
    components/     → Componentes compartilhados
      ui/           → Primitivos (shadcn/ui)
      layout/       → Header, Footer, Sidebar
    hooks/          → Custom hooks globais
    lib/            → Configuração Axios, utils
    router/         → Definição de rotas
    store/          → Estado global (Zustand)
    types/          → TypeScript types e interfaces
```

### 5.2 Estrutura de Cada Feature

Cada módulo em `features/` segue a mesma estrutura interna para consistência:

```
features/grade/
  components/   → Componentes específicos da feature
  hooks/        → useGrade, useSubject, etc.
  services/     → Funções de chamada à API (Axios)
  types/        → Interfaces TypeScript da feature
  pages/        → Páginas roteáveis
```

### 5.3 Páginas e Rotas

| Rota | Componente | Auth | Descrição |
|---|---|---|---|
| / | HomePage | Público | Landing page com hero, sobre o sistema, CTA |
| /grade | GradePage | Público | Visualização da grade curricular por semestre |
| /grade/:subjectId | SubjectPage | Público | Detalhes da disciplina e seus pré-requisitos |
| /login | LoginPage | Público | Formulário de login |
| /register | RegisterPage | Público | Formulário de cadastro |
| /dashboard | DashboardPage | STUDENT | Painel do aluno com progresso visual |
| /progress | ProgressPage | STUDENT | Gestão completa do progresso por semestre |
| /profile | ProfilePage | STUDENT | Perfil e configurações do aluno |
| /admin | AdminDashboard | ADMIN | Dashboard administrativo |
| /admin/subjects | AdminSubjectsPage | ADMIN | CRUD de disciplinas |
| /admin/users | AdminUsersPage | ADMIN | Gestão de usuários |

### 5.4 Gerenciamento de Estado

#### 5.4.1 TanStack Query (servidor)

Toda comunicação com a API é gerenciada pelo TanStack Query. Isso garante cache automático, revalidação, loading states e error states sem código boilerplate:

```typescript
const { data: subjects, isLoading } = useQuery({
  queryKey: ['subjects', courseId, semesterNumber],
  queryFn: () => subjectService.getByCourse(courseId, semesterNumber),
  staleTime: 5 * 60 * 1000, // 5 minutos de cache
});
```

#### 5.4.2 Zustand (cliente)

O estado global do cliente — principalmente o contexto de autenticação — é gerenciado pelo Zustand:

```typescript
interface AuthStore {
  user: User | null;
  accessToken: string | null;
  isAuthenticated: boolean;
  login: (credentials: LoginDto) => Promise<void>;
  logout: () => void;
}
```

### 5.5 Funcionalidades por Módulo

#### 5.5.1 Módulo Grade (público)

- Listagem dos semestres do curso em formato de cards ou grid;
- Ao clicar em um semestre, expande a lista de disciplinas com código, nome e carga horária;
- Ao clicar em uma disciplina, abre modal ou página com ementa e lista de pré-requisitos;
- Para alunos autenticados, as disciplinas exibem badges visuais de status (Aprovado, Cursando, Pendente);
- Filtro por semestre, busca por nome/código de disciplina.

#### 5.5.2 Módulo Progresso (aluno autenticado)

- Visão geral com barra de progresso geral (% da grade concluída);
- Grid de semestres onde cada disciplina é clicável para atualizar status;
- Modal de edição de progresso com campos de status, nota e semestre/ano cursado;
- Validação visual de pré-requisitos: disciplinas bloqueadas são exibidas com indicação visual;
- Métricas calculadas no frontend com base nos dados retornados pela API: créditos acumulados, CH total, média ponderada estimada.

#### 5.5.3 Módulo Admin (administrador)

- Tabela paginada de disciplinas com busca e filtros;
- Formulário de criação/edição de disciplina com seleção de pré-requisitos via multiselect;
- Gestão de usuários com alteração de roles;
- Visualização do progresso de qualquer aluno por matrícula.

### 5.6 Componentes de Design

A UI é construída sobre **shadcn/ui** (componentes acessíveis baseados em Radix UI) com **Tailwind CSS** para estilização. Os componentes seguem a paleta de cores do projeto original (tons de verde/teal característicos da Medicina Veterinária).

| Componente | Uso |
|---|---|
| SemesterCard | Card de semestre com lista de disciplinas expansível |
| SubjectBadge | Badge colorido por status (Aprovado/Cursando/Pendente/Bloqueado) |
| ProgressCircle | Círculo de progresso percentual com animação |
| PrerequisiteTree | Visualização em árvore dos pré-requisitos de uma disciplina |
| ProgressModal | Modal para registrar/editar progresso em uma disciplina |
| MetricCard | Card de métrica (créditos, CH, média) |
| ProtectedRoute | HOC de roteamento que verifica autenticação e role |

---

## 6. DevOps, Infraestrutura e Deploy

### 6.1 Ambiente de Desenvolvimento Local

#### 6.1.1 Docker Compose

O ambiente local é orquestrado com Docker Compose, garantindo que qualquer desenvolvedor tenha tudo funcionando com um único comando:

```bash
docker compose up -d
```

O `docker-compose.yml` sobe os seguintes serviços:

| Serviço | Imagem | Porta | Descrição |
|---|---|---|---|
| postgres | postgres:16-alpine | 5432 | Banco de dados PostgreSQL |
| redis | redis:7-alpine | 6379 | Cache (opcional, para sessões futuras) |
| api | Build local | 8080 | Spring Boot (com hot reload via spring-devtools) |
| web | Build local | 5173 | Vite dev server (React) |

#### 6.1.2 Variáveis de ambiente

As configurações sensíveis são separadas por ambiente e nunca são commitadas no repositório:

```bash
# .env.local (frontend)
VITE_API_BASE_URL=http://localhost:8080/api

# .env (backend - não commitado)
DB_URL=jdbc:postgresql://localhost:5432/medvet
DB_USERNAME=medvet
DB_PASSWORD=medvet123
JWT_SECRET=seu-secret-aqui
JWT_EXPIRATION_MS=900000
ALLOWED_ORIGINS=http://localhost:5173
```

### 6.2 Pipeline CI/CD com GitHub Actions

O repositório usa dois workflows distintos — um para o backend e outro para o frontend — ativados a cada push na branch `main`.

#### 6.2.1 Workflow do backend

Arquivo: `.github/workflows/backend.yml`

1. Checkout do código e setup do Java 21;
2. Cache das dependências Maven;
3. Compilação do projeto com `mvn compile`;
4. Execução dos testes unitários e de integração com `mvn test`;
5. Geração do relatório de cobertura com JaCoCo;
6. Build do JAR com `mvn package -DskipTests`;
7. Build da imagem Docker e push para GitHub Container Registry;
8. Deploy automático no Railway via Railway CLI.

#### 6.2.2 Workflow do frontend

Arquivo: `.github/workflows/frontend.yml`

1. Checkout e setup do Node.js 22;
2. Cache do `node_modules` via `npm ci`;
3. Lint com ESLint — falha bloqueante;
4. Execução dos testes com Vitest;
5. Build de produção com `vite build`;
6. Deploy automático no Vercel via Vercel CLI.

### 6.3 Ambientes de Deploy

| Ambiente | Frontend | Backend | Banco |
|---|---|---|---|
| Desenvolvimento | localhost:5173 (Vite) | localhost:8080 (Spring) | localhost:5432 (Docker) |
| Produção | Vercel (CDN global) | Railway (container) | Railway PostgreSQL |

> **Por que Railway para o backend?** Railway oferece hospedagem de aplicações Java containerizadas com banco PostgreSQL integrado no plano gratuito. Não exige configuração de servidor, suporta variáveis de ambiente de forma segura e tem integração nativa com GitHub. Alternativas igualmente válidas: Render.com, Fly.io.

---

## 7. Estratégia de Testes

### 7.1 Testes no Backend (Java / JUnit 5)

#### 7.1.1 Testes unitários

Testam a lógica de cada serviço de forma isolada, mockando os repositórios com Mockito. São os testes mais rápidos e numerosos.

- `ProgressServiceTest`: valida a lógica de pré-requisitos — cenários de sucesso, pré-requisito ausente, pré-requisito com status FAILED;
- `AuthServiceTest`: valida registro com e-mail duplicado, login com senha errada, geração de token;
- `SubjectServiceTest`: valida regras de criação, edição e remoção de disciplinas.

#### 7.1.2 Testes de integração

Testam os endpoints completos com banco H2 em memória (ou Testcontainers com PostgreSQL real):

- `AuthControllerIntegrationTest`: fluxo completo de registro e login;
- `ProgressControllerIntegrationTest`: registro de progresso com validação de pré-requisito end-to-end;
- `SubjectControllerIntegrationTest`: CRUD completo de disciplinas.

#### 7.1.3 Cobertura mínima exigida

O pipeline bloqueia o deploy se a cobertura de testes unitários cair abaixo de **80%** nas classes de serviço. Configurado via JaCoCo no `pom.xml`.

### 7.2 Testes no Frontend (Vitest + Testing Library)

#### 7.2.1 Testes de componentes

- `SubjectBadge.test.tsx`: verifica renderização correta por status;
- `ProgressModal.test.tsx`: testa abertura, preenchimento e submissão do formulário;
- `ProtectedRoute.test.tsx`: testa redirecionamento para não autenticados e acesso correto por role.

#### 7.2.2 Testes de hooks

- `useProgress.test.ts`: verifica integração com TanStack Query (mock da API);
- `useAuth.test.ts`: fluxo de login, persistência de token e logout.

---

## 8. Plano de Desenvolvimento

### 8.1 Fases do Projeto

O desenvolvimento é dividido em cinco fases sequenciais. Cada fase entrega um incremento funcional e deployável.

#### Fase 1 — Fundação (Semana 1-2)

**Objetivo:** infraestrutura funcionando e autenticação completa

- **Backend:** setup do projeto Spring Boot, configuração do banco, migrations V1-V5, entidades JPA, AuthController + AuthService + JWT.
- **Frontend:** setup do projeto Vite + React + TypeScript, configuração Axios, página de Login e Cadastro, Zustand para auth.
- **DevOps:** Docker Compose local, repositório GitHub com estrutura de branches, primeiros GitHub Actions.
- **Entregável:** usuário consegue se cadastrar e fazer login. API documentada no Swagger.

#### Fase 2 — Grade Curricular Pública (Semana 3)

**Objetivo:** substituir o hardcode por dados do banco

- **Backend:** CoursesController, SubjectsController (GET público), migration V6 com dados da FAVET.
- **Frontend:** GradePage com listagem por semestre, SubjectPage com detalhes e pré-requisitos, migração visual do projeto original.
- **Entregável:** a grade curricular está funcionando com dados vindos do banco, visualmente equivalente ao projeto original.

#### Fase 3 — Progresso do Aluno (Semana 4-5)

**Objetivo:** funcionalidade central do sistema novo

- **Backend:** ProgressController + ProgressService com validação de pré-requisitos, endpoint de summary.
- **Frontend:** DashboardPage com barra de progresso, ProgressPage com grid de disciplinas por status, ProgressModal, badges de status.
- **Entregável:** aluno autenticado consegue registrar disciplinas concluídas e ver seu progresso visual na grade.

#### Fase 4 — Painel Administrativo (Semana 6)

**Objetivo:** gestão da grade via interface

- **Backend:** endpoints CRUD protegidos por role ADMIN, UsersController.
- **Frontend:** AdminDashboard, AdminSubjectsPage com tabela + formulário, AdminUsersPage.
- **Entregável:** admin consegue criar, editar e remover disciplinas e gerenciar usuários sem tocar no código.

#### Fase 5 — Qualidade e Deploy (Semana 7-8)

**Objetivo:** projeto pronto para portfólio público

- **Testes:** cobertura mínima de 80% nas camadas de serviço, testes de integração dos endpoints críticos.
- **CI/CD:** pipelines completos de backend e frontend com GitHub Actions.
- **Deploy:** backend no Railway, frontend no Vercel, domínio customizado configurado.
- **Documentação:** README detalhado, Swagger publicado, seed de dados de demonstração.
- **Entregável:** sistema acessível publicamente via URL permanente, com CI/CD validando cada PR.

### 8.2 Estrutura de Branches

| Branch | Propósito |
|---|---|
| `main` | Código estável em produção. Merge apenas via PR aprovado. |
| `develop` | Branch de integração. Features são mergeadas aqui antes de ir para main. |
| `feature/*` | Uma branch por funcionalidade (ex: `feature/progress-validation`). |
| `fix/*` | Correções de bugs (ex: `fix/prerequisite-check-null`). |
| `chore/*` | Atualizações de dependências, configurações (ex: `chore/update-flyway`). |

### 8.3 Convenção de Commits

O projeto adota **Conventional Commits** para histórico legível e geração automática de changelog:

```
feat: adiciona validação de pré-requisitos no ProgressService
fix: corrige NPE ao buscar disciplinas sem pré-requisitos
test: adiciona testes unitários para AuthService
chore: atualiza Spring Boot para 3.3.2
docs: adiciona documentação dos endpoints no Swagger
```

---

## 9. Diferenciais Técnicos para o Portfólio

### 9.1 O que este projeto demonstra

O Medvet System V2 demonstra competências que estão diretamente alinhadas com o que o mercado avalia em desenvolvedores plenos e sênior:

| Competência | Como é demonstrada no projeto |
|---|---|
| Arquitetura full stack | Separação clara entre SPA React e API REST Spring Boot, cada uma com seu próprio deploy |
| Design de API REST | Endpoints coerentes, versionados, documentados no Swagger, com contratos de request/response via DTOs |
| Segurança | Spring Security, JWT stateless, BCrypt, separação de roles, proteção de rotas no front |
| Modelagem de banco | Schema normalizado, foreign keys, constraints, índices, migrations versionadas com Flyway |
| Regras de negócio | Validação de pré-requisitos no servidor — lógica de grafo simples implementada em código limpo |
| Qualidade de código | Testes unitários e de integração, cobertura mínima configurada, ESLint + checkstyle |
| DevOps | Docker Compose local, GitHub Actions CI/CD, deploy automatizado em produção |
| TypeScript avançado | Interfaces bem tipadas, generics nos hooks de API, discriminated unions para status |
| Java moderno | Java 21 com Records para DTOs, Optional, streams, Virtual Threads habilitados |
| Evolução de projeto | Transformar uma landing page estática em sistema completo mostra capacidade de crescimento |

### 9.2 Pontos de Destaque para Entrevistas

> **Validação de pré-requisitos:** "A validação de pré-requisitos acontece no servidor, não no front. O front pode ser bypassado — o servidor não. Usei uma travessia de grafo simples no SubjectService para verificar se todos os antecessores estão com status PASSED antes de registrar a aprovação."

> **Versionamento de schema:** "Usei Flyway para versionar o schema. Isso significa que qualquer membro do time que clone o projeto vai ter o banco exatamente igual ao de produção, sem precisar rodar scripts manuais."

> **Stateless com JWT:** "O backend é completamente stateless — não armazena sessão. O JWT carrega o userId e o role. O servidor só precisa validar a assinatura do token para saber quem está fazendo a requisição."

> **Virtual Threads:** "Habilitei Virtual Threads do Java 21 no Spring Boot. Isso permite alta concorrência sem precisar de programação reativa, mantendo o código simples e imperativo."

---

## 10. Glossário e Referências

### 10.1 Glossário

| Termo | Definição |
|---|---|
| SPA | Single Page Application — aplicação web que carrega uma única página HTML e atualiza o conteúdo dinamicamente via JavaScript |
| JWT | JSON Web Token — padrão de token compacto e autocontido para transmitir informações entre partes de forma segura |
| BCrypt | Algoritmo de hash de senhas com salt automático, considerado padrão ouro para armazenamento de senhas |
| ORM | Object-Relational Mapping — técnica de mapeamento entre objetos Java e tabelas do banco de dados |
| DTO | Data Transfer Object — objeto usado para transportar dados entre camadas sem expor entidades internas |
| Flyway | Ferramenta de versionamento e migração de banco de dados via scripts SQL sequenciais |
| CI/CD | Continuous Integration / Continuous Deployment — prática de automação de build, testes e deploy |
| Virtual Threads | Feature do Java 21 (Project Loom) que permite criar milhares de threads leves sem overhead do SO |
| TanStack Query | Biblioteca React para gerenciamento de estado de servidor com cache, revalidação e synchronização automática |
| Zustand | Biblioteca minimalista de gerenciamento de estado global para React, alternativa ao Redux |

### 10.2 Referências e Documentações

- [Spring Boot 3 Reference](https://docs.spring.io/spring-boot/docs/3.x/reference/html/)
- [Spring Security JWT](https://docs.spring.io/spring-security/reference/)
- [React 19 Docs](https://react.dev/)
- [TanStack Query](https://tanstack.com/query/latest)
- [Flyway Documentation](https://documentation.red-gate.com/fd)
- [shadcn/ui](https://ui.shadcn.com/)
- [Railway Deploy](https://docs.railway.app/)
- [Vercel Deploy](https://vercel.com/docs)
- [Conventional Commits](https://www.conventionalcommits.org/)
- [Projeto original (referência)](https://github.com/Paul0Jr/Medvet-project)

---

*Medvet System V2 — Documentação Técnica · Gerada para fins de portfólio e desenvolvimento · 2026*
