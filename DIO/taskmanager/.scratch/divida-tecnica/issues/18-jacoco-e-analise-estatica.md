# 18: Cobertura (JaCoCo) e análise estática

**Categoria:** qualidade
**Custo:** médio
**Gatilho:** Depois da CI (dívida 16)
**Origem:** conversa de maturidade (27/12/2026)

**Status:** backlog

**O que é:** O `pom.xml` não tem nenhuma ferramenta de qualidade: não há medição de cobertura nem Checkstyle ou SpotBugs.

**Impacto:** Sem número de cobertura nem checagem estática, não há como notar queda de qualidade.

**O que fazer:**
- [ ] Adicionar JaCoCo e publicar o relatório na CI.
- [ ] Definir uma meta de cobertura realista (medir antes de fixar).
- [ ] Escolher Checkstyle ou SpotBugs e começar só com regras que o código já cumpre.
