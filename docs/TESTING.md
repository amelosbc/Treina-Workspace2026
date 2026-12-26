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
mvn spring-boot:run
```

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
   3. **Limpeza**: tenta excluir o quadro com tarefa ativa (espera `409`) e depois exclui em cascata (espera `204`).
   4. **Legado /api/tasks**: somente leitura, não usar em produção.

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

# Mover tarefa 4 para IN_PROGRESS na posição 0
curl -H "$H" -H 'Content-Type: application/json' -X PATCH \
  -d '{"newStatus":"IN_PROGRESS","newPosition":0}' \
  $U/api/boards/2/tasks/4/move

# Excluir quadro com tarefas ativas (retorna 409)
curl -H "$H" -X DELETE $U/api/boards/2

# Excluir quadro em cascata (retorna 204)
curl -H "$H" -X DELETE "$U/api/boards/2?cascade=true"
```

**Respostas esperadas:**

| Situação | Código |
|---|---|
| Sucesso de leitura ou atualização | `200` |
| Criação | `201` |
| Exclusão concluída | `204` |
| Quadro com tarefas ativas, sem `cascade=true` | `409` |
| Recurso não encontrado ou excluído | `404` |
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

**Mudanças futuras de schema:** nunca altere uma migração que já foi aplicada. Crie um novo arquivo na pasta de migrações, como `V2__descricao.sql`, com a alteração.

## 8. Testes automatizados

```bash
mvn test
```

Os testes usam o perfil `test`, com H2 em memória (`jdbc:h2:mem:testdb`). Eles não tocam em `data/taskdb`. O schema é criado pelas mesmas migrações do Flyway, então os testes também validam as migrações.

Estado atual: **78 testes**, todos passando.

## 9. Limitações conhecidas

- **Autenticação:** só o mock está implementado. A validação do JWT do Clerk está pendente (ticket 07).
- **Endpoints legados `/api/tasks`:** não respeitam soft delete nem isolamento por usuário. Decisão registrada no ticket 07.
- **Rota inexistente com o header `X-Mock-User`:** retorna `500` em vez de `404`.
