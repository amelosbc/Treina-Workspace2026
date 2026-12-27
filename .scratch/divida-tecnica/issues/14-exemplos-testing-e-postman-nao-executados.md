# 14: Exemplos do TESTING e coleção Postman nunca executados

**Categoria:** qualidade
**Custo:** pequeno
**Gatilho:** Antes de usar o Postman na próxima fase
**Origem:** execução autônoma do backlog (27/12/2026)

**Status:** backlog

**O que é:** Os exemplos do `docs/TESTING.md` e a coleção Postman foram conferidos contra o código, mas não executados contra a API em execução.

**Impacto:** Um exemplo pode estar desatualizado e só aparecer quando alguém o usar.

**O que fazer:**
- [ ] Subir a API com `-Dspring-boot.run.profiles=dev` e rodar a coleção inteira.
- [ ] Corrigir o que divergir.
