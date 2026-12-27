# 24: Posição densa sem proteção contra concorrência

**Categoria:** qualidade
**Custo:** médio
**Gatilho:** Antes de uso multiusuário real
**Origem:** code review completo (27/12/2026), lido no código e não reproduzido em execução

**Status:** backlog

**O que é:** `nextPosition` lê o `MAX(position)` e insere sem lock, e as movimentações deslocam intervalos sem `@Version` nem `UNIQUE(board_id, status, position)`. A invariante do ADR-0002 depende só da lógica da aplicação.

**Impacto:** Duas criações ou movimentações simultâneas no mesmo quadro podem gerar posição duplicada ou lacuna.

**O que fazer:**
- [ ] Escolher a proteção: lock pessimista na linha do quadro dentro das operações de posição, ou `@Version` em `Board`.
- [ ] Registrar a decisão em ADR e escrever um teste concorrente.
