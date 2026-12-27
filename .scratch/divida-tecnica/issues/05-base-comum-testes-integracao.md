# 05: Classe base para os testes de integração

**Categoria:** qualidade
**Custo:** pequeno
**Gatilho:** Ao criar o próximo teste de integração
**Origem:** code review do backlog (27/12/2026)

**Status:** backlog

**O que é:** Seis arquivos de integração repetem os mesmos `@Autowired` de repositórios, o `deleteAll()` e a criação do usuário e do quadro.

**Impacto:** Custo de manutenção dos testes e risco de divergência entre as preparações.

**O que fazer:**
- [ ] Criar uma classe base (ou extensão) com a preparação comum.
- [ ] Migrar os arquivos existentes sem mudar os asserts.
