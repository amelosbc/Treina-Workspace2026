# SPEC: Backlog por Quadro

Status: ready-for-agent
Decisão de referência: ADR-0004 (a registrar antes da implementação, ver "Further Notes")
Termos: ver [GLOSSARY.md](../../GLOSSARY.md) — `Backlog`, `Backlog do quadro`, `Quadro padrão`, `Task`, `TaskStatus`.

## Problem Statement

Hoje o usuário só consegue organizar tarefas em quatro colunas de execução (`TO_DO`, `IN_PROGRESS`, `IN_REVIEW`, `DONE`). Não há uma área para registrar o que ainda não foi priorizado nem iniciado. Ao mesmo tempo, o endpoint legado `/api/tasks` permite criar tarefas que não pertencem a nenhum quadro, então elas não aparecem em nenhum projeto e ficam misturadas entre quadros.

O usuário quer tratar cada quadro como um projeto com a sua própria área de backlog, onde as tarefas ficam planejadas e ordenadas até serem levadas para o kanban. Ao mesmo tempo, toda tarefa precisa pertencer a um quadro, para que o isolamento entre usuários e a organização por projeto continuem simples.

## Solution

Cada quadro passa a ter um backlog. As tarefas do backlog têm status `BACKLOG`, uma ordem própria e aparecem em um campo separado da visão do quadro, fora das quatro colunas do kanban. Uma tarefa criada sem status entra no backlog. Para começar a executá-la, o usuário a move do backlog para uma coluna, e pode devolvê-la ao backlog pelo mesmo mecanismo de movimentação.

Toda tarefa pertence a exatamente um quadro. O endpoint legado `/api/tasks` continua existindo, mas passa a criar tarefas no quadro padrão do usuário, e a listar, editar e excluir apenas tarefas dos quadros do próprio usuário.

## User Stories

1. Como usuário, quero ter um backlog em cada quadro, para registrar tarefas que ainda não foram priorizadas nesse projeto.
2. Como usuário, quero que o backlog de um quadro seja separado do backlog de outro quadro, para que cada projeto tenha suas próprias pendências.
3. Como usuário, quero criar uma tarefa sem informar o status e vê-la entrar no backlog do quadro, para que eu possa registrar uma ideia sem decidir onde ela entra no kanban.
4. Como usuário, quero criar uma tarefa informando explicitamente o status `TO_DO`, `IN_PROGRESS`, `IN_REVIEW` ou `DONE`, para que eu possa colocá-la direto no kanban quando já souber em que fase ela está.
5. Como usuário, quero criar uma tarefa informando explicitamente o status `BACKLOG`, para que a intenção fique clara mesmo quando o padrão mudar.
6. Como usuário, quero que as tarefas do backlog tenham uma ordem própria, para priorizar o que vem primeiro.
7. Como usuário, quero que uma tarefa nova no backlog entre no final da ordem do backlog, para que as tarefas já priorizadas não sejam deslocadas.
8. Como usuário, quero mover uma tarefa do backlog para uma coluna do kanban informando a posição desejada, para começar a executá-la no momento certo.
9. Como usuário, quero mover uma tarefa de uma coluna do kanban de volta para o backlog, para adiar ou repriorizar uma tarefa sem perdê-la.
10. Como usuário, quero que, ao tirar uma tarefa do backlog, as demais tarefas do backlog sejam reordenadas para não ficar lacuna, para que a ordem continue contínua.
11. Como usuário, quero que, ao mover uma tarefa para uma coluna, a ordem da coluna de destino seja ajustada, para que o kanban não tenha lacunas nem duplicidades de posição.
12. Como usuário, quero que o backlog apareça como um campo separado na visão do quadro, para que eu veja as duas áreas sem que o kanban mude de formato.
13. Como usuário, quero que a visão do quadro continue mostrando exatamente as quatro colunas do kanban, para que a organização de execução não seja confundida com o planejamento.
14. Como usuário, quero que as tarefas do backlog venham ordenadas pela posição, para que eu leia a prioridade de cima para baixo.
15. Como usuário, quero filtrar as tarefas de um quadro por status `BACKLOG`, para listar só o que ainda está planejado.
16. Como usuário, quero filtrar as tarefas de um quadro por prioridade, incluindo tarefas do backlog, para encontrar o que é urgente em qualquer área.
17. Como usuário, quero que as tarefas do backlog possam ser editadas (título, descrição, prioridade, data de vencimento) sem precisar movê-las, para refinar o planejamento.
18. Como usuário, quero excluir uma tarefa do backlog, para remover o que deixou de fazer sentido.
19. Como usuário, quero que, ao excluir uma tarefa do backlog, as demais sejam reordenadas, para que a ordem continue contínua.
20. Como usuário, quero que um quadro com tarefas no backlog seja tratado como um quadro com tarefas ativas na exclusão, para não perder planejamento sem confirmação.
21. Como usuário, quero que a exclusão em cascata de um quadro também exclua as tarefas do seu backlog, para que nenhuma tarefa fique órfã.
22. Como usuário, quero que o status `completed` de uma tarefa seja verdadeiro somente quando ela estiver em `DONE`, para que a marcação de conclusão continue coerente com o kanban.
23. Como usuário, quero que uma tarefa no backlog tenha `completed` falso, para que ela nunca apareça como concluída enquanto não foi iniciada.
24. Como usuário, quero criar tarefas pelo endpoint legado `/api/tasks` e encontrá-las no backlog do meu quadro padrão, para que o endpoint antigo continue funcionando sem criar tarefas soltas.
25. Como usuário, quero que o quadro padrão seja o meu quadro ativo mais antigo, para que as tarefas legadas caiam sempre no mesmo lugar.
26. Como usuário, quero que, se eu não tiver nenhum quadro ativo, o sistema recrie o "Meu Primeiro Quadro" ao criar uma tarefa pelo endpoint legado, para que a criação não falhe por causa de um estado que eu não controlo.
27. Como usuário, quero listar pelo endpoint legado apenas as tarefas dos meus quadros, para não ver tarefas de outros usuários.
28. Como usuário, quero que, ao consultar, editar, marcar ou excluir uma tarefa pelo endpoint legado que não é minha, a API responda como se ela não existisse, para não revelar dados de outro usuário.
29. Como usuário, quero que a API recuse uma tarefa criada sem quadro, para que o modelo nunca tenha tarefas soltas.
30. Como usuário, quero que o onboarding continue criando as três tarefas de boas-vindas nas colunas do kanban (`TO_DO`, `IN_PROGRESS` e `DONE`, uma em cada), e não no backlog, para que eu as veja no kanban logo no primeiro acesso.
31. Como usuário, quero que o backlog continue funcionando depois de reiniciar a aplicação, para que o planejamento não se perca.
32. Como usuário, quero que a API informe um erro claro quando eu tentar mover uma tarefa para uma posição inválida na área de destino, para que eu entenda o que corrigir. (Nota: posição acima do tamanho da área é ajustada ao fim e não é erro; só posição nula ou negativa gera 400.)
33. Como usuário, quero que a documentação da API (Swagger) mostre o status `BACKLOG` como valor aceito, para que eu não precise adivinhar os valores válidos.
34. Como usuário, quero que o Postman e o guia de testes reflitam o backlog, para que eu consiga testar a funcionalidade sem depender de conhecimento interno.
35. Como desenvolvedor, quero que o schema do banco seja alterado por uma migração versionada, para que bancos já existentes recebam a mudança sem intervenção manual.

## Implementation Decisions

**Modelo**
- Acrescentar `BACKLOG` ao conjunto de status de tarefa. O status fica fora das quatro colunas do kanban.
- Toda tarefa tem quadro obrigatório. O vínculo com o quadro deixa de aceitar ausência.
- O dono da tarefa continua sendo o dono do quadro. Não há campo de usuário na tarefa.
- O campo `completed` continua derivado: verdadeiro apenas quando o status for `DONE`. Tarefas em `BACKLOG` têm `completed` falso.

**Posição**
- Cada quadro mantém um conjunto de posições para o backlog, independente das colunas.
- O algoritmo de posição densa do ADR-0002 aplica-se ao backlog exatamente como às colunas: inserção no final, deslocamento ao remover ou mover, e reordenação na mesma transação.

**Movimentação**
- O endpoint de movimentação existente é o único meio de mover uma tarefa entre backlog e colunas, e também entre colunas.
- Mover para `BACKLOG` exige posição no backlog. Mover de `BACKLOG` exige posição na coluna de destino.
- Mover entre quadros não é suportado nesta especificação.

**Criação**
- Quando o status não for informado na criação de tarefa em um quadro, o padrão é `BACKLOG`.
- Quando o status for informado, ele é respeitado, inclusive `BACKLOG`.
- As tarefas de onboarding são criadas com status explícito, uma em `TO_DO`, uma em `IN_PROGRESS` e uma em `DONE`, cada uma na posição 0, e nenhuma no backlog.

**Visão do quadro**
- A resposta de visão do quadro mantém o mapa das quatro colunas, sem alteração de formato.
- Acrescenta-se um campo separado `backlog`, com a lista de tarefas do backlog ordenada pela posição.

**Filtros**
- A listagem de tarefas de um quadro aceita o status `BACKLOG` como filtro, e continua aceitando os filtros de prioridade já existentes.

**Endpoint legado `/api/tasks`**
- Permanece exposto, com os mesmos contratos de entrada e saída, salvo o que segue.
- Criação: a tarefa é criada no backlog do quadro padrão do usuário.
- Quadro padrão: o quadro ativo mais antigo do usuário. Se não houver nenhum, o sistema recria "Meu Primeiro Quadro" antes de criar a tarefa, reaproveitando a regra de onboarding.
- Listagem: restrita às tarefas dos quadros ativos do próprio usuário.
- Consulta, edição, exclusão e alternância de conclusão: restritas às tarefas dos quadros do próprio usuário. Tarefa de outro usuário, ou inexistente, responde `404`.
- Exclusão continua sendo exclusão lógica.

**Exclusão de quadro**
- Tarefas ativas, inclusive as do backlog, contam como tarefas ativas para a regra de exclusão com confirmação.
- A exclusão em cascata exclui também as tarefas do backlog.

**Migração de schema**
- Nova migração versionada que: (1) recria a restrição de valores permitidos para o status, incluindo `BACKLOG`; (2) torna o vínculo de quadro obrigatório.
- Antes de tornar o vínculo obrigatório, a migração precisa tratar tarefas sem quadro eventualmente existentes. Como não há dados de produção, a decisão é falhar a migração com mensagem clara se existir alguma, em vez de atribuir quadros automaticamente.

**Contrato da API**
- Documentação OpenAPI passa a listar `BACKLOG` nos valores de status.
- Respostas de erro seguem o padrão já existente no projeto.

## Testing Decisions

**O que faz um bom teste aqui**
- Testar comportamento observável pela API: código de resposta, corpo, ordem e posições devolvidas, e estado persistido visto pelo próprio endpoint.
- Não testar detalhes internos, como nomes de métodos de repositório ou ordem de chamadas internas.

**Seam principal**
- Os testes de integração pela API REST (MockMvc, com o header de autenticação de desenvolvimento) são o seam principal. Cobrem criação, visão do quadro, movimentação, edição, exclusão e o endpoint legado.
- O cálculo de posições é testado também no nível de serviço, nos casos de movimentação que já existem, porque é onde a regra é mais densa.
- Seams novos: nenhum. Se a regra de posição do backlog precisar de um teste mais isolado, ela deve ser exposta pelo mesmo serviço de movimentação já existente, sem criar um componente novo.

**Módulos testados**
- Movimentação e reordenação (cobre backlog e colunas).
- Criação de tarefa (padrão `BACKLOG` e status explícito).
- Visão do quadro (campo `backlog` separado e colunas inalteradas).
- Filtros de listagem por status `BACKLOG`.
- Endpoint legado (criação no quadro padrão, recriação do quadro padrão, isolamento por usuário, resposta `404` para tarefa de outro usuário).
- Exclusão de quadro (contagem de tarefas do backlog e cascata).
- Migração V2 (aplicação em banco limpo e rejeição quando houver tarefa sem quadro).
- Documentação OpenAPI (presença do valor `BACKLOG`).

**Casos de teste mínimos**
- Criar tarefa sem status e ela entrar em `BACKLOG` na última posição.
- Mover do backlog para coluna no meio, e verificar deslocamento nas duas áreas.
- Mover de coluna para backlog e verificar reordenação da coluna de origem.
- Excluir tarefa do backlog e verificar fechamento de lacuna.
- Exclusão de quadro com tarefas só no backlog retorna conflito sem `cascade`.
- Exclusão em cascata remove tarefas do backlog.
- `completed` falso para `BACKLOG` e verdadeiro para `DONE`.
- Endpoint legado sem quadro ativo cria o quadro padrão antes da tarefa.
- Usuário A não lista nem altera tarefa do usuário B pelo endpoint legado.

**Prior art no projeto**
- Testes de movimentação entre colunas e na mesma coluna em `TaskServiceMoveTest` e `BoardTaskMoveIntegrationTest`.
- Testes de edição e exclusão com fechamento de lacuna em `BoardTaskUpdateDeleteIntegrationTest`.
- Testes de exclusão híbrida de quadro em `BoardControllerTest`.
- Testes de autenticação de desenvolvimento em `SecurityMockAuthIntegrationTest`.
- Testes de integração usam o perfil `test` com banco em memória, aplicando as migrações do Flyway.

## Out of Scope

- Mover tarefas entre quadros, inclusive do backlog de um quadro para o backlog de outro.
- Caixa de entrada global do usuário, ou qualquer tarefa sem quadro.
- Remoção do endpoint legado `/api/tasks`. Ele continua, com as restrições descritas.
- Validação do JWT do Clerk e restrição do mock ao perfil `dev` (ticket 07).
- Interface gráfica do frontend. Esta spec define apenas o contrato da API.
- Limites de tamanho do backlog, filas de prioridade automáticas e recorrência de tarefas.

## Further Notes

- **Decisão a registrar:** o ADR-0004 deve registrar a escolha do backlog como status dentro de cada quadro, em vez de quadro especial por usuário ou caixa de entrada global, com as alternativas consideradas e o motivo da escolha.
- **Documentos a atualizar na implementação:** SPEC §3 (modelo) e §4.1 (visão do quadro), ADR-0002 (posição densa passa a valer também para o backlog), DESIGN (migração V2 e regra de vínculo obrigatório), e o guia `docs/TESTING.md` com exemplos de backlog. O GLOSSARY já foi atualizado com os termos desta decisão.
- **Risco principal:** a migração que torna o vínculo obrigatório. Em qualquer banco que ainda tenha tarefas do endpoint legado sem quadro, ela falha de propósito. Antes de aplicar em um ambiente com dados, é preciso decidir o que fazer com essas tarefas.
- **Ordem sugerida de entrega:** migração e enum primeiro; depois movimentação com backlog; depois visão do quadro e filtros; por último o endpoint legado, que depende das regras de quadro padrão.
