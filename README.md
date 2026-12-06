# API REST — Biblioteca do Campus (com Banco de Dados)

Mini-projeto final de **Tópicos Especiais II — Programação Avançada (Java + Spring Boot)**.

A API de empréstimos do mini-projeto anterior guardava tudo **em memória**. Nesta versão os dados ficam
em um banco **H2 gravado em arquivo**, com **Spring Data JPA**, relacionamentos mapeados, consultas,
paginação e filtros, **migrations com Flyway** e **transações**.

## Integrante

Trabalho individual.

| Nome | Matrícula |
|---|---|
| Paulo André Soares da Silva | 20241tsi0098 |

## Tecnologias

Java 21 · Spring Boot 4.1 · Spring Web · Bean Validation · Spring Data JPA (Hibernate 7) · H2 · Flyway ·
Lombok · DevTools · Maven Wrapper.

## Como executar

Pré-requisito: **JDK 21**. Não é preciso instalar o Maven (o projeto usa o Maven Wrapper).

```bash
./mvnw spring-boot:run
```

No Windows (PowerShell/CMD): `mvnw.cmd spring-boot:run`

A API sobe em `http://localhost:8080`. Na primeira execução o Flyway cria o banco em `./data/biblioteca`
e aplica as migrations **V1**, **V2** e **V3**. Para voltar ao estado inicial, pare a aplicação e apague a
pasta `data/` (ela não vai para o repositório; os dados iniciais vêm das migrations).

Testes automatizados (cada teste usa um H2 em memória novo, criado pelas mesmas migrations):

```bash
./mvnw test
```

## Console do H2

Com a aplicação rodando, acesse `http://localhost:8080/h2-console` e informe:

| Campo | Valor |
|---|---|
| JDBC URL | `jdbc:h2:file:./data/biblioteca` |
| User Name | `sa` |
| Password | *(em branco)* |

A tabela `flyway_schema_history` mostra as migrations aplicadas.

## Modelo de dados

| Entidade | Campos | Mapeamento |
|---|---|---|
| Categoria | `id`, `nome` (único, até 60), `descricao` | — |
| Autor | `id`, `nome` (até 100), `nacionalidade` (opcional) | — |
| Livro | `id`, `titulo`, `isbn` (13 dígitos, único), `anoPublicacao`, `quantidadeTotal`, `quantidadeDisponivel`, `versao`, `criadoEm` | `@ManyToOne` Categoria; `@ManyToMany` Autor (tabela `livro_autor`); `@Version` em `versao`; `@CreationTimestamp` em `criadoEm` |
| Leitor | `id`, `nome`, `email` (único), `tipo` (`ALUNO`/`PROFESSOR`), `telefone` (V3), endereço (`logradouro`, `cidade`, `uf`, `cep`), `criadoEm` | endereço `@Embeddable`/`@Embedded`; `tipo` com `EnumType.STRING` |
| Emprestimo | `id`, `dataEmprestimo`, `dataPrevistaDevolucao`, `dataDevolucao`, `multa` (`BigDecimal`, 2 casas), `status` (`ATIVO`/`DEVOLVIDO`) | `@ManyToOne` Livro e Leitor (N:N entre livros e leitores por meio do empréstimo) |

Todos os relacionamentos usam `fetch = FetchType.LAZY`. Um empréstimo **atrasado** é um empréstimo `ATIVO`
cuja `dataPrevistaDevolucao` já passou — o estado é **calculado** (campo `atrasado` na resposta), não gravado.

## Migrations (`src/main/resources/db/migration`)

| Arquivo | Conteúdo |
|---|---|
| `V1__criar_tabelas.sql` | todas as tabelas, inclusive `livro_autor`, com `PRIMARY KEY`, `FOREIGN KEY`, `NOT NULL`, `UNIQUE` e `CHECK` (`quantidade_total > 0`, `quantidade_disponivel` entre 0 e `quantidade_total`, `multa >= 0`) |
| `V2__dados_iniciais.sql` | 4 categorias, 8 autores, 7 livros, 4 leitores (2 alunos e 2 professores) e 5 empréstimos — entre eles **1 ativo e atrasado** e **2 devolvidos com multa** |
| `V3__adicionar_telefone_ao_leitor.sql` | evolução com `ALTER TABLE leitor ADD COLUMN telefone`, refletida na entidade `Leitor` e nos DTOs |

As datas dos empréstimos da V2 são relativas a `CURRENT_DATE`, então o empréstimo atrasado continua atrasado
em qualquer dia em que o banco for criado.

### Dados iniciais

| Recurso | Dados |
|---|---|
| Categorias | 1 Programação, 2 Engenharia de Software, 3 Algoritmos, 4 Banco de Dados |
| Livros | 1 Código Limpo, 2 Domain-Driven Design, 3 Refatoração, 4 Entendendo Algoritmos, 5 O Programador Pragmático (2 autores), 6 Engenharia de Software, 7 Sistemas de Banco de Dados (1 exemplar) |
| Leitores | 1 Ana Souza (ALUNO), 2 Bruno Costa (ALUNO), 3 Carlos Lima (PROFESSOR), 4 Daniela Rocha (PROFESSOR) |
| Empréstimos | 1 Ana / Código Limpo — **ativo e atrasado 8 dias**; 2 Carlos / Entendendo Algoritmos — devolvido com multa de R$ 2,00; 3 Bruno / Domain-Driven Design — ativo no prazo; 4 Daniela / Código Limpo — devolvido sem multa; 5 Ana / Refatoração — devolvido com multa de R$ 3,00 |

## Endpoints

Todas as listagens são **paginadas** e aceitam `page` (começa em 0), `size` (padrão 10, máximo 100) e
`sort` (ex.: `?sort=titulo,asc`). A resposta segue o formato do `PagedModel`:
`{ "content": [...], "page": { "size", "number", "totalElements", "totalPages" } }`.

| Método | URI | Descrição | Sucesso |
|---|---|---|---|
| POST | `/categorias` | cadastra uma categoria | 201 + Location |
| GET | `/categorias` | lista categorias (paginado) | 200 |
| DELETE | `/categorias/{id}` | remove uma categoria | 204 |
| POST | `/autores` | cadastra um autor | 201 + Location |
| GET | `/autores?nome=` | lista autores (paginado); filtro opcional por nome | 200 |
| POST | `/livros` | cadastra um livro (com `categoriaId` e lista de `autoresIds`) | 201 + Location |
| GET | `/livros?titulo=&autor=&categoriaId=&disponivel=` | lista livros (paginado) com filtros opcionais | 200 |
| GET | `/livros/{id}` | busca um livro, com categoria e autores | 200 |
| PUT | `/livros/{id}` | atualiza um livro | 200 |
| DELETE | `/livros/{id}` | remove um livro | 204 |
| POST | `/leitores` | cadastra um leitor | 201 + Location |
| GET | `/leitores?nome=&tipo=` | lista leitores (paginado); filtros opcionais | 200 |
| GET | `/leitores/{id}` | busca um leitor | 200 |
| PUT | `/leitores/{id}` | atualiza um leitor | 200 |
| DELETE | `/leitores/{id}` | remove um leitor | 204 |
| POST | `/emprestimos` | realiza um empréstimo | 201 + Location |
| GET | `/emprestimos?leitorId=&status=` | lista empréstimos (paginado); filtros opcionais | 200 |
| GET | `/emprestimos/{id}` | busca um empréstimo | 200 |
| POST | `/emprestimos/{id}/devolucao` | registra a devolução e calcula a multa | 200 |
| GET | `/emprestimos/atrasados` | empréstimos ativos com prazo vencido (paginado) | 200 |
| GET | `/relatorios/livros-mais-emprestados?limite=` | ranking de livros por quantidade de empréstimos (padrão 5) | 200 |

### Exemplos

```http
GET /livros?categoriaId=1&disponivel=true&page=0&size=2&sort=titulo,asc
```

```json
{
  "content": [
    { "id": 1, "titulo": "Código Limpo", "isbn": "9788576082675", "categoria": "Programação",
      "autores": ["Robert C. Martin"], "quantidadeTotal": 3, "quantidadeDisponivel": 2 },
    { "id": 2, "titulo": "Domain-Driven Design", "isbn": "9788550800653", "categoria": "Programação",
      "autores": ["Eric Evans"], "quantidadeTotal": 2, "quantidadeDisponivel": 1 }
  ],
  "page": { "size": 2, "number": 0, "totalElements": 3, "totalPages": 2 }
}
```

```http
POST /livros
Content-Type: application/json

{ "titulo": "Arquitetura Limpa", "isbn": "9788550804606", "anoPublicacao": 2019,
  "quantidadeTotal": 2, "categoriaId": 2, "autoresIds": [1] }
```

```http
POST /leitores
Content-Type: application/json

{ "nome": "Eva Martins", "email": "eva.martins@campus.edu.br", "tipo": "ALUNO", "telefone": "27988887777",
  "endereco": { "logradouro": "Rua do Campus, 10", "cidade": "Santa Teresa", "uf": "ES", "cep": "29650000" } }
```

```http
POST /emprestimos
Content-Type: application/json

{ "livroId": 7, "leitorId": 3 }
```

## Regras de negócio

| Código | Regra | Se violada |
|---|---|---|
| RN01 | O ISBN não pode se repetir entre livros | 409 |
| RN02 | O e-mail não pode se repetir entre leitores | 409 |
| RN03 | Só há empréstimo se `quantidadeDisponivel > 0`; emprestar diminui e devolver aumenta esse valor | 409 |
| RN04 | Limite de empréstimos ativos: ALUNO 3, PROFESSOR 5 | 409 |
| RN05 | Leitor com empréstimo atrasado não pode fazer novo empréstimo | 409 |
| RN06 | Prazo de devolução: ALUNO 7 dias, PROFESSOR 14 dias | — |
| RN07 | Multa = dias de atraso × valor diário (ALUNO R$ 1,00; PROFESSOR R$ 0,50) | — |
| RN08 | Empréstimo já devolvido não pode ser devolvido de novo | 409 |
| RN09 | Livro ou leitor com empréstimo ativo não pode ser removido | 409 |
| RN10 | Livro, leitor, autor, categoria ou empréstimo inexistente | 404 |
| RN11 | O nome da categoria não pode se repetir; categoria com livros não pode ser removida | 409 |
| RN12 | Todo livro tem uma categoria e pelo menos um autor, e ambos precisam existir | 400 / 404 |
| RN13 | Ao atualizar um livro, `quantidadeTotal` não pode ser menor que os exemplares emprestados | 409 |
| RN14 | Dois empréstimos simultâneos do último exemplar: só um é aceito | 409 |

Os valores de RN04, RN06 e RN07 ficam no `application.yml` (`biblioteca.aluno.*` e `biblioteca.professor.*`).

## Erros

Todas as respostas de erro usam `ProblemDetail` (`application/problem+json`), geradas por um único
`@RestControllerAdvice` que estende `ResponseEntityExceptionHandler`:

| Situação | Status | `title` |
|---|---|---|
| Bean Validation no corpo (com o mapa `erros` campo → mensagem) ou em `@RequestParam` | 400 | Erro de validação |
| JSON malformado, enum inválido, tipo errado em parâmetro, `sort` por campo inexistente | 400 | — / Parâmetro inválido |
| Recurso inexistente | 404 | Recurso não encontrado |
| Regra de negócio violada | 409 | Regra de negócio violada |
| `ObjectOptimisticLockingFailureException` (`@Version`) | 409 | Conflito de concorrência |
| `DataIntegrityViolationException` (constraint do banco) | 409 | Violação de integridade (mensagem genérica, sem nomes de tabelas ou constraints) |

```json
{
  "type": "about:blank",
  "title": "Conflito de concorrência",
  "status": 409,
  "detail": "O registro foi alterado por outra operação. Tente novamente.",
  "instance": "/emprestimos"
}
```

## Principais decisões de projeto

- **Camadas**: Controller (HTTP) → Service (regras e transações) → Repository (Spring Data JPA). A API
  **nunca devolve entidades**: os DTOs são `record`s montados dentro do Service (`XxxResponse.de(...)`),
  ainda com a transação aberta — por isso `spring.jpa.open-in-view: false` não causa `LazyInitializationException`.
- **Esquema só por migrations**: `ddl-auto: validate` — o Hibernate apenas confere se as entidades batem com
  as tabelas criadas pelo Flyway. Uma migration aplicada nunca é editada; mudanças entram em um novo arquivo (V3).
- **Entidades** com `@Getter`, `@Setter` e `@NoArgsConstructor` (sem `@Data`, que gera `equals`/`hashCode`/`toString`
  perigosos com relacionamentos LAZY). O comportamento do domínio fica na entidade (`retirarExemplar`,
  `devolverExemplar`, `registrarDevolucao`, `estaAtrasado`).
- **`quantidadeDisponivel` gravada no livro** (e não calculada contando empréstimos): é o que permite proteger o
  último exemplar com `@Version` e com o `CHECK` do banco.
- **Transações**: Services com `@Transactional(readOnly = true)` na classe e `@Transactional` nos métodos que
  gravam. Empréstimo e devolução são **atômicos**: atualizar o estoque do livro e gravar o empréstimo acontecem
  na mesma transação; se qualquer regra falhar, nada é gravado. As alterações usam **dirty checking**
  (entidades carregadas na transação não precisam de `save()`).
- **Concorrência (RN14)**: `@Version` no `Livro`. Com `show-sql` ligado, o UPDATE aparece como
  `update livro set ... where id=? and versao=?`. Se duas requisições disputarem o último exemplar, a segunda
  falha com `ObjectOptimisticLockingFailureException`, tratada como 409.
- **Integridade**: as constraints da V1 são a última barreira. Ex.: um livro sem empréstimo ativo, mas com
  histórico, não pode ser apagado — a FK recusa e o advice responde 409 com mensagem genérica.
- **Consultas**: *query methods* para as consultas simples (`existsByIsbn`, `countByLeitorIdAndStatus`,
  `existsByLeitorIdAndStatusAndDataPrevistaDevolucaoBefore`...); o relatório é uma `@Query` JPQL com
  `GROUP BY` e projeção direta para o `record` `LivroRanking` (`select new ...`).
- **Sem N+1**: a listagem de empréstimos usa `@EntityGraph(attributePaths = {"livro", "leitor"})` — um SELECT
  traz tudo (um teste confere com as estatísticas do Hibernate). Na listagem de livros, a categoria vem por
  `@EntityGraph` e os autores (coleção) são carregados em lote com `default_batch_fetch_size`, pois `JOIN FETCH`
  de coleção com paginação faria o Hibernate paginar em memória.
- **Filtros com Specifications** (`JpaSpecificationExecutor` + `Specification.allOf()`): cada critério devolve
  `null` quando o filtro não foi informado e, assim, não entra na consulta. O filtro por autor usa `EXISTS`
  para não repetir livros com vários autores.
- **Paginação**: todas as listagens recebem `Pageable` com `@PageableDefault` e devolvem `PagedModel`
  (JSON estável); `max-page-size: 100` no `application.yml` impede `size=1000000`.
- **Strategy** para as políticas por tipo de leitor (`PoliticaAluno`, `PoliticaProfessor`), escolhidas por um
  `Map<TipoLeitor, PoliticaEmprestimo>` — sem `if`/`switch` sobre o tipo. `Clock` injetado para obter a data atual.

## Estrutura

```
src/main/java/br/edu/ifes/biblioteca
├── config        ClockConfig
├── controller    Categoria, Autor, Livro, Leitor, Emprestimo e Relatorio
├── dto           records de entrada (Request) e saída (Response), EnderecoDto, LivroRanking
├── exception     GlobalExceptionHandler (ProblemDetail) e exceções de domínio
├── model         entidades JPA, Endereco (@Embeddable) e enums
├── repository    interfaces JpaRepository
│   └── spec      Specifications dos filtros
├── service       regras de negócio e transações
└── strategy      políticas de empréstimo por tipo de leitor
src/main/resources
├── application.yml
└── db/migration  V1, V2 e V3
```

## Collection do Postman

`postman/biblioteca.postman_collection.json` — 60 requisições em 6 pastas (categorias, autores, livros, leitores,
empréstimos e relatórios), com casos de **sucesso**, **paginação e filtros** e **erros 400, 404 e 409**, cada uma
com testes de status. Para rodar tudo em sequência no *Collection Runner*, comece com o banco recém-criado
(apague a pasta `data/` e suba a aplicação). A variável `baseUrl` aponta para `http://localhost:8080`; os IDs
criados ficam guardados em variáveis da coleção.
