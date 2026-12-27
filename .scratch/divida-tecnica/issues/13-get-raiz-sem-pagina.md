# 13: `GET /` retorna 401 e não há página inicial

**Categoria:** melhoria
**Custo:** pequeno
**Gatilho:** Quando houver frontend ou na fase de produção
**Origem:** sessão de teste manual (dez/2026)

**Status:** backlog

**O que é:** A raiz da API exige autenticação (e responde 401). Não há uma página inicial ou redirecionamento para o Swagger.

**Impacto:** Ao abrir `http://localhost:8080/` o desenvolvedor vê um erro e acha que a API está quebrada.

**O que fazer:**
- [ ] Redirecionar `/` para o Swagger UI no perfil `dev`, ou documentar no TESTING (já documentado).
