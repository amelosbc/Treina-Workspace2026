# 37: Swagger anuncia um esquema Bearer que a API ignora

**Categoria:** qualidade
**Custo:** pequeno
**Gatilho:** Junto com o ticket 07
**Origem:** code review completo (27/12/2026), confirmado no código

**Status:** backlog

**O que é:** `OpenApiConfig` declara o esquema `ClerkBearerAuth` e os dois controllers principais o exigem em `@SecurityRequirement`. O filtro só lê `X-Mock-User`.

**Impacto:** Quem preenche o token no Authorize recebe 401 sem explicação.

**O que fazer:**
- [ ] Remover o esquema, ou marcá-lo como "não implementado" na descrição, até o ticket 07.
- [ ] Resolver junto com a dívida 10 (E contra OU).
