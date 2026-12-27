# 05: Endpoint legado com backlog do quadro padrão

**What to build:**
O endpoint legado `/api/tasks` continua funcionando, mas cria tarefas no backlog do quadro padrão do usuário e só acessa tarefas dos quadros do próprio usuário.

**Blocked by:** 01

**Status:** done

- [x] Criar tarefa por `/api/tasks` a coloca no backlog do quadro ativo mais antigo do usuário.
- [x] Sem nenhum quadro ativo, a criação recria "Meu Primeiro Quadro" antes de criar a tarefa.
- [x] Listagem por `/api/tasks` retorna somente tarefas dos quadros ativos do próprio usuário.
- [x] Consulta, edição, exclusão e alternância de conclusão de tarefa de outro usuário, ou inexistente, retornam `404`.
- [x] Tarefas de onboarding continuam sendo criadas nas colunas do kanban (uma em `TO_DO`, uma em `IN_PROGRESS` e uma em `DONE`), e não no backlog. Texto corrigido em 27/12/2026: o original dizia apenas `TO_DO`, o que não correspondia ao código. Coberto por `OnboardingIntegrationTest`.
- [x] Testes de integração cobrem o isolamento entre dois usuários e a recriação do quadro padrão.
