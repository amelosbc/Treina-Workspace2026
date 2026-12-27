# Dívida técnica

Fonte única das dívidas técnicas do projeto. Cada dívida é um ticket em `issues/`, no mesmo formato dos demais tickets do `.scratch`. Este índice é a visão de uma tela para decidir a ordem.

## Bloqueiam a publicação (tickets de outra feature)

| Ticket | Assunto |
|---|---|
| [kanban/07](../kanban/issues/07-clerk-jwt-validation-backlog.md) | Validação real do JWT do Clerk, e decisão sobre o `/api/tasks` legado |
| [kanban/08](../kanban/issues/08-ambiente-de-producao-backlog.md) | Ambiente de produção real (perfil `prod`, banco, CORS, 404, mensagens de erro) |

## Dívidas registradas

| # | Dívida | Categoria | Custo | Gatilho |
|---|---|---|---|---|
| [01](issues/01-migracao-v2-presa-ao-h2.md) | Migração V2 presa ao catálogo do H2 | bloqueia-publicação | médio | Ao trocar o banco (ticket 08) |
| [02](issues/02-nomes-metodos-taskrepository.md) | Nomes longos nos métodos derivados do TaskRepository | qualidade | pequeno | Ao mexer no TaskRepository |
| [03](issues/03-ordenacao-listagem-sem-filtro.md) | Listagem sem filtro ordena por status em ordem alfabética | melhoria | pequeno | Na próxima fase de API |
| [04](issues/04-onboarding-acoplado-ao-taskservice.md) | TaskService legado acoplado ao OnboardingService | qualidade | pequeno | Ao tratar o `/api/tasks` legado (ticket 07) |
| [05](issues/05-base-comum-testes-integracao.md) | Classe base para os testes de integração | qualidade | pequeno | Ao criar o próximo teste de integração |
| [06](issues/06-dtos-application-com-swagger.md) | DTOs da camada de aplicação com anotações do Swagger | qualidade | médio | Antes de uma nova fase de API |
| [07](issues/07-controllers-fora-de-infrastructure-controllers.md) | Controllers e handler fora de `infrastructure/controllers/` | documentação | pequeno | Ao mover pacotes, junto com a dívida de camadas |
| [08](issues/08-dominio-depende-do-spring-data.md) | Domínio depende do Spring Data, contra o DESIGN §1 | qualidade | médio | Antes de uma nova fase de domínio |
| [09](issues/09-guarda-dono-duplicada-taskservice.md) | Guarda de dono e payload de erro duplicados | qualidade | pequeno | Ao mexer no TaskService ou no GlobalExceptionHandler |
| [10](issues/10-openapi-requisito-de-seguranca-e-vs-ou.md) | OpenAPI exige os dois esquemas de segurança ao mesmo tempo | qualidade | pequeno | Junto com o ticket 07 |
| [11](issues/11-metodos-de-repositorio-so-usados-em-testes.md) | Métodos de repositório usados só em testes | qualidade | pequeno | Ao mexer no TaskRepository |
| [12](issues/12-ticket-01-kanban-criterio-banco-em-arquivo.md) | Critério do ticket 01 do kanban não é sustentado pelo teste | documentação | pequeno | Na próxima revisão de documentação |
| [13](issues/13-get-raiz-sem-pagina.md) | `GET /` retorna 401 e não há página inicial | melhoria | pequeno | Quando houver frontend ou na fase de produção |
| [14](issues/14-exemplos-testing-e-postman-nao-executados.md) | Exemplos do TESTING e coleção Postman nunca executados | qualidade | pequeno | Antes de usar o Postman na próxima fase |

## Como usar

1. **Registrar na hora.** Quando um review ou uma sessão achar algo que não será corrigido agora, crie o ticket naquele momento, com origem, impacto, custo e gatilho.
2. **Todo item tem gatilho.** Dívida sem gatilho vira lista eterna. Exemplos: "antes de publicar", "ao mexer no módulo X", "na próxima fase".
3. **Categorias:** `bloqueia-publicação`, `qualidade`, `documentação`, `melhoria`.
4. **Revisar no início de cada fase.** Escolha um ou dois itens baratos para pagar junto com a feature, e reavalie o gatilho dos demais.
5. **Pagar junto com a feature.** Se a fase mexe no módulo de uma dívida, resolva-a no mesmo trabalho.
6. **Não registrar o que custa menos para corrigir do que para anotar**, nem preferência pessoal.
7. **Ao concluir**, marque `Status: done` e os critérios, como nos outros tickets. Não apague o ticket: o histórico fica no Git.
8. **Não duplique.** Outros arquivos (como `notes.md`) apontam para este índice e não repetem a lista.

## Resolvidas

- Ticket 06 do kanban, critério 4 (tarefas excluídas fora das buscas): resolvido pelo ticket 05 do backlog. O endpoint legado agora filtra `deleted_at`.
- Mock de autenticação no perfil `default` e console do H2 em todos os perfis: resolvidos em 27/12/2026 (restrição ao perfil `dev`).
- Camada de aplicação importando `ResourceNotFoundException` da infraestrutura: resolvido, a classe foi movida para `domain/`.
