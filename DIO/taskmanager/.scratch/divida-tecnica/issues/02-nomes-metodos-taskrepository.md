# 02: Nomes longos nos métodos derivados do TaskRepository

**Categoria:** qualidade
**Custo:** pequeno
**Gatilho:** Ao mexer no TaskRepository
**Origem:** code review do backlog (27/12/2026)

**Status:** backlog

**O que é:** Métodos como `findAllByBoardUserIdAndBoardDeletedAtIsNullAndDeletedAtIsNull` e `findByIdAndBoardUserIdAndBoardDeletedAtIsNullAndDeletedAtIsNull` carregam a regra "dono do quadro ativo" no nome.

**Impacto:** Nomes ilegíveis e acoplados ao consumidor (o endpoint legado). Mudar a regra obriga a renomear.

**O que fazer:**
- [ ] Trocar por `@Query` com nome de intenção (por exemplo `findAllOwnedBy`).
- [ ] Manter os testes do endpoint legado passando.
