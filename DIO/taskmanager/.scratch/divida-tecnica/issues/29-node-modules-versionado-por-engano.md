# 29: node_modules e package.json versionados sem uso

**Categoria:** qualidade
**Custo:** pequeno
**Gatilho:** Na próxima limpeza do repositório
**Origem:** code review completo (27/12/2026), confirmado no código

**Status:** backlog

**O que é:** Estão versionados `package.json`, `package-lock.json` e três arquivos de `node_modules/`. A única dependência é o pacote `22`, instalado por engano. Não há uso no projeto Java, e `node_modules/` não está no `.gitignore`.

**Impacto:** Ruído no repositório e risco de dependência estranha, com o pacote `22`.

**O que fazer:**
- [ ] `git rm` dos cinco arquivos e inclusão de `node_modules/` no `.gitignore`.
- [ ] Aplicar a remoção nos dois repositórios (projeto e pai).
