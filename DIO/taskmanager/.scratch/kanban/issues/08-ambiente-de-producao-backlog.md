# 08: Ambiente de Produção Real — BACKLOG

**Tipo:** Pendência pré-produção. **Não bloqueia** o desenvolvimento da API nem do frontend com o mock.

**What to build:**
Definir e configurar o cenário correto de produção, de modo que a aplicação possa ser publicada sem depender de conveniências de desenvolvimento.

**Blocked by:** 07 (autenticação real). Os demais itens podem avançar em paralelo.

**Referências:** [ADR-0001](../../../docs/adr/0001-clerk-auth-and-dev-mock.md), [ADR-0003](../../../docs/adr/0003-auth-simplificada-ate-producao.md), ticket 07, DESIGN §4.

**Status:** backlog

**Já resolvido (27/12/2026):** o mock `X-Mock-User` vale só em `dev` e `test`, e o console do H2 só existe e fica público em `dev`. Sem perfil, a API sobe protegida.

- [ ] Criar o perfil `prod` (`application-prod.properties`), sem mock, sem console do H2 e com a validação de JWT do ticket 07.
- [ ] Trocar o H2 em arquivo por um banco de produção (por exemplo PostgreSQL), com credenciais vindas de variáveis de ambiente, nunca do repositório.
- [ ] Tornar as migrações do Flyway independentes de banco. A V2 hoje é uma migração Java que usa o catálogo do H2 (`INFORMATION_SCHEMA.CHECK_CONSTRAINTS`, `LIKE`) para achar a restrição antiga. Revisar para o banco escolhido e testar a sequência V1→V2 nele.
- [ ] Desligar `spring.jpa.show-sql` e o `format_sql` no perfil `prod`.
- [ ] Decidir se `/swagger-ui/**` e `/api-docs/**` continuam públicos em produção; se não, restringir ao perfil `dev`.
- [ ] Definir CORS para a origem do frontend, e exigir HTTPS na borda.
- [ ] Tratar rota inexistente com `404` (hoje retorna `500` quando autenticado) e não vazar `ex.getMessage()` no handler genérico.
- [ ] Concluir a decisão sobre `/api/tasks` legado (remover ou manter restrito) antes de publicar; ver o ticket 07.
- [ ] Documentar o procedimento de deploy e de backup do banco, e atualizar DESIGN §4 e `docs/TESTING.md`.
