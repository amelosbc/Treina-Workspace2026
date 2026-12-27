# 07: Controllers e handler fora de `infrastructure/controllers/`

**Categoria:** documentação
**Custo:** pequeno
**Gatilho:** Ao mover pacotes, junto com a dívida de camadas
**Origem:** code review do kanban (dez/2026), reverificado em 27/12/2026

**Status:** backlog

**O que é:** `BoardController`, `BoardTaskController`, `TaskController` e `GlobalExceptionHandler` estão na raiz de `infrastructure/`, e os testes estão em `infrastructure/controllers/`. O DESIGN §6 já registra a divergência.

**Impacto:** Estrutura diferente da documentada, e testes e código em pacotes diferentes.

**O que fazer:**
- [ ] Mover os quatro para `infrastructure/controllers/` (ou ajustar o DESIGN) e atualizar os imports e testes.
