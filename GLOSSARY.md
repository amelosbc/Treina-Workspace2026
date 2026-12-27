# GLOSSARY: TaskManager Domain Terms

Este glossário define a linguagem ubíqua (*Ubiquitous Language*) do projeto TaskManager.

---

### User (Usuário)
* **Definição:** Entidade que representa a identidade do operador no sistema.
* **Origem da Identidade:** Gerenciada externamente pelo **Clerk** (armazenado via `clerkUserId`).
* **Sincronização:** Sincronizado automaticamente (*Just-in-Time*) na primeira requisição autenticada daquele usuário.

### Board (Quadro)
* **Definição:** Contêiner de alto nível que agrupa e contextualiza um fluxo de trabalho (ex: "Estudos DIO", "Trabalho").
* **Propriedade:** Pertence a exatamente um `User`.
* **Onboarding:** Todo novo usuário recebe automaticamente um quadro inicial denominado `"Meu Primeiro Quadro"`, com três tarefas de boas-vindas, uma em cada coluna `TO_DO`, `IN_PROGRESS` e `DONE`.
* **Quadro padrão:** Quadro ativo mais antigo do usuário, usado como destino quando uma tarefa é criada pelo endpoint legado `/api/tasks`.
* **Backlog do quadro:** Área de planejamento do quadro, com as tarefas ainda não iniciadas. Cada quadro tem o seu próprio backlog. Ver `Backlog`.

### Backlog (Backlog do Quadro)
* **Definição:** Área de planejamento de um `Board`, onde ficam as tarefas ainda não iniciadas. Cada quadro tem o seu próprio backlog.
* **Ordem:** As tarefas do backlog têm ordem própria, com o mesmo critério de `Column Position`.
* **Relação com o Kanban:** O backlog não é uma das colunas do kanban. Ele é exibido à parte, e a tarefa passa do backlog para uma coluna por movimentação.
* **Ponto de entrada:** Uma tarefa criada sem status informado entra no backlog.

### Task (Tarefa / Cartão)
* **Definição:** A menor unidade de trabalho gerenciável no sistema.
* **Pertencimento:** Pertence a exatamente um `Board`. Não existe tarefa sem quadro. O dono da tarefa é o dono do quadro.
* **Estado de planejamento:** Enquanto estiver no `Backlog` do quadro, a tarefa tem status `BACKLOG`. Ao sair do backlog, passa para uma coluna do kanban.
* **Atributos:** Possui Título, Descrição em Markdown, Prioridade, Status, Data Limite (`dueDate`) e Posição.

### TaskStatus (Status do Kanban)
* **Definição:** O estágio atual da tarefa dentro do fluxo de trabalho.
* **Valores Permitidos:**
  - `BACKLOG`: Planejada no backlog do quadro, ainda não iniciada. Não é uma coluna do kanban.
  - `TO_DO`: Tarefa selecionada para execução, ainda não iniciada.
  - `IN_PROGRESS`: Em execução ativa.
  - `IN_REVIEW`: Concluída aguardando revisão ou validação.
  - `DONE`: Finalizada com sucesso.

### TaskPriority (Prioridade da Tarefa)
* **Definição:** Nível de urgência e importância para execução.
* **Valores:** `LOW` (Baixa), `MEDIUM` (Média - padrão), `HIGH` (Alta), `URGENT` (Urgente).

### Column Position (Posição na Coluna)
* **Definição:** Índice inteiro sequencial (`0, 1, 2...`) que determina a ordem visual de exibição das tarefas dentro de uma mesma coluna de status.
* **Shift (Deslocamento):** Ao mover uma tarefa para uma posição existente, as tarefas subsequentes são deslocadas para acomodar o novo item.

### Soft Delete (Exclusão Lógica)
* **Definição:** Remoção lógica do registro através do preenchimento do campo `deletedAt`. O registro permanece no banco para integridade e histórico, mas é ignorado em todas as consultas da API.
* **Salvaguarda Hierárquica em `Board`:** Um quadro com tarefas ativas bloqueia a exclusão padrão (`409 Conflict` / `BOARD_HAS_ACTIVE_TASKS`), exigindo que o cliente esvazie o quadro ou confirme explicitamente a exclusão em cascata via `?cascade=true`.
