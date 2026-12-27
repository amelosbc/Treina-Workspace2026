# 16: Integração contínua (GitHub Actions)

**Categoria:** qualidade
**Custo:** médio
**Gatilho:** Antes do primeiro PR ou da publicação
**Origem:** conversa de maturidade (27/12/2026)

**Status:** backlog

**O que é:** Não há pipeline. Os testes só rodam na máquina de quem altera. O workflow precisa ficar em `.github/workflows` na raiz do repositório pai, com `working-directory: DIO/taskmanager`, e o `.gitignore` do projeto hoje ignora `.github/`.

**Impacto:** Regressão só é percebida localmente, e nada impede um merge com testes quebrados.

**O que fazer:**
- [ ] Criar o workflow que roda `mvn -B test` com Java 21 e cache do Maven.
- [ ] Ajustar o `.gitignore` do projeto e conferir que o pai aceita o workflow.
- [ ] Opcional: rodar a coleção Postman com Newman (fecha a dívida 14).
