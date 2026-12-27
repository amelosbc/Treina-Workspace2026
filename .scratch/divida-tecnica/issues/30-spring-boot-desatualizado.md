# 30: Spring Boot 3.4.1 sem atualização

**Categoria:** bloqueia-publicação
**Custo:** médio
**Gatilho:** Antes de publicar
**Origem:** code review completo (27/12/2026), confirmado no código (versão); o estado de suporte deve ser conferido na documentação do Spring

**Status:** backlog

**O que é:** O `pom.xml` usa o Spring Boot 3.4.1, de dezembro de 2024. Linhas antigas deixam de receber correções de segurança do Spring Security e do Tomcat. Há também `spring-boot-starter-oauth2-resource-server` declarado sem uso.

**Impacto:** Vulnerabilidades conhecidas sem correção em produção.

**O que fazer:**
- [ ] Conferir a linha de versão suportada e atualizar (3.5.x ou superior), rodando a suíte inteira.
- [ ] Remover o starter OAuth2 até o ticket 07, ou documentar por que fica.
