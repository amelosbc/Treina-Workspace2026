# 28: AUTO_SERVER do H2 e credencial vazia em todos os perfis

**Categoria:** bloqueia-publicação
**Custo:** pequeno
**Gatilho:** Junto com o perfil prod (kanban/08)
**Origem:** code review completo (27/12/2026), confirmado no código

**Status:** backlog

**O que é:** `application.properties` define a URL `jdbc:h2:file:...;AUTO_SERVER=TRUE` e usuário `sa` sem senha para todos os perfis. O `AUTO_SERVER` abre um listener TCP do H2 numa porta aleatória, sem senha.

**Impacto:** Um perfil de produção que herde a propriedade expõe o banco pela rede.

**O que fazer:**
- [ ] Mover a URL e as credenciais do H2 para `application-dev.properties`.
- [ ] Deixar o datasource de produção só por variável de ambiente (kanban/08).
