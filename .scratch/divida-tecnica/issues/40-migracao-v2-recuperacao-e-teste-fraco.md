# 40: V2: falha no meio deixa o schema parcial, e o teste engole SQLException

**Categoria:** qualidade
**Custo:** pequeno
**Gatilho:** Junto com a dívida 01
**Origem:** code review completo (27/12/2026), lido no código e não reproduzido em execução

**Status:** backlog

**O que é:** O DDL do H2 faz commit implícito, então uma falha no meio da V2 deixa o schema migrado só em parte, sem procedimento documentado de recuperação. O `DROP CONSTRAINT` usa o nome do catálogo sem aspas. O `MigrationV2Test` devolve `false` para qualquer `SQLException`, então um erro de FK passaria como "status inválido rejeitado".

**Impacto:** Migração difícil de recuperar e teste que pode passar pelo motivo errado.

**O que fazer:**
- [ ] Documentar a recuperação da V2 no DESIGN §4.3.
- [ ] Verificar o `SQLState` ou a mensagem da CHECK no teste.
- [ ] Quotar o nome da restrição.
