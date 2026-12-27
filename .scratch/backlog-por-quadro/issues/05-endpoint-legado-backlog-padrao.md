# 05: Endpoint legado com backlog do quadro padrão

**What to build:**
O endpoint legado `/api/tasks` continua funcionando, mas cria tarefas no backlog do quadro padrão do usuário e só acessa tarefas dos quadros do próprio usuário.

**Blocked by:** 01

**Status:** ready-for-agent

- [ ] Criar tarefa por `/api/tasks` a coloca no backlog do quadro ativo mais antigo do usuário.
- [ ] Sem nenhum quadro ativo, a criação recria "Meu Primeiro Quadro" antes de criar a tarefa.
- [ ] Listagem por `/api/tasks` retorna somente tarefas dos quadros ativos do próprio usuário.
- [ ] Consulta, edição, exclusão e alternância de conclusão de tarefa de outro usuário, ou inexistente, retornam `404`.
- [ ] Tarefas de onboarding continuam sendo criadas em `TO_DO`.
- [ ] Testes de integração cobrem o isolamento entre dois usuários e a recriação do quadro padrão.
