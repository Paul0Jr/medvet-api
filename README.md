# WebFAVET / Medvet API

Sistema web para consulta da matriz curricular e acompanhamento do progresso acadêmico dos estudantes de Medicina Veterinária da UECE/FAVET.

A aplicação é um monólito Spring Boot: o backend, as páginas Thymeleaf e os assets web são entregues pelo mesmo processo. A autenticação utiliza formulário, sessão HTTP e Spring Security.

## Funcionalidades

### Acesso público

- Consulta da matriz curricular, disciplinas e pré-requisitos.
- Consulta de docentes e suas disciplinas.
- Páginas de grupos acadêmicos e links úteis.
- Cadastro e ativação de conta por e-mail.
- Login e recuperação de senha.

### Estudante

- Perfil com estatísticas de progresso, créditos e carga horária.
- Registro de disciplinas como `CURSANDO` ou `CONCLUIDA`.
- Validação de pré-requisitos concluídos.
- Simulação dos próximos semestres considerando créditos, disciplinas obrigatórias, optativas e pré-requisitos.
- Efetivação da seleção simulada como matrícula em andamento.

### Administração

- Cadastro e edição de disciplinas.
- Associação e remoção de pré-requisitos.
- Detecção de autorreferência e ciclos entre pré-requisitos.
- Cadastro e edição de docentes.
- Associação entre docentes e disciplinas.
- Operações administrativas de estudantes, disciplinas e docentes pela API.

## Tecnologias

| Área | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 4.0.6 |
| Interface web | Thymeleaf, HTML, CSS e JavaScript |
| Segurança | Spring Security, BCrypt e sessão HTTP |
| Persistência | Spring Data JPA e Hibernate |
| Banco principal | PostgreSQL 16 |
| IA local | Ollama (configurável) |
| Migrations | Flyway |
| Testes | JUnit 5, Mockito, MockMvc e H2 |
| Build | Maven Wrapper |
| Container | Docker multi-stage |

> `JWT_SECRET` é o nome histórico do segredo usado nos tokens de ativação e recuperação. A autenticação da aplicação não utiliza JWT Bearer; ela é baseada em sessão.

## Arquitetura

```text
Navegador
   |
   | HTML/Thymeleaf e JSON
   v
Controllers web e REST
   |
   v
Serviços de aplicação e domínio
   |
   v
Spring Data JPA
   |
   v
PostgreSQL
```

O código é organizado por domínio:

```text
src/main/java/com/medvet/
|-- HomeController.java
|-- MatrizController.java
|-- ProfessorWebController.java
|-- SimulationWebController.java
|-- StudentWebController.java
|-- modules/
|   |-- professor/
|   |-- student/
|   `-- subject/
`-- shared/
    |-- config/
    |-- dto/
    |-- exception/
    |-- service/
    |-- utils/
    `-- validation/
```

Cada módulo reúne API, serviços de aplicação, entidades, DTOs, mapeadores e repositórios. Templates e assets ficam em:

```text
src/main/resources/templates/
src/main/resources/static/
src/main/resources/db/migration/
```

## Modelo De Dados

| Entidade | Responsabilidade |
|---|---|
| `Student` | Cadastro, credenciais e estado de ativação do estudante |
| `Subject` | Disciplina, semestre, créditos, carga horária e tipo obrigatório/optativo |
| `Professor` | Dados acadêmicos do docente |
| `StudentSubject` | Progresso do estudante em uma disciplina |

Relacionamentos principais:

- `StudentSubject` relaciona estudante e disciplina e aceita os estados `CURSANDO` e `CONCLUIDA`.
- `Subject` possui relação N:N autorreferenciada para pré-requisitos.
- `Professor` e `Subject` possuem relação N:N.
- O par estudante/disciplina é único no progresso acadêmico.

## Requisitos

- Java 21.
- Docker e Docker Compose, caso o PostgreSQL local seja executado em container.
- PostgreSQL acessível pela aplicação.
- Credenciais administrativas.
- Segredo de tokens com no mínimo 32 bytes.
- Conta no Resend para entrega real dos e-mails de ativação e recuperação.

O Maven não precisa estar instalado globalmente, pois o repositório inclui Maven Wrapper.

## Configuração

Crie um arquivo `.env` na raiz a partir de `.env.example`. O `.env` é ignorado pelo Git e não deve ser commitado.

No Windows PowerShell, gere um segredo local sem valor padrão conhecido:

```powershell
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$bytes = New-Object byte[] 48
$rng.GetBytes($bytes)
[Convert]::ToBase64String($bytes)
$rng.Dispose()
```

Use o resultado como valor de `JWT_SECRET` no `.env`. Em produção, gere outro valor e armazene-o no gerenciador de segredos da plataforma.

Exemplo para desenvolvimento local com os valores padrão do PostgreSQL do Compose:

```dotenv
DATABASE_URL=jdbc:postgresql://localhost:5432/medvet
DATABASE_USERNAME=medvet
DATABASE_PASSWORD=medvet_password_secure

ADMIN_USERNAME=admin
ADMIN_PASSWORD=substitua-por-uma-senha-forte
JWT_SECRET=substitua-por-um-segredo-aleatorio-com-pelo-menos-32-bytes

RESEND_API_KEY=
RESEND_FROM_EMAIL=
RESEND_REPLY_TO_EMAIL=

APP_BASE_URL=http://localhost:8080
PORT=8080
AI_PROVIDER=ollama
OLLAMA_BASE_URL=http://localhost:11434
OLLAMA_MODEL=qwen2.5:3b
OLLAMA_TIMEOUT_MS=300000
```

Variáveis obrigatórias:

| Variável | Descrição |
|---|---|
| `DATABASE_URL` | URL JDBC do PostgreSQL |
| `DATABASE_USERNAME` | Usuário do banco |
| `DATABASE_PASSWORD` | Senha do banco |
| `ADMIN_USERNAME` | Login da conta administrativa em memória |
| `ADMIN_PASSWORD` | Senha da conta administrativa |
| `JWT_SECRET` | Segredo aleatório com no mínimo 32 bytes |

Variáveis opcionais:

| Variável | Padrão | Descrição |
|---|---|---|
| `PORT` | `8080` | Porta HTTP |
| `APP_BASE_URL` | `http://localhost:8080` | URL usada na geração de links de e-mail |
| `RESEND_API_KEY` | vazio | Chave da API Resend |
| `RESEND_FROM_EMAIL` | endereço configurado pela aplicação | Remetente verificado no Resend |
| `RESEND_REPLY_TO_EMAIL` | vazio | Endereço de resposta |
| `AI_PROVIDER` | `gemini` | Provedor de IA: `ollama` (local) ou `gemini` (deploy) |
| `OLLAMA_BASE_URL` | `http://localhost:11434` | Endereço do servidor Ollama |
| `OLLAMA_MODEL` | `qwen2.5:3b` | Modelo local instalado no Ollama |
| `OLLAMA_TIMEOUT_MS` | `300000` | Tempo máximo da geração local em milissegundos (5 minutos) |
| `GEMINI_API_KEY` | vazio | Chave para o provedor Gemini |
| `GEMINI_MODEL` | `gemini-3.5-flash-lite` | Modelo usado pelo Gemini |
| `GEMINI_TIMEOUT_MS` | `15000` | Tempo máximo da chamada ao Gemini em milissegundos |

Para desenvolvimento local, configure `AI_PROVIDER=ollama` no `.env`, instale/inicie o Ollama e baixe o modelo:

```powershell
ollama pull qwen2.5:3b
```

No ambiente de deploy, configure `AI_PROVIDER=gemini` e defina `GEMINI_API_KEY` nas variáveis do serviço. O padrão da aplicação também é Gemini caso `AI_PROVIDER` não seja definido.

As simulações de semestre sempre consultam o provedor de IA configurado; se o Ollama/Gemini estiver indisponível ou sem configuração, a API retorna erro em vez de usar uma projeção determinística.

Sem `RESEND_API_KEY`, a aplicação inicia, mas não entrega os links de ativação e recuperação. Não use esse modo para validar o fluxo completo de cadastro.

## Execução Local

Inicie o PostgreSQL:

```bash
docker compose up -d postgres
```

No Windows, execute a aplicação com:

```powershell
.\mvnw.cmd spring-boot:run
```

No Linux ou macOS:

```bash
./mvnw spring-boot:run
```

A aplicação ficará disponível em [http://localhost:8080](http://localhost:8080).

O perfil de desenvolvimento habilita exibição de SQL e atualização automática do schema:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

## Docker

O Compose sobe PostgreSQL, Redis, Ollama e a aplicação.

Baixe o modelo no container Ollama antes de solicitar uma simulação:

```bash
docker compose up -d ollama
docker compose exec ollama ollama pull qwen2.5:3b
docker compose up -d app
```

O Ollama do Compose fica acessível apenas pela rede interna do Compose, evitando conflito com uma instalação local do Ollama que já use a porta `11434`. A aplicação o acessa pelo endereço `http://ollama:11434`; use `docker compose exec ollama ollama ...` para administrar modelos. O volume `ollama_data` persiste os modelos. A inferência local exige memória e CPU adequadas; dimensione esses recursos conforme o modelo escolhido.

Construa a imagem:

```bash
docker build -t medvet-api .
```

Exemplo de execução da aplicação em container usando o `.env` local:

```bash
docker run --rm --env-file .env -p 8080:8080 medvet-api
```

Quando a aplicação roda em container, `localhost` aponta para o próprio container. Ajuste `DATABASE_URL` para um host acessível pelo container antes de usar esse comando.

O serviço Redis presente no Compose ainda não é consumido pela aplicação. Cache, cooldowns e contadores são mantidos em memória.

## Rotas Web

### Públicas

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/` | Página inicial |
| `GET` | `/matriz` | Matriz curricular |
| `GET` | `/docentes` | Docentes |
| `GET` | `/grupos` | Grupos acadêmicos |
| `GET` | `/links-uteis` | Links úteis |
| `GET/POST` | `/cadastro` | Cadastro de estudante |
| `GET` | `/confirmacao` | Ativação de conta por token |
| `POST` | `/confirmacao/reenviar` | Reenvio da ativação |
| `GET/POST` | `/recuperar-senha` | Solicitação de recuperação |
| `GET/POST` | `/redefinir-senha` | Redefinição de senha |
| `GET/POST` | `/login` | Login por formulário |
| `POST` | `/logout` | Encerramento da sessão |

### Estudante

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/perfil` | Perfil e progresso acadêmico |
| `POST` | `/perfil/editar-nome` | Alteração do nome |
| `POST` | `/perfil/matriz` | Atualização do progresso |
| `GET` | `/simulador` | Interface do simulador |
| `POST` | `/simulador/calcular` | Cálculo da projeção |
| `POST` | `/simulador/salvar` | Registro da seleção como cursando |

### Administração

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/matriz` | Cadastro de disciplina |
| `POST` | `/matriz/editar` | Edição de disciplina |
| `POST` | `/matriz/prerequisito/associar` | Associação de pré-requisito |
| `POST` | `/matriz/prerequisito/desassociar` | Remoção de pré-requisito |
| `POST` | `/docentes` | Cadastro de docente |
| `POST` | `/docentes/editar` | Edição de docente |
| `POST` | `/docentes/associar` | Associação de disciplina ao docente |
| `POST` | `/docentes/desassociar` | Remoção da associação |

## API REST

A API usa a mesma sessão da interface web. Ela não aceita autenticação Bearer/JWT. Requisições mutáveis também estão sujeitas à proteção CSRF do Spring Security.

### Progresso Do Estudante

Base: `/api/students/me/subjects`, acesso `STUDENT`.

| Método | Endpoint | Descrição |
|---|---|---|
| `GET` | `/api/students/me/subjects` | Lista o progresso do estudante autenticado |
| `POST` | `/api/students/me/subjects` | Registra ou atualiza uma disciplina |
| `DELETE` | `/api/students/me/subjects/{subjectId}` | Remove uma disciplina do progresso |

Exemplo do corpo de criação/atualização:

```json
{
  "subjectId": 1,
  "status": "CURSANDO"
}
```

### Estudantes

Base: `/api/students`, acesso `ADMIN`.

| Método | Endpoint |
|---|---|
| `GET` | `/api/students/{id}` |
| `GET` | `/api/students/email/{email}` |
| `POST` | `/api/students` |
| `PUT` | `/api/students/{id}` |
| `DELETE` | `/api/students/{id}` |

### Disciplinas

Base: `/api/subjects`, acesso `ADMIN`.

| Método | Endpoint |
|---|---|
| `GET` | `/api/subjects` |
| `GET` | `/api/subjects/{id}` |
| `POST` | `/api/subjects` |
| `PUT` | `/api/subjects/{id}` |
| `DELETE` | `/api/subjects/{id}` |
| `POST` | `/api/subjects/{id}/prerequisites/{prereqId}` |
| `DELETE` | `/api/subjects/{id}/prerequisites/{prereqId}` |

O endpoint de coleção suporta `If-None-Match` e pode responder `304 Not Modified`.

### Docentes

Base: `/api/docentes`, acesso `ADMIN`.

| Método | Endpoint |
|---|---|
| `GET` | `/api/docentes` |
| `GET` | `/api/docentes/{id}` |
| `POST` | `/api/docentes` |
| `GET` | `/api/docentes/subject/{subjectId}` |
| `POST` | `/api/docentes/{professorId}/subjects/{subjectId}` |
| `DELETE` | `/api/docentes/{professorId}/subjects/{subjectId}` |

## Testes

As configurações de teste ficam em `src/test/resources/application-test.properties`. A suíte usa H2 em memória no modo de compatibilidade com PostgreSQL.

Windows:

```powershell
.\mvnw.cmd clean test
```

Linux ou macOS:

```bash
./mvnw clean test
```

Executar uma classe específica:

```powershell
.\mvnw.cmd "-Dtest=SecureTokenServiceTest" test
```

Empacotar sem executar novamente os testes:

```powershell
.\mvnw.cmd clean package -DskipTests
```

## Segurança

- Senhas de estudantes e administrador são codificadas com BCrypt.
- Contas de estudantes permanecem inativas até a confirmação do e-mail.
- Rotas de estudante e administração são protegidas por role.
- CSRF permanece habilitado.
- Tokens e links de ativação ou recuperação não são registrados nos logs.
- `JWT_SECRET` é obrigatório e não possui valor padrão.
- `.env` e suas variantes locais são ignorados pelo Git e pelo contexto Docker.

Não coloque credenciais no código, em commits, logs ou arquivos de exemplo. Em produção, configure-as no gerenciador de segredos da plataforma.

## Limitações Conhecidas

- As migrations `V1` a `V6` usam um separador diferente de `V7` a `V11`. Antes de provisionar um banco novo ou renomear migrations, audite o `flyway_schema_history` dos bancos existentes.
- Os testes usam H2 e ainda não validam as migrations em PostgreSQL real.
- O salvamento da matrícula simulada ainda não repete todas as validações do cálculo nem garante atomicidade do lote.
- Tokens de ativação e recuperação ainda são reutilizáveis até expirarem e serão reforçados em uma etapa posterior.
- O Redis do Compose não é utilizado.
- O Compose usa `DB_NAME`, `DB_USER` e `DB_PASSWORD`, enquanto a aplicação usa `DATABASE_URL`, `DATABASE_USERNAME` e `DATABASE_PASSWORD`.
- O workflow atual do GitHub Actions apenas mantém o serviço Render ativo; ainda não existe pipeline de build e testes.
- `GET /matriz/fluxograma` apenas redireciona para `/matriz`.

## Deploy

O `Dockerfile` gera uma imagem multi-stage com Java 21 e configura o heap para ambientes limitados a aproximadamente 512 MB. O projeto possui configuração de porta dinâmica para plataformas como Render.

Antes de publicar uma nova versão:

1. Execute `clean test` e avalie qualquer falha.
2. Valide as migrations em uma cópia do PostgreSQL de destino.
3. Faça backup do banco.
4. Configure todas as variáveis obrigatórias no ambiente.
5. Confirme que `APP_BASE_URL` aponta para o domínio público correto.
6. Teste login, cadastro, ativação, recuperação e operações administrativas.

## Referências

- [Spring Boot](https://docs.spring.io/spring-boot/index.html)
- [Spring Security](https://docs.spring.io/spring-security/reference/)
- [Thymeleaf](https://www.thymeleaf.org/documentation.html)
- [Spring Data JPA](https://docs.spring.io/spring-data/jpa/reference/)
- [Flyway](https://documentation.red-gate.com/fd)
- [PostgreSQL](https://www.postgresql.org/docs/16/)
- [Docker](https://docs.docker.com/)
