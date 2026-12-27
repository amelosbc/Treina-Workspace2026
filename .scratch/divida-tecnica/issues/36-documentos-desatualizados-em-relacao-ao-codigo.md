# 36: DESIGN, ADRs e tickets descrevem o que não existe ou mudou

**Categoria:** documentação
**Custo:** médio
**Gatilho:** Na próxima revisão de documentação
**Origem:** code review completo (27/12/2026), confirmado no código (leitura cruzada de documentos e código)

**Status:** backlog

**O que é:** DESIGN §1, §2, §3 e §6 e o ADR-0001 citam `ClerkJwtFilter` e OAuth2 Resource Server sem aviso de que só o mock existe. `CurrentUserContext`, `SecurityConfig` e `TaskDTO` estão em pacotes diferentes do §6, e a URL do H2 no §4.1 e o método `delete()` do §4.2 divergem do código. O ADR-0003 diz "somente dev" e "dev e test" em linhas diferentes, o `AGENTS.md` diz que o mock e as rotas públicas não valem fora de `dev`, mas o mock vale em `test` e o Swagger é público em todos. O kanban/07 ainda afirma que o legado não filtra por usuário. `SPEC §5` ainda lista como próximos passos o que já foi feito. O `§5` do DESIGN e o ADR-0002 não descrevem o deslocamento dentro da mesma área.

**Impacto:** Quem lê os documentos conclui o contrário do que está implementado.

**O que fazer:**
- [ ] Acrescentar aviso "pendente (ticket 07)" onde a autenticação real é citada.
- [ ] Corrigir pacotes, URL do H2 e nomes de método nos documentos.
- [ ] Reescrever a seção do legado no kanban/07 e o §5 da SPEC.
- [ ] Descrever o deslocamento dentro da mesma área no §5 e no ADR-0002.
