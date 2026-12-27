# 21: Fluxo de branches e PR com proteção do main

**Categoria:** qualidade
**Custo:** pequeno
**Gatilho:** Quando o remoto passar a ser usado de verdade
**Origem:** conversa de maturidade (27/12/2026)

**Status:** backlog

**O que é:** Os commits entram direto no `main`. Não há proteção de branch nem revisão por PR.

**Impacto:** Nada impede um push direto indevido no `main`.

**O que fazer:**
- [ ] Definir: branch por fase, PR para o `main`, squash ou merge.
- [ ] Ativar a proteção do `main` no GitHub, exigindo a CI verde.
