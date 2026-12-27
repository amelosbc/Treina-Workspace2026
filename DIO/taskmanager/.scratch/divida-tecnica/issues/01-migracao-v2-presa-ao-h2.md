# 01: Migração V2 presa ao catálogo do H2

**Categoria:** bloqueia-publicação
**Custo:** médio
**Gatilho:** Ao trocar o banco (ticket 08)
**Origem:** code review do backlog (27/12/2026)

**Status:** backlog

**O que é:** A V2 é uma migração Java que acha a restrição antiga de status por `LIKE '%IN_REVIEW%'` em `INFORMATION_SCHEMA.CHECK_CONSTRAINTS`, e usa `ALTER COLUMN ... SET NOT NULL`. Isso é específico do H2.

**Impacto:** Em outro banco (por exemplo PostgreSQL) a V2 pode falhar ou achar a restrição errada, e o schema não evolui.

**O que fazer:**
- [ ] Escolher o banco de produção (ticket 08).
- [ ] Reescrever a V2 sem depender do catálogo do H2, dando nome fixo à restrição, e testar V1→V2 no banco escolhido.
- [ ] Manter o teste que rejeita tarefa sem quadro.
