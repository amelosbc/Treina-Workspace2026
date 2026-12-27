# Dívida técnica

Fonte única das dívidas técnicas do projeto. Cada dívida é um ticket em `issues/`, no mesmo formato dos demais tickets do `.scratch`. Este índice é a visão de uma tela para decidir a ordem.

## Bloqueiam a publicação (tickets de outra feature)

| Ticket | Assunto |
|---|---|
| [kanban/07](../kanban/issues/07-clerk-jwt-validation-backlog.md) | Validação real do JWT do Clerk, e decisão sobre o `/api/tasks` legado |
| [kanban/08](../kanban/issues/08-ambiente-de-producao-backlog.md) | Ambiente de produção real (perfil `prod`, banco, CORS, 404, mensagens de erro) |
| [dívida 28](issues/28-h2-auto-server-em-todos-os-perfis.md) | AUTO_SERVER do H2 e credencial vazia em todos os perfis |
| [dívida 30](issues/30-spring-boot-desatualizado.md) | Spring Boot 3.4.1 sem atualização |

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
| [15](issues/15-readme-do-projeto.md) | README.md do projeto | documentação | pequeno | Antes de compartilhar o repositório |
| [16](issues/16-ci-github-actions.md) | Integração contínua (GitHub Actions) | qualidade | médio | Antes do primeiro PR ou da publicação |
| [17](issues/17-archunit-regras-de-camadas.md) | Testes de arquitetura (ArchUnit) | qualidade | médio | Ao pagar as dívidas 06, 07 e 08 |
| [18](issues/18-jacoco-e-analise-estatica.md) | Cobertura (JaCoCo) e análise estática | qualidade | médio | Depois da CI (dívida 16) |
| [19](issues/19-rastreabilidade-spec-teste.md) | Rastreabilidade das user stories para os testes | documentação | pequeno | Antes de uma nova fase |
| [20](issues/20-definition-of-done-e-template-de-pr.md) | Definition of done e template de PR | documentação | pequeno | Antes do primeiro PR |
| [21](issues/21-fluxo-de-branches-e-pr.md) | Fluxo de branches e PR com proteção do main | qualidade | pequeno | Quando o remoto passar a ser usado de verdade |
| [22](issues/22-espelhamento-manual-entre-repositorios.md) | Espelhamento manual entre o repositório do projeto e o do workspace | qualidade | médio | Ao desmembrar o projeto em repositório próprio |
| [23](issues/23-padronizar-status-dos-tickets.md) | Padronizar a linha Status dos tickets | documentação | pequeno | Na próxima revisão de documentação |
| [24](issues/24-concorrencia-na-posicao-densa.md) | Posição densa sem proteção contra concorrência | qualidade | médio | Antes de uso multiusuário real |
| [25](issues/25-taskdto-legado-sem-limites-de-tamanho.md) | TaskDTO legado sem limites de tamanho | qualidade | pequeno | Antes de publicar |
| [26](issues/26-handler-global-com-lacunas.md) | Handler global: 405, 415, parâmetro ausente, vazamento e falta de log | bloqueia-publicação | médio | Antes de publicar (ampliação do kanban/08) |
| [27](issues/27-x-mock-user-e-jit-sem-protecao.md) | X-Mock-User sem validação e corrida na criação JIT de usuário | qualidade | pequeno | Antes do ticket 07 reaproveitar o UserService |
| [28](issues/28-h2-auto-server-em-todos-os-perfis.md) | AUTO_SERVER do H2 e credencial vazia em todos os perfis | bloqueia-publicação | pequeno | Junto com o perfil prod (kanban/08) |
| [29](issues/29-node-modules-versionado-por-engano.md) | node_modules e package.json versionados sem uso | qualidade | pequeno | Na próxima limpeza do repositório |
| [30](issues/30-spring-boot-desatualizado.md) | Spring Boot 3.4.1 sem atualização | bloqueia-publicação | médio | Antes de publicar |
| [31](issues/31-indice-boards-user-id.md) | Índice ausente em boards(user_id) | qualidade | pequeno | Ao escolher o banco de produção (kanban/08) |
| [32](issues/32-testes-frageis-e-de-pouco-valor.md) | Testes frágeis ou de pouco valor | qualidade | pequeno | Ao mexer no TaskService |
| [33](issues/33-limpeza-de-codigo-morto-e-redundancias.md) | Código morto e redundâncias | qualidade | pequeno | Ao mexer nas classes citadas |
| [34](issues/34-taskservice-com-mais-de-uma-responsabilidade.md) | TaskService acumula quatro responsabilidades | qualidade | médio | Ao mexer no TaskService para a próxima feature |
| [35](issues/35-onboarding-diverge-da-spec-do-backlog.md) | Spec do backlog diz que o onboarding cria em TO_DO, o código cria em três colunas | documentação | pequeno | Antes de uma nova fase |
| [36](issues/36-documentos-desatualizados-em-relacao-ao-codigo.md) | DESIGN, ADRs e tickets descrevem o que não existe ou mudou | documentação | médio | Na próxima revisão de documentação |
| [37](issues/37-swagger-anuncia-esquema-bearer-inexistente.md) | Swagger anuncia um esquema Bearer que a API ignora | qualidade | pequeno | Junto com o ticket 07 |
| [38](issues/38-contratos-menores-de-api.md) | Ordem de GET /api/boards e 401 sem corpo | melhoria | pequeno | Na próxima fase de API |
| [39](issues/39-sustentacao-das-stories-e-dos-criterios-de-ticket.md) | Stories sem teste pleno e critérios de ticket sem sustentação | documentação | pequeno | Junto com a rastreabilidade (dívida 19) |
| [40](issues/40-migracao-v2-recuperacao-e-teste-fraco.md) | V2: falha no meio deixa o schema parcial, e o teste engole SQLException | qualidade | pequeno | Junto com a dívida 01 |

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

- Dívidas 25, 26 e 35 (limites do `TaskDTO` legado, handler global e onboarding na spec): resolvidas em 27/12/2026, com testes. Os tickets continuam em `issues/` com `Status: done`.

- Ticket 06 do kanban, critério 4 (tarefas excluídas fora das buscas): resolvido pelo ticket 05 do backlog. O endpoint legado agora filtra `deleted_at`.
- Mock de autenticação no perfil `default` e console do H2 em todos os perfis: resolvidos em 27/12/2026 (restrição ao perfil `dev`).
- Camada de aplicação importando `ResourceNotFoundException` da infraestrutura: resolvido, a classe foi movida para `domain/`.
