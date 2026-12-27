# 08: Domínio depende do Spring Data, contra o DESIGN §1

**Categoria:** qualidade
**Custo:** médio
**Gatilho:** Antes de uma nova fase de domínio
**Origem:** code review do kanban (dez/2026), reverificado em 27/12/2026

**Status:** backlog

**O que é:** O DESIGN §1 diz que o domínio só depende de anotações JPA/Jakarta, mas os repositórios do Spring Data estão em `domain/` (§6).

**Impacto:** A regra declarada e o código divergem. Quem ler o DESIGN pode concluir o contrário do que está implementado.

**O que fazer:**
- [ ] Decidir: mover os repositórios para uma porta no domínio com implementação na infraestrutura, ou aceitar o Spring Data no domínio e reescrever o §1.
- [ ] Registrar a decisão em um ADR, porque é difícil de reverter.
