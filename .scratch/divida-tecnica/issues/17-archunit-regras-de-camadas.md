# 17: Testes de arquitetura (ArchUnit)

**Categoria:** qualidade
**Custo:** médio
**Gatilho:** Ao pagar as dívidas 06, 07 e 08
**Origem:** conversa de maturidade (27/12/2026)

**Status:** backlog

**O que é:** As regras de camadas do DESIGN §1 só existem em texto. O código já as violou (DTOs com Swagger na aplicação, domínio com Spring Data).

**Impacto:** Regra documentada sem verificação automática tende a ser violada de novo.

**O que fazer:**
- [ ] Adicionar ArchUnit com as regras do DESIGN §1 que o código cumpre hoje.
- [ ] Registrar as violações conhecidas como exceções explícitas, ligadas às dívidas 06 e 08, e remover cada exceção ao pagar a dívida.
