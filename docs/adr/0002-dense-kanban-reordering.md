# ADR-0002: Estratégia de Reordenação Densa no Kanban

* **Status:** Aceito
* **Data:** 2026-11-12

## Contexto
No Kanban, tarefas são organizadas visualmente em colunas de status. Ao mover uma tarefa para uma coluna ou reordená-la dentro da mesma coluna, a ordem visual deve ser preservada. 

## Decisão
Adotamos a **Reordenação Densa com Deslocamento (Shift)**:
- As tarefas em cada coluna possuem posições inteiras contíguas indexadas em zero (`0, 1, 2, ... N-1`).
- Ao mover uma tarefa para a posição `k` da coluna destino:
  1. As tarefas da coluna destino com posição `>= k` têm suas posições incrementadas em 1 (`pos = pos + 1`).
  2. A tarefa movida assume a posição `k` e o novo status.
  3. Se a movimentação for entre colunas diferentes, a coluna de origem fecha a lacuna decrementando as posições posteriores (`pos = pos - 1`).

## Nota (2026-12-27): vale também para o backlog
O [ADR-0004](0004-backlog-por-quadro.md) acrescentou o status `BACKLOG`, uma área de ordem própria dentro de cada quadro. A mesma regra densa se aplica a ela como a uma coluna:
- o backlog de cada quadro tem posições contíguas `0..N-1`, independentes das colunas e dos demais quadros;
- tarefa nova no backlog entra no final (`max + 1`);
- mover para o backlog na posição `k` desloca `pos >= k` do backlog; mover para fora dele (ou excluir uma tarefa do backlog) fecha a lacuna com `pos = pos - 1`;
- posição acima do tamanho da área de destino é ajustada para o final;
- tudo na mesma transação.

## Consequências
* **Positivas:** Posições sempre limpas, previsíveis e consistentes no banco de dados. Sem necessidade de cálculo de números flutuantes ou gaps de Lexorank.
* **Negativas:** Requer um pequeno update em lote nas tarefas da coluna afetada dentro de uma mesma transação (`@Transactional`). Para escala de quadros de uso pessoal (dezenas ou centenas de tarefas por coluna), o impacto de performance é desprezível (<5ms).
