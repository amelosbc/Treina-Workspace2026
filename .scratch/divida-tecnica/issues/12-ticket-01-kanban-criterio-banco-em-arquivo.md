# 12: Critério do ticket 01 do kanban não é sustentado pelo teste

**Categoria:** documentação
**Custo:** pequeno
**Gatilho:** Na próxima revisão de documentação
**Origem:** code review do kanban (dez/2026), reverificado em 27/12/2026

**Status:** backlog

**O que é:** O ticket 01 do kanban marca como concluído "banco sobe e cria o arquivo de dados", mas o teste de contexto afirma `jdbc:h2:mem:testdb`, ou seja, banco em memória.

**Impacto:** Critério marcado como feito sem prova que o sustente.

**O que fazer:**
- [ ] Ajustar o texto do critério ao que é testado, ou criar o teste que cria o arquivo.
