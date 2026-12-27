# SPEC-001: TaskManager SaaS Kanban API

## 1. Visão Geral e Objetivo do Produto
O **TaskManager** é uma API REST desenvolvida em **Spring Boot (Java 21)** voltada para servir como backend de um produto SaaS de gerenciamento de tarefas pessoal e acadêmico/profissional (ex: estudos DIO e rotina diária), estruturado em torno da metodologia **Kanban**.

---

## 2. Decisões Arquiteturais e Tecnologias

| Área | Decisão | Detalhe |
|---|---|---|
| **Linguagem & Framework** | Java 21 LTS + Spring Boot 3.4.1 | Clean Architecture (Domain, Application, Infrastructure). |
| **Autenticação** | Clerk com OTP + Dev Mock | Em prod: JWT validado via JWKS. Em `dev`: header opcional `X-Mock-User` para testes no Swagger/Postman. (Ver ADR-0001) **Status atual:** apenas o mock está implementado; a validação JWT está pendente (ADR-0003, ticket 07). |
| **Sincronização de Usuários** | JIT Sync + Onboarding | Na primeira requisição, cria o `User` local e um quadro inicial `"Meu Primeiro Quadro"` com 3 tarefas de boas-vindas. |
| **Banco de Dados** | H2 em arquivo local (`jdbc:h2:file:./data/taskdb`) | Dados persistem entre reinicializações sem dependência de Docker. |
| **Reordenação Kanban** | Reordenação Densa (Shift) | Posições inteiras contíguas (`0, 1, 2...`). Atualizações com shift em lote transacional. (Ver ADR-0002) |
| **Estrutura de Exclusão** | Soft Delete (Híbrido em Boards) | Registros contêm `deleted_at` para histórico e auditoria. Excluir um `Board` com tarefas ativas exige confirmação explícita (`?cascade=true`); caso contrário retorna `409 Conflict`. |
| **Documentação da API** | SpringDoc OpenAPI (Swagger UI) | Rotas `/swagger-ui/**` e `/api-docs/**` públicas. `/h2-console/**` só existe e fica público no perfil `dev`. |

---

## 3. Modelo de Domínio (Linguagem Ubíqua)

Consulte o [GLOSSARY.md](GLOSSARY.md) para definições detalhadas de cada termo.

```mermaid
erDiagram
    User ||--o{ Board : "possui"
    Board ||--o{ Task : "contém (obrigatório)"

    User {
        Long id PK
        String clerkUserId UK "ID único do Clerk (sub)"
        String email
        String name
        LocalDateTime createdAt
        LocalDateTime updatedAt
    }

    Board {
        Long id PK
        Long userId FK
        String name "ex: Estudos DIO"
        String description
        LocalDateTime createdAt
        LocalDateTime updatedAt
        LocalDateTime deletedAt "Soft delete"
    }

    Task {
        Long id PK
        Long boardId FK "Obrigatório: toda tarefa pertence a um quadro"
        String title
        String description "Markdown"
        TaskStatus status "BACKLOG, TO_DO, IN_PROGRESS, IN_REVIEW, DONE"
        TaskPriority priority "LOW, MEDIUM, HIGH, URGENT"
        Integer position "0, 1, 2... dentro da coluna ou do backlog"
        Boolean completed "Derivado: true só em DONE"
        LocalDate dueDate
        LocalDateTime createdAt
        LocalDateTime updatedAt
        LocalDateTime deletedAt "Soft delete"
    }
```


**Regras do modelo:**
- **Backlog por quadro (ADR-0004):** cada quadro tem seu backlog, representado pelo status `BACKLOG`. Ele fica fora das quatro colunas do kanban e tem ordem própria (posições densas `0, 1, 2...`, [ADR-0002](docs/adr/0002-dense-kanban-reordering.md)), independente das colunas.
- **Tarefa sempre vinculada a um quadro:** `boardId` é obrigatório e a regra é garantida pelo schema (migração V2, ver [DESIGN.md](DESIGN.md) §4.3). Não existem tarefas soltas.
- **`completed`:** derivado do status. É `true` somente em `DONE`; em `BACKLOG` (e nas demais colunas) é `false`.
- **Dono da tarefa:** é o dono do quadro; a tarefa não tem campo de usuário.
- **Mover entre quadros** não é suportado.

---

## 4. Endpoints e Contratos de API

### 4.1. Quadros (Boards)
- `GET /api/boards` - Lista todos os quadros ativos do usuário autenticado.
- `GET /api/boards/{id}` - Obtém o quadro com suas tarefas ativas. A resposta tem `boardId`, `boardName`, `boardDescription` e dois campos de tarefas:
  - `columns`: mapa com exatamente as 4 colunas do kanban (`TO_DO`, `IN_PROGRESS`, `IN_REVIEW`, `DONE`), cada uma com a lista de tarefas ordenada por posição. `BACKLOG` nunca aparece aqui.
  - `backlog`: lista separada com as tarefas de status `BACKLOG`, ordenada por posição (prioridade de cima para baixo).
- `POST /api/boards` - Cria um novo quadro.
- `PUT /api/boards/{id}` - Atualiza metadados do quadro (nome, descrição).
- `DELETE /api/boards/{id}?cascade=false` - Soft delete híbrido do quadro:
  - Se o quadro não possuir tarefas ativas (`deleted_at IS NULL`), realiza o soft delete e retorna `204 No Content`.
  - As tarefas do backlog contam como tarefas ativas.
  - Se possuir tarefas ativas e `cascade=false` (padrão), bloqueia a exclusão retornando `409 Conflict` com `{ "code": "BOARD_HAS_ACTIVE_TASKS", "activeTaskCount": N, "message": "..." }` para que o frontend solicite confirmação.
  - Se `cascade=true`, realiza o soft delete do quadro e de todas as suas tarefas ativas (inclusive as do backlog) em cascata, retornando `204 No Content`.

### 4.2. Tarefas (Tasks)
- `GET /api/boards/{boardId}/tasks` - Lista plana das tarefas do quadro, incluindo o backlog, com filtros opcionais (`?status=IN_PROGRESS&priority=HIGH`). `status` aceita `BACKLOG`, `TO_DO`, `IN_PROGRESS`, `IN_REVIEW` e `DONE`.
- `GET /api/boards/{boardId}/tasks/{taskId}` - Detalhes da tarefa (inclui `status`, `position` e `completed`).
- `POST /api/boards/{boardId}/tasks` - Cria uma nova tarefa, inserida automaticamente no final da área do status escolhido. **Sem `status`, o padrão é `BACKLOG`** (fim do backlog do quadro). Com `status` informado, ele é respeitado, inclusive `BACKLOG`.
- `PUT /api/boards/{boardId}/tasks/{taskId}` - Atualiza título, descrição, prioridade, data de vencimento. Vale também para tarefas do backlog, sem movê-las. Status e posição só mudam pelo `move`.
- `PATCH /api/boards/{boardId}/tasks/{taskId}/move` - Único meio de mover uma tarefa entre colunas, de uma coluna para o backlog e do backlog para uma coluna, e de reordenar dentro da mesma área. Ajusta as posições vizinhas na origem e no destino.
  - Payload: `{ "newStatus": "IN_PROGRESS", "newPosition": 0 }`. `newStatus` pode ser `BACKLOG`; se omitido, mantém a área atual.
  - `newPosition` é obrigatório e `>= 0`, inclusive ao mover de ou para `BACKLOG`; sem ele, a resposta é `400` com `fieldErrors.newPosition`.
  - Posição acima do tamanho da área de destino não é erro: é ajustada para o final. Só posição nula ou negativa gera `400`.
- `DELETE /api/boards/{boardId}/tasks/{taskId}` - Soft delete da tarefa e recálculo das posições subsequentes na mesma área (coluna ou backlog).

### 4.3. Endpoint legado (`/api/tasks`)
Mantido, com os mesmos contratos (`TaskDTO`: `id`, `title`, `description`, `completed`, datas), mas sem tarefas soltas:
- `POST /api/tasks` cria a tarefa no **backlog do quadro padrão** do usuário (o quadro ativo mais antigo). Se o usuário não tiver nenhum quadro ativo, o sistema recria "Meu Primeiro Quadro" antes de criar a tarefa.
- `GET /api/tasks` lista só as tarefas ativas dos quadros ativos do próprio usuário.
- `GET`, `PUT`, `DELETE` e `PATCH .../toggle` em `/api/tasks/{id}` valem só para tarefas dos quadros do próprio usuário. Tarefa de outro usuário, inexistente ou excluída responde `404`.
- A exclusão continua sendo lógica e fecha a lacuna de posições.
- `completed` é sempre derivado do status (`true` somente em `DONE`). `POST` e `PUT` ignoram o `completed` recebido.
- `PATCH .../toggle`: se a tarefa não está em `DONE`, move para o fim de `DONE`; se está em `DONE`, move para o fim de `TO_DO`. As posições continuam densas na origem e no destino.

---

## 5. Próximos Passos (Skills Sequence)
1. **`to-tickets`**: Transformar esta especificação revisada em uma lista de tickets atômicos e sequenciais.
2. **`tdd`**: Executar o ciclo Red-Green-Refactor para cada ticket.
3. **`code-review`**: Validar o código implementado contra este SPEC e os padrões do projeto.
