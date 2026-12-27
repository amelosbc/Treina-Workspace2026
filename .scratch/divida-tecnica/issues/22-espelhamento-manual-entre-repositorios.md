# 22: Espelhamento manual entre o repositório do projeto e o do workspace

**Categoria:** qualidade
**Custo:** médio
**Gatilho:** Ao desmembrar o projeto em repositório próprio
**Origem:** conversa de maturidade (27/12/2026)

**Status:** backlog

**O que é:** O projeto tem um `.git` próprio aninhado no repositório do workspace, que guarda os mesmos arquivos. Cada mudança exige dois commits e dois envios, feitos à mão (procedimento em `AGENTS.md`).

**Impacto:** Esquecer um dos dois deixa os repositórios divergentes, e o histórico detalhado só existe em um deles.

**O que fazer:**
- [ ] Desmembrar o projeto em repositório próprio, com o histórico completo da branch `feat/kanban-saas-integration`.
- [ ] Remover a pasta do repositório do workspace, ou convertê-la em submódulo.
- [ ] Atualizar o `AGENTS.md`.
