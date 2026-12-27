# 07: Autenticação Real (Clerk JWT) e Restrição do Mock ao Perfil `dev` — BACKLOG

**Tipo:** Pendência pré-produção. **Não bloqueia** os tickets de API nem o desenvolvimento do frontend com o mock.

**What to build:**
Substituir a autenticação simplificada por validação real de JWT emitido pelo Clerk, e garantir que o mock nunca fique ativo fora do perfil `dev`.

**Blocked by:** None (deve ser executado antes de qualquer publicação da API ou da integração de login real no frontend)

**Referências:** [ADR-0001](../../../docs/adr/0001-clerk-auth-and-dev-mock.md), [ADR-0003](../../../docs/adr/0003-auth-simplificada-ate-producao.md), SPEC §2

**Status:** backlog

- [x] Remover `"default"` do `@Profile` do `DevMockAuthFilter` (hoje: `@Profile({"dev", "test"})`) e restringir o console do H2 ao perfil `dev`. Feito em 27/12/2026, com testes (`DevMockAuthProfileTest`, `SecurityDevProfileIntegrationTest`).
- [ ] Remover também `"test"` do mock quando a validação real de JWT existir: os testes passam a usar um JWT assinado de teste em vez do `X-Mock-User`.
- [ ] Configurar `SecurityConfig` com `.oauth2ResourceServer(...)` apontando para o JWKS do Clerk (propriedade de configuração, sem chave fixa no código).
- [ ] Implementar a sincronização JIT a partir das claims do JWT (`sub` → `clerkUserId`, `email`, `name`), reutilizando `UserService`.
- [ ] Garantir que, em produção, requisições sem JWT válido retornem `401`.
- [ ] Testes de integração com um JWT assinado de teste (sem chamar o Clerk real).
- [ ] Atualizar SPEC §2, DESIGN §3 e este ticket com o status final.

## Decisão registrada: API legada `/api/tasks`

Decidido em 16/12/2026: **manter** os endpoints legados `/api/tasks` (`TaskController` e os métodos de `TaskService` sem quadro) por enquanto. Eles não respeitam soft delete (exclusão física), não filtram por usuário e permitem criar tarefas sem quadro.

Risco aceito enquanto a API não for publicada. **Antes de qualquer publicação ou deploy**, é preciso:
- [ ] remover `/api/tasks` ou restringi-lo ao usuário autenticado, com filtro de `deleted_at IS NULL` e exclusão lógica;
- [ ] ajustar `SecurityMockAuthIntegrationTest`, que hoje usa `/api/tasks` como sonda de autenticação;
- [ ] atualizar DESIGN §4.2 e SPEC §4.2 com o estado final.
