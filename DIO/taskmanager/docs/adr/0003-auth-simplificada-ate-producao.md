# ADR-0003: Autenticação Simplificada (Dev Mock) até a Preparação para Produção

* **Status:** Aceito (temporário)
* **Data:** 2026-12-16
* **Relacionado a:** [ADR-0001](0001-clerk-auth-and-dev-mock.md)

## Contexto
O ADR-0001 define o Clerk (JWT validado via JWKS) como autenticação de produção e o filtro `X-Mock-User` para desenvolvimento. Até aqui, a implementação real do Clerk nunca foi ticketada: o ticket 02 cobriu apenas o mock e a sincronização JIT.

O objetivo atual é:
1. Ter uma API completa e testável por Swagger/`curl` antes de iniciar o frontend.
2. Iniciar o frontend para materializar a aplicação.

Nesta fase a API não é exposta para produção, então integrar o Clerk real agora atrasaria os dois objetivos sem ganho imediato.

## Decisão
Manter a autenticação simplificada por enquanto:
- O mock `X-Mock-User` é a única forma de autenticação ativa, e deve valer **somente** no perfil `dev`.
- A validação JWT do Clerk (OAuth2 Resource Server + JWKS + sincronização JIT a partir do token) fica **pendente** e registrada no ticket [07](../../.scratch/kanban/issues/07-clerk-jwt-validation-backlog.md).

## Consequências
* **Positivas:** Permite desenvolver e testar 100% das regras de negócio e o frontend sem configurar chaves do Clerk.
* **Negativas:** A API não pode ser publicada enquanto o ticket 07 não for concluído. O `DevMockAuthFilter` vale apenas nos perfis `dev` e `test` (o perfil `default` foi removido), e o console do H2 só é ligado em `dev`. O restante, a validação real do JWT, segue no ticket 07.
* **Condição para revisar este ADR:** antes de qualquer ambiente acessível fora da máquina de desenvolvimento, ou ao iniciar o login real no frontend.
