# 04: TaskService legado acoplado ao OnboardingService

**Categoria:** qualidade
**Custo:** pequeno
**Gatilho:** Ao tratar o `/api/tasks` legado (ticket 07)
**Origem:** code review do backlog (27/12/2026)

**Status:** backlog

**O que é:** O `createTask` legado recria "Meu Primeiro Quadro" chamando o fluxo de onboarding e carrega `UserRepository` só para isso, o que aumenta as dependências do serviço.

**Impacto:** Acoplamento a um caso de uso do legado. Quando o legado sair, o acoplamento fica sem dono.

**O que fazer:**
- [ ] Expor uma operação `obter ou criar quadro padrão` em um só lugar.
- [ ] Remover junto com o legado, se o ticket 07 decidir removê-lo.
