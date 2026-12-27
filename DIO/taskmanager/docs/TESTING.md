# Guia de Testes e Ambiente Local — TaskManager API

Este guia mostra como subir a API localmente, autenticar em modo de desenvolvimento e testar os endpoints pelo Swagger, pelo Postman ou pelo `curl`. A arquitetura e as decisões técnicas estão em [DESIGN.md](../DESIGN.md).

> **Aviso:** a autenticação deste guia é o mock de desenvolvimento (`X-Mock-User`). Ele vale só no perfil `dev` e não é adequado para produção. Veja [ADR-0003](adr/0003-auth-simplificada-ate-producao.md).

---

## 1. Pré-requisitos

- Java 21
- Maven 3.9+

## 2. Subir a API

Na raiz do projeto:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

O perfil **`dev` é obrigatório** para uso local: é ele que ativa o mock `X-Mock-User` e o console do H2. Sem o perfil, a API sobe protegida e responde `401` a tudo, porque o mock não existe fora de `dev` e `test`.

A API sobe em **`http://localhost:8080`**.

Ao iniciar, a aplicação:
- cria o banco H2 em arquivo em `./data/taskdb`, se ele não existir;
- aplica as migrações do Flyway (`src/main/resources/db/migration/`), que criam o schema;
- confere, com `ddl-auto=validate`, se o schema bate com as entidades.

Se o log mostrar erros de DDL ou de validação, veja a seção 7.

**Atenção:** `http://localhost:8080/` retorna 401. Não há página na raiz. Use os endpoints abaixo.

## 3. Autenticação de desenvolvimento

Todos os endpoints `/api/**` exigem o header:

```
X-Mock-User: <seu_id>
```

Exemplo: `X-Mock-User: asmelo`. Sem o header, a resposta é `401`.

Na primeira requisição de um usuário novo, a aplicação cria automaticamente o usuário local, o quadro **"Meu Primeiro Quadro"** e três tarefas de boas-vindas (onboarding).

## 4. Testar pelo Swagger UI

1. Abra **`http://localhost:8080/swagger-ui/index.html`**.
2. Clique em **Authorize**.
3. Preencha o campo `DevMockUser` com seu id, por exemplo `asmelo`.
4. Teste os endpoints diretamente pela interface.

## 5. Testar pelo Postman

1. Importe o arquivo [docs/postman/TaskManager.postman_collection.json](postman/TaskManager.postman_collection.json).
2. Confira as variáveis da collection:
   - `baseUrl`: `http://localhost:8080`
   - `mockUser`: o id usado no header `X-Mock-User`
3. Execute as pastas **nesta ordem**:
   1. **Boards**: cria o quadro e salva `boardId`.
   2. **Tasks**: cria as tarefas, salva `taskId` e testa mover, editar e excluir.
   3. **Backlog**: cria tarefas no backlog (sem status e com `BACKLOG` explícito), vê o campo `backlog` do quadro, filtra por `BACKLOG`, move do backlog para `TO_DO` e de volta, testa o `400` sem posição e cria uma tarefa pelo endpoint legado. Salva `backlogTaskId`.
   4. **Limpeza**: tenta excluir o quadro com tarefa ativa (espera `409`) e depois exclui em cascata (espera `204`).
   5. **Legado /api/tasks**: listagem das tarefas dos seus quadros (o endpoint legado é mantido, mas cria no backlog do quadro padrão).

A pasta **Limpeza** precisa ser a última. Antes dela, o quadro ainda tem tarefas ativas, então o `409` acontece.

## 6. Exemplos com `curl`

Os exemplos assumem `H='X-Mock-User: asmelo'` e `U=http://localhost:8080`.

```bash
H='X-Mock-User: asmelo'
U=http://localhost:8080

# Listar quadros
curl -H "$H" $U/api/boards

# Criar quadro
curl -H "$H" -H 'Content-Type: application/json' \
  -d '{"name":"Estudos DIO","description":"Quadro de estudos"}' \
  $U/api/boards

# Criar tarefa no quadro 2 (substitua pelo id retornado)
curl -H "$H" -H 'Content-Type: application/json' \
  -d '{"title":"Estudar Spring","status":"TO_DO","priority":"HIGH"}' \
  $U/api/boards/2/tasks

# Criar tarefa sem status: entra no fim do backlog do quadro 2
curl -H "$H" -H 'Content-Type: application/json' \
  -d '{"title":"Ideia ainda não priorizada"}' \
  $U/api/boards/2/tasks

# Mover tarefa 4 para IN_PROGRESS na posição 0
curl -H "$H" -H 'Content-Type: application/json' -X PATCH \
  -d '{"newStatus":"IN_PROGRESS","newPosition":0}' \
  $U/api/boards/2/tasks/4/move

# Excluir quadro com tarefas ativas (retorna 409)
curl -H "$H" -X DELETE $U/api/boards/2

# Excluir quadro em cascata (retorna 204)
curl -H "$H" -X DELETE "$U/api/boards/2?cascade=true"
```

### 6.1. Backlog: criação, visão, filtro e movimentação

Cada quadro tem um backlog (status `BACKLOG`) separado das quatro colunas. Os exemplos usam o quadro `2` e as tarefas `10` e `11`; substitua pelos ids que a API devolver.

**Criar no backlog.** Sem `status`, o padrão é `BACKLOG`; informar `"status":"BACKLOG"` tem o mesmo efeito. A tarefa entra na última posição do backlog (posições `0, 1, 2...`) e `completed` é `false`:

```bash
curl -H "$H" -H 'Content-Type: application/json' \
  -d '{"title":"Ideia A","priority":"HIGH"}' $U/api/boards/2/tasks
curl -H "$H" -H 'Content-Type: application/json' \
  -d '{"title":"Ideia B","status":"BACKLOG"}' $U/api/boards/2/tasks
```

Resposta (`201`) da primeira, abreviada:

```json
{ "id": 10, "boardId": 2, "title": "Ideia A", "status": "BACKLOG", "priority": "HIGH",
  "position": 0, "completed": false, "dueDate": null }
```

A segunda volta com `"id": 11` e `"position": 1`. Para criar direto no kanban, informe `TO_DO`, `IN_PROGRESS`, `IN_REVIEW` ou `DONE`.

**Visão do quadro.** O backlog vem em um campo próprio, e `columns` continua com só as quatro colunas:

```bash
curl -H "$H" $U/api/boards/2
```

```json
{ "boardId": 2, "boardName": "Estudos DIO", "boardDescription": "Quadro de estudos",
  "columns": { "TO_DO": [], "IN_PROGRESS": [], "IN_REVIEW": [], "DONE": [] },
  "backlog": [ { "id": 10, "status": "BACKLOG", "position": 0 }, { "id": 11, "status": "BACKLOG", "position": 1 } ] }
```

(Os itens aparecem abreviados aqui; a API devolve todos os campos da tarefa.)

**Filtrar.** `status` aceita `BACKLOG`; `priority` também vale para o backlog:

```bash
curl -H "$H" "$U/api/boards/2/tasks?status=BACKLOG"
curl -H "$H" "$U/api/boards/2/tasks?status=BACKLOG&priority=HIGH"
```

**Mover do backlog para uma coluna** (posição `0` de `TO_DO`). O backlog fecha a lacuna e a coluna de destino abre espaço:

```bash
curl -H "$H" -H 'Content-Type: application/json' -X PATCH \
  -d '{"newStatus":"TO_DO","newPosition":0}' $U/api/boards/2/tasks/10/move
```

Resposta (`200`), abreviada: `{ "id": 10, "status": "TO_DO", "position": 0, "completed": false }`. A tarefa `11` passa a ocupar a posição `0` do backlog.

**Devolver ao backlog** (posição `0`):

```bash
curl -H "$H" -H 'Content-Type: application/json' -X PATCH \
  -d '{"newStatus":"BACKLOG","newPosition":0}' $U/api/boards/2/tasks/10/move
```

Posição acima do tamanho da área de destino é ajustada para o final. `newPosition` é sempre obrigatório: sem ele, mover de ou para `BACKLOG` retorna `400` com `fieldErrors.newPosition`:

```bash
curl -H "$H" -H 'Content-Type: application/json' -X PATCH \
  -d '{"newStatus":"TO_DO"}' $U/api/boards/2/tasks/10/move
```

```json
{ "status": 400, "error": "Bad Request",
  "fieldErrors": { "newPosition": "A nova posição é obrigatória" } }
```

**Editar e excluir no backlog.** `PUT .../tasks/{id}` edita título, descrição, prioridade e prazo sem mover a tarefa. `DELETE .../tasks/{id}` exclui (soft delete) e fecha a lacuna das posições do backlog.

**Excluir quadro.** Tarefas do backlog contam como ativas: um quadro só com backlog responde `409` (`BOARD_HAS_ACTIVE_TASKS`) sem `?cascade=true`, e a cascata exclui também o backlog.

**Endpoint legado.** `POST /api/tasks` cria no backlog do quadro padrão (o quadro ativo mais antigo; se não houver, recria "Meu Primeiro Quadro"). Tarefa de outro usuário responde `404`:

```bash
curl -H "$H" -H 'Content-Type: application/json' \
  -d '{"title":"Tarefa legada","description":"via /api/tasks","completed":false}' $U/api/tasks
```

No endpoint legado, `completed` enviado em `POST` e `PUT` é ignorado: ele é derivado do status (`true` só em `DONE`). `PATCH /api/tasks/{id}/toggle` move a tarefa para o fim de `DONE` (ou, se já estiver em `DONE`, para o fim de `TO_DO`).

**Respostas esperadas:**

| Situação | Código |
|---|---|
| Sucesso de leitura ou atualização | `200` |
| Corpo inválido, texto acima do limite (título 200, descrição 4000), enum inválido, id com tipo errado ou movimentação sem `newPosition` | `400` |
| Criação | `201` |
| Exclusão concluída | `204` |
| Quadro com tarefas ativas, sem `cascade=true` | `409` |
| Recurso não encontrado, excluído, ou rota inexistente | `404` |
| Método HTTP não suportado na rota | `405` |
| `Content-Type` não suportado (o corpo deve ser `application/json`) | `415` |
| Falha inesperada do servidor (mensagem fixa; o detalhe fica só no log) | `500` |
| Sem o header `X-Mock-User` | `401` |

## 7. Banco de dados local

O banco fica em `data/taskdb` e é ignorado pelo Git.

**Erro de schema ao subir** (por exemplo, `NULL not allowed for column` ou `Schema-validation`): o arquivo do banco ficou com um schema diferente do esperado. Para recriar:

1. Pare a aplicação.
2. Mova o banco para um backup, sem apagar:
   ```bash
   mkdir -p data/backup
   mv data/taskdb.mv.db data/backup/taskdb-$(date +%F).mv.db
   mv data/taskdb.trace.db data/backup/ 2>/dev/null
   ```
3. Suba a aplicação de novo. O Flyway cria o schema do zero.

**Mudanças futuras de schema:** nunca altere uma migração que já foi aplicada. Crie um novo arquivo na pasta de migrações, como `V3__descricao.sql`, com a alteração.

## 8. Testes automatizados

```bash
mvn test
```

Os testes usam o perfil `test`, com H2 em memória (`jdbc:h2:mem:testdb`). Eles não tocam em `data/taskdb`. O schema é criado pelas mesmas migrações do Flyway, então os testes também validam as migrações.

Todos os testes devem passar (a mensagem de erro de migração `V2` que aparece no log vem do teste que verifica a rejeição de tarefa sem quadro, e é esperada).

## 9. Limitações conhecidas

- **Autenticação:** só o mock está implementado. A validação do JWT do Clerk está pendente (ticket 07).
- **Endpoints legados `/api/tasks`:** respeitam soft delete e isolamento por usuário (tarefa de outro usuário responde `404`) e criam no backlog do quadro padrão. Não expõem status, prioridade nem posição; para isso, use os endpoints de quadro.
- **Migração V2:** falha de propósito se o banco tiver tarefa sem quadro (legado). Associe ou exclua essas tarefas antes de subir; ver [DESIGN.md](../DESIGN.md) §4.3.
- **Mensagens de erro:** as de `400` e `500` são fixas e não trazem detalhe técnico. Para diagnosticar um `500`, consulte o log do servidor.
