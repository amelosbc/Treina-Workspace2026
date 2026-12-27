# 35: Spec do backlog diz que o onboarding cria em TO_DO, o código cria em três colunas

**Categoria:** documentação
**Custo:** pequeno
**Gatilho:** Antes de uma nova fase
**Origem:** code review completo (27/12/2026), confirmado no código

**Status:** done (27/12/2026)

**O que é:** A story 30 e o ticket backlog/05 dizem que as tarefas de boas-vindas caem em `TO_DO`. O `OnboardingService` cria uma em `TO_DO`, uma em `IN_PROGRESS` e uma em `DONE`, o que bate com a SPEC original. Os testes só conferem que contém `TO_DO` e os títulos.

**Impacto:** Spec e ticket marcado como feito contradizem o código, e nenhum teste fixa o comportamento real.

**O que fazer:**
- [x] Corrigir a story 30, a linha de decisões e o ticket para uma tarefa em cada coluna.
- [x] Assertar status, posição e `completed` das três tarefas nos testes (`OnboardingIntegrationTest`).
