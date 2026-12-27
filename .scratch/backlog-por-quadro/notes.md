# Notas da execução autônoma (backlog por quadro)

Registro das decisões tomadas sem você presente. Integração em `feat/backlog-por-quadro`.
**Nada foi enviado ao remoto** (sem push, sem PR). A branch está local e pronta para revisão.

## Resultado
- Tickets 01 a 06 concluídos e mergeados. Suíte completa passa (114 testes, 0 falhas).
- `/code-review` rodou sobre `c8e9511..HEAD` (eixos Standards e Spec); os achados corrigíveis foram resolvidos num único commit de correção.
- Worktrees dos implementadores removidos.

## Decisões tomadas
- **V2 como migração Java** (não `.sql`): a CHECK de status da V1 não tem nome estável no H2; a V2 a localiza pelo catálogo e falha com mensagem clara se houver tarefa sem quadro. `DESIGN.md` §4.3 documenta a exceção.
- **`completed` exposto** em `TaskDetailResponseDTO` (adição ao contrato da API), para tornar observável "BACKLOG tem `completed` falso".
- **`completed` sempre derivado do status**, inclusive no `/api/tasks` legado. `POST` e `PUT` legados ignoram o valor recebido. O `toggle` legado move a tarefa para o fim de `DONE`, ou para o fim de `TO_DO` se já estava em `DONE`. Isso muda a semântica antiga do toggle.
- **Posição acima do tamanho da área é ajustada ao fim** (clamping), e só posição nula ou negativa gera 400. Contradiz a letra da story 32, mas segue o ADR-0002 e a SPEC; registrado na spec e na SPEC §4.2.

## Dívidas técnicas
Consolidadas em [`.scratch/divida-tecnica/INDEX.md`](../divida-tecnica/INDEX.md). Não repetir a lista aqui.

## Pendências para você
1. Revisar e confirmar as decisões acima (principalmente a mudança de semântica do `toggle` legado).
2. Push da branch e abertura de PR, quando quiser.
3. Rodar a API local e testar o fluxo do backlog pelo Postman.
4. Rodar o `/code-review` completo (planejado por você).
