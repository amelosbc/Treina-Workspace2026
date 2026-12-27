# ADR-0004: Backlog como status dentro de cada Quadro

* **Status:** Aceito
* **Data:** 2026-12-26

## Contexto
Tarefas precisam poder ser registradas antes de entrarem no kanban, mas toda tarefa deve pertencer a um quadro, pois o quadro é o projeto. Decidimos que cada quadro tem sua própria área de backlog, representada pelo status `BACKLOG`, com ordem própria, separada das quatro colunas de execução. Tarefas são movidas do backlog para as colunas pelo endpoint de movimentação existente, e nunca existem sem quadro.

## Considered Options
* **Tarefas órfãs (sem quadro) como backlog global:** descartado, porque quebra a regra de que toda tarefa pertence a um quadro e torna o isolamento por projeto ambíguo.
* **Quadro especial "Backlog" por usuário:** descartado, porque duplicaria o conceito de projeto e exigiria mover tarefas entre quadros para cada projeto, o que está fora de escopo.
* **Endpoint legado `/api/tasks` mantido sem quadro:** descartado, porque permitiria criar tarefas órfãs. O endpoint continua, mas cria tarefas no backlog do quadro padrão do usuário.

## Consequências
* O backlog usa o mesmo algoritmo de posição densa do [ADR-0002](0002-dense-kanban-reordering.md), aplicado à área de backlog do quadro.
* A regra "toda tarefa tem quadro" passa a ser garantida pelo schema, por migração versionada que torna o vínculo obrigatório.
