# 26: Handler global: 405, 415, parâmetro ausente, vazamento e falta de log

**Categoria:** bloqueia-publicação
**Custo:** médio
**Gatilho:** Antes de publicar (ampliação do kanban/08)
**Origem:** code review completo (27/12/2026), confirmado no código (handlers presentes); comportamento HTTP não executado

**Status:** done (27/12/2026)

**O que é:** `GlobalExceptionHandler` captura `Exception` e devolve `ex.getMessage()` com 500. `HttpRequestMethodNotSupported` (deveria ser 405), `HttpMediaTypeNotSupported` (415), `MissingServletRequestParameter` e rota inexistente também viram 500. O handler de JSON inválido e de tipo errado devolve a mensagem do Jackson, com nomes de classe. O 500 não registra log.

**Impacto:** Erros de cliente aparecem como erro de servidor, vazam detalhes internos, e o stack trace se perde.

**O que fazer:**
- [x] Tratar 404, 405, 415 e parâmetro ausente com o status correto e mensagem fixa.
- [x] Trocar `ex.getMessage()` por texto fixo nos handlers de 400 e 500.
- [x] Registrar o 500 em log com a exceção.
- [x] Extrair a montagem do payload (ver dívida 09).

**Nota de conclusão:** coberto por `GlobalExceptionHandlerIntegrationTest` (405, 415, 404, mensagens fixas de 400 e de 500). Não foi criado handler para parâmetro obrigatório ausente, porque nenhum endpoint tem parâmetro obrigatório. A extração do payload (dívida 09) ficou parcial: o auxiliar `errorResponse` serve os handlers novos, e os quatro antigos (404, 409, validação) ainda montam o mapa à mão.
