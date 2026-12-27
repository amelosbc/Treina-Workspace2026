# 27: X-Mock-User sem validação e corrida na criação JIT de usuário

**Categoria:** qualidade
**Custo:** pequeno
**Gatilho:** Antes do ticket 07 reaproveitar o UserService
**Origem:** code review completo (27/12/2026), confirmado no código (sem sanitização); a corrida não foi executada

**Status:** backlog

**O que é:** O filtro usa o header só com `trim()`, sem limite de tamanho nem charset. Acima de 120 caracteres estoura `clerk_user_id` dentro do filtro, fora do handler de erro. Duas requisições paralelas do mesmo usuário novo podem violar o `UNIQUE` na criação JIT. O filtro também cria usuário e tarefas de onboarding para qualquer rota que traga o header, inclusive as públicas.

**Impacto:** Erro 500 em dev e, quando o JIT passar a vir de JWT, o mesmo risco de corrida em produção.

**O que fazer:**
- [ ] Validar o header (`^[A-Za-z0-9_.-]{1,100}$`) e aplicar o filtro só em `/api/**`.
- [ ] No `UserService`, tratar `DataIntegrityViolationException` relendo o usuário.
- [ ] Em `dev`, ligar o servidor só em 127.0.0.1 e registrar um aviso na subida.
