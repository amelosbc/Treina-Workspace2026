# 32: Testes frágeis ou de pouco valor

**Categoria:** qualidade
**Custo:** pequeno
**Gatilho:** Ao mexer no TaskService
**Origem:** code review completo (27/12/2026), lido no código e não reproduzido em execução

**Status:** backlog

**O que é:** `DevMockAuthProfileTest` afirma o valor da anotação por reflexão, e o `SecurityDevProfileIntegrationTest` já prova o comportamento. `TaskServiceMoveTest` simula consultas `@Modifying` com mocks e `verifyNoMoreInteractions`, o que amarra o teste à sequência de chamadas.

**Impacto:** Quebram em refatorações sem indicar defeito, e dão falsa sensação de cobertura.

**O que fazer:**
- [ ] Remover o teste por reflexão.
- [ ] Reduzir `TaskServiceMoveTest` aos casos puros e deixar o resultado com os testes de integração.
