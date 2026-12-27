# 25: TaskDTO legado sem limites de tamanho

**Categoria:** qualidade
**Custo:** pequeno
**Gatilho:** Antes de publicar
**Origem:** code review completo (27/12/2026), confirmado no código (ausência de @Size); o 500 resultante não foi executado

**Status:** done (27/12/2026)

**O que é:** `TaskDTO` só tem `@NotBlank` no título e nada na descrição, enquanto a entidade `Task` limita 200 e 4000 caracteres. A violação estoura no persist e cai no handler genérico, com a mensagem interna.

**Impacto:** `POST` e `PUT /api/tasks` com texto longo respondem 500 com mensagem vazada, enquanto o endpoint novo responde 400.

**O que fazer:**
- [x] Acrescentar `@Size(max=200)` e `@Size(max=4000)` ao `TaskDTO`.
- [x] Teste de integração do caso no legado, esperando 400.
