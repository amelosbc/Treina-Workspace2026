# 39: Stories sem teste pleno e critérios de ticket sem sustentação

**Categoria:** documentação
**Custo:** pequeno
**Gatilho:** Junto com a rastreabilidade (dívida 19)
**Origem:** code review completo (27/12/2026), lido no código e não reproduzido em execução

**Status:** backlog

**O que é:** Stories do backlog 31 e 34 não têm teste, e 2, 23, 26, 29, 32 e 35 são parciais (por exemplo, nenhum teste tenta salvar tarefa sem quadro, e `completed` ao mover de DONE para BACKLOG não é assertado). Critérios marcados como feitos sem sustentação: backlog/02 ("erro claro" para posição, mas o código faz clamping), backlog/05 (onboarding) e kanban/03. Termos antigos nos tickets kanban 01, 02 e 03.

**Impacto:** Caixas marcadas dão confiança que o código e os testes não sustentam.

**O que fazer:**
- [ ] Escrever os testes que faltam, priorizando as stories 29, 31 e 35.
- [ ] Ajustar o texto dos critérios ao comportamento real.
- [ ] Atualizar os termos antigos dos tickets.
