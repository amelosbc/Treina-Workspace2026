# DESIGN: TaskManager Architecture & Technical Blueprint

Este documento descreve as decisões arquiteturais, padrões de design, componentes tecnológicos e o fluxo de dados do backend do **TaskManager**.

---

## 1. Visão Geral da Arquitetura (Clean Architecture)

A aplicação segue a divisão estrita de responsabilidades em três camadas fundamentais:

```mermaid
graph TD
    subgraph Infrastructure Layer ["Infraestrutura (infrastructure)"]
        Controllers["REST Controllers<br/>(BoardController, TaskController)"]
        Security["Security Filters & JWT Auth<br/>(ClerkJwtFilter, DevMockAuthFilter)"]
        Repositories["Spring Data JPA Repositories<br/>(BoardRepository, TaskRepository, UserRepository)"]
        Advice["GlobalExceptionHandler & OpenAPI/Swagger"]
    end

    subgraph Application Layer ["Aplicação (application)"]
        Services["Use Cases & Domain Services<br/>(BoardService, TaskService, UserService)"]
        DTOs["Immutable Records / DTOs<br/>(TaskResponseDTO, MoveTaskDTO, BoardDTO)"]
    end

    subgraph Domain Layer ["Domínio (domain)"]
        Entities["JPA Entities<br/>(User, Board, Task)"]
        Enums["Value Objects & Enums<br/>(TaskStatus, TaskPriority)"]
        Exceptions["Domain Exceptions<br/>(ResourceNotFoundException, DomainValidationException)"]
    end

    Controllers -->|Consome DTOs e chama| Services
    Services -->|Aplica regras de negócio sobre| Entities
    Services -->|Persiste via interfaces| Repositories
    Security -->|Injeta contexto do usuário no| Services
```

### Regras de Dependência:
1. **Domínio:** Não depende de nenhuma camada externa (exceto anotações padrão JPA/Jakarta). É o coração das regras de negócio.
2. **Aplicação:** Orquestra os fluxos de trabalho (casos de uso) convertendo DTOs ↔ Entidades. Não conhece detalhes HTTP/REST.
3. **Infraestrutura:** Lida com frameworks externos (Spring MVC, Spring Security, Hibernate, H2, Swagger).

---

## 2. Pilha Tecnológica (Tech Stack)

| Tecnologia | Versão | Propósito |
|---|---|---|
| **Java** | 21 LTS | Registros (*records*), *pattern matching*, *sealed classes*, virtual threads. |
| **Spring Boot** | 3.4.1 | Framework base (Spring Web MVC, Spring Data JPA, Spring Validation). |
| **Spring Security** | 6.x | Proteção de endpoints, Resource Server e validação de tokens JWT. |
| **Clerk Auth** | SDK / JWKS | Gerenciamento de identidade, Magic Link e OTP no frontend. |
| **H2 Database** | 2.3.x | Banco de dados relacional embarcado persistido em arquivo (`./data/taskdb`). |
| **Flyway** | (gerenciado pelo Spring Boot) | Versionamento do schema por migrações em `src/main/resources/db/migration/`. Ver §4.3. |
| **SpringDoc OpenAPI** | 2.7.0 | Especificação OpenAPI 3.0 e UI interativa Swagger. |
| **Maven** | 3.9.9 | Gerenciamento de dependências e ciclo de vida do build. |
| **JUnit 5 + Mockito** | Latest | Testes unitários e de integração com SpringBootTest e MockMvc. |

---

## 3. Segurança e Fluxo de Autenticação

A aplicação atua como um **OAuth2 Resource Server** sem estado (*stateless*):

```mermaid
sequenceDiagram
    autonumber
    actor Client as Frontend / Swagger
    participant Filter as Security Filter (Dev / Prod)
    participant Sync as User JIT Service
    participant API as Controller / Use Case
    participant DB as H2 Database

    Client->>Filter: Request com Bearer Token (ou X-Mock-User em dev)
    alt Produção (Clerk JWT)
        Filter->>Filter: Valida assinatura via Clerk JWKS
        Filter->>Sync: Extrai 'sub' (clerkUserId), 'email' e 'name'
    else Perfil 'dev' (Mock Auth)
        Filter->>Sync: Usa ID e email do header X-Mock-User
    end

    Sync->>DB: Busca User por clerkUserId
    alt Primeiro Acesso (Usuário novo)
        Sync->>DB: Cria User + "Meu Primeiro Quadro" + 3 Tarefas Onboarding
    end

    Filter->>API: Repassa requisição com SecurityContext autenticado
    API->>DB: Executa operação garantindo isolamento por userId
    API-->>Client: 200 OK com Payload JSON
```

---

## 4. Persistência e Estratégia de Dados

### 4.1. Configuração do H2 em Arquivo
O banco de dados não roda em memória volátil, mas grava em disco local:
```properties
spring.datasource.url=jdbc:h2:file:./data/taskdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE
spring.datasource.driverClassName=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=validate
spring.flyway.enabled=true
```

O schema **não** é mais alterado pelo Hibernate. As migrações do Flyway criam e evoluem o schema, e o Hibernate apenas valida que as entidades batem com ele (`validate`).

### 4.3. Migrações de Schema (Flyway)
- Os arquivos ficam em `src/main/resources/db/migration/` e seguem o padrão `V<n>__<descricao>.sql`.
- A `V1__schema_inicial.sql` cria as tabelas `users`, `boards` e `tasks`, com seus índices.
- **Regra:** uma migração já aplicada nunca é editada. Mudanças de schema entram como nova versão (`V2__...`, `V3__...`).
- **Motivo da decisão:** com `ddl-auto=update`, o Hibernate não consegue adicionar colunas `NOT NULL` em tabelas que já têm dados. Isso fazia a aplicação falhar ao subir com um banco antigo.

### 4.2. Soft Delete
Para manter histórico e permitir recuperação de dados:
* As entidades `Board` e `Task` possuem a coluna `deleted_at TIMESTAMP NULL`.
* Os repositórios executam consultas padrão filtrando `WHERE deleted_at IS NULL`.
* O método `delete()` faz um *update* preenchendo `deleted_at = LocalDateTime.now()`.
* **Regra Híbrida na Exclusão de Quadros (Frontend Integration Contract):**
  * `DELETE /api/boards/{id}` (com `cascade=false` por padrão) verifica se existem tarefas ativas (`deleted_at IS NULL`) vinculadas ao quadro.
  * Caso existam tarefas ativas e `cascade=false`, lança `BoardNotEmptyException` (tratada como `409 Conflict` com `{ "code": "BOARD_HAS_ACTIVE_TASKS", "activeTaskCount": N }`), permitindo ao frontend exibir uma confirmação explícita ao usuário.
  * Caso o usuário confirme (`DELETE /api/boards/{id}?cascade=true`), o quadro e todas as suas tarefas ativas recebem `deleted_at = now()` dentro da mesma transação `@Transactional` (preservando o `deleted_at` original de tarefas já excluídas anteriormente).
  * Tarefas já marcadas com `deleted_at != null` não bloqueiam a exclusão de um quadro vazio.

---

## 5. Algoritmo de Movimentação no Kanban (Dense Shift)

Ao movimentar uma tarefa para outra coluna ou reordenar:

```
Caso 1: Movendo da Coluna TO_DO para IN_PROGRESS na posição 0
Coluna Origem (TO_DO):
  - Tarefas com pos > posOrigem: pos = pos - 1 (fecha a lacuna)
Coluna Destino (IN_PROGRESS):
  - Tarefas com pos >= posDestino: pos = pos + 1 (abre espaço)
Tarefa Movida:
  - status = IN_PROGRESS, pos = 0
```
Toda a operação é executada de forma atômica sob a anotação `@Transactional`.

---

## 6. Estrutura de Pacotes do Projeto

```
src/main/java/com/amelosbc/taskmanager/
├── TaskmanagerApplication.java
├── domain/
│   ├── User.java
│   ├── Board.java
│   ├── Task.java
│   ├── TaskStatus.java
│   ├── TaskPriority.java
│   └── UserRepository.java / BoardRepository.java / TaskRepository.java
├── application/
│   ├── UserService.java
│   ├── BoardService.java
│   ├── TaskService.java
│   └── dto/
│       ├── BoardDTO.java
│       ├── TaskDTO.java
│       └── MoveTaskDTO.java
└── infrastructure/
    ├── config/ (OpenApiConfig, SecurityConfig)
    ├── security/ (ClerkJwtFilter, DevMockAuthFilter, CurrentUserContext)
    └── controllers/ (BoardController, TaskController, GlobalExceptionHandler)
```

> **Estado atual:** os controllers e o `GlobalExceptionHandler` ainda estão em `infrastructure/`, e não em `infrastructure/controllers/` como descrito acima. `ResourceNotFoundException` está em `domain/`, conforme a §1.

---

## 7. Estratégia de Testes e Ambiente Local

- **Testes automatizados** (`mvn test`): unitários com Mockito e integração com `@SpringBootTest` e MockMvc. Usam o perfil `test`, com H2 em memória. O schema é criado pelas mesmas migrações do Flyway, então elas também são testadas.
- **Ambiente local**: o perfil padrão usa o H2 em arquivo (`./data/taskdb`), e a autenticação é o mock `X-Mock-User`, restrito ao perfil `dev` pela decisão do ADR-0003.
- **Como testar a API manualmente** (Swagger UI, Postman, `curl`, resolução de problemas): ver [docs/TESTING.md](docs/TESTING.md). Este documento descreve a estratégia; o guia traz os passos.
