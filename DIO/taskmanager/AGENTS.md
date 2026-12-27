## Agent skills

### Issue tracker

Issues e specs vivem como arquivos markdown em `.scratch/<feature>/`. See `docs/agents/issue-tracker.md`.

### Triage labels

Vocabulário padrão: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: um `GLOSSARY.md` e `docs/adr/` na raiz. See `docs/agents/domain.md`.

## Projeto: TaskManager

API REST de kanban (quadros, tarefas e backlog por quadro). Java 21, Spring Boot 3.4.1, H2 em arquivo, Flyway e SpringDoc.

### Comandos

- Testes: `mvn -B test` (perfil `test`, H2 em memória, schema criado pelo Flyway).
- Rodar localmente: `mvn spring-boot:run -Dspring-boot.run.profiles=dev`, em `http://localhost:8080`. O perfil `dev` é obrigatório: ele liga o mock de autenticação `X-Mock-User` e o console do H2. Sem ele, a API responde `401`.
- Guia de teste manual: `docs/TESTING.md`. Coleção Postman: `docs/postman/`.

### Arquitetura e regras

- Camadas `domain` / `application` / `infrastructure`; regras de dependência em `DESIGN.md` §1. Divergências conhecidas estão em `.scratch/divida-tecnica/INDEX.md`.
- Posição de tarefas é densa (`0..N-1` por coluna e no backlog), ADR-0002. Toda tarefa pertence a um quadro, ADR-0004.
- Exclusão é lógica (`deleted_at`). Use os termos do `GLOSSARY.md`.
- Banco: Flyway com `ddl-auto=validate`. Nunca edite uma migração já aplicada; crie a próxima versão. A V2 é uma migração Java.
- Segurança: o mock vale só em `dev` e `test`. Não ligue console do H2, mock ou rotas públicas fora do perfil `dev`.

### Fluxo de trabalho

- Spec e tickets em `.scratch/<feature>/`; dívida técnica em `.scratch/divida-tecnica/` (registrar na hora, com gatilho). Decisões difíceis de reverter viram ADR em `docs/adr/`.
- Desenvolva com TDD. Commits em português, no estilo Conventional Commits.

### Repositórios

Há dois repositórios git: o do projeto (`.git` nesta pasta) e o do workspace `Treina-Workspace2026` (dois níveis acima), que guarda este projeto como arquivos comuns. Depois de commitar aqui, espelhe no pai (`git add` dos arquivos de `DIO/taskmanager`, sem gitlink, e commit) e envie o `main` do pai. O histórico detalhado vai para a branch `feat/kanban-saas-integration`. Nunca use `--force` no `main` do pai.
