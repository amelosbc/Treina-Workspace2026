# Notas da execução autônoma (backlog por quadro)

Registro de decisões tomadas sem você presente, para revisão posterior.
Integração em `feat/backlog-por-quadro`. Nada foi enviado ao remoto (sem push, sem PR).

## Decisões
- **V2 como migração Java** (não `.sql`): a CHECK de status da V1 não tem nome estável no H2; a migração localiza a restrição pelo catálogo e falha com mensagem clara se existir tarefa sem quadro.
- **`completed` exposto** em `TaskDetailResponseDTO`: necessário para tornar observável "BACKLOG tem `completed` falso". Adição ao contrato da API.
- **Branch `backup/antes-reset-0a05351`:** criada pelo implementador do ticket 01, apontando para um commit ("fix: normalize dio-agent as regular files") que não pertence à integração. Origem desconhecida. Decida se recupera ou apaga.

## Pendências para você
- Confirmar as decisões acima.
- Push da branch e abertura de PR (não feitos).

## Andamento
- 01 concluído e mergeado.
- 02, 04 e 05 concluídos e mergeados. 03 e 06 em execução paralela.
