# 10: OpenAPI exige os dois esquemas de segurança ao mesmo tempo

**Categoria:** qualidade
**Custo:** pequeno
**Gatilho:** Junto com o ticket 07
**Origem:** code review do kanban (dez/2026), reverificado em 27/12/2026

**Status:** backlog

**O que é:** `OpenApiConfig` usa dois `addList` no mesmo `SecurityRequirement`, o que significa E (os dois esquemas juntos). Os controllers declaram dois `@SecurityRequirement` separados, o que significa OU. Os dois modos divergem.

**Impacto:** O Swagger pode exigir mock e Bearer ao mesmo tempo na documentação global, o que não é o desejado.

**O que fazer:**
- [ ] Padronizar em OU (um requisito por esquema).
- [ ] Conferir no Swagger UI.
