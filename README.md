# API REST — Biblioteca do Campus

API para controlar livros, leitores e empréstimos da biblioteca, feita com **Java 21** e **Spring Boot 4.1**.
Os dados ficam **em memória**: ao reiniciar a aplicação, tudo volta para a carga inicial.

## Integrante

Trabalho individual.

| Nome | Matrícula |
|---|---|
| Paulo André Soares da Silva | 20241tsi0098 |

## Como executar

Pré-requisito: **JDK 21** (não precisa instalar o Maven, o projeto usa o Maven Wrapper).

```bash
./mvnw spring-boot:run
```

No Windows: `mvnw.cmd spring-boot:run`

A API sobe em `http://localhost:8080`. Para rodar os testes automatizados: `./mvnw test`.

### Carga inicial

| Recurso | Dados |
|---|---|
| Livros | 1 Código Limpo, 2 O Programador Pragmático, 3 Engenharia de Software |
| Leitores | 1 Ana Souza (ALUNO), 2 Carlos Lima (PROFESSOR) |
| Empréstimos | 1 Ana Souza com Código Limpo, **atrasado 8 dias** |

## Endpoints

| Método | URI | Descrição | Sucesso |
|---|---|---|---|
| POST | `/livros` | cadastra um livro | 201 + Location |
| GET | `/livros?autor=&disponivel=` | lista livros com filtros opcionais | 200 |
| GET | `/livros/{id}` | busca um livro | 200 |
| PUT | `/livros/{id}` | atualiza um livro | 200 |
| DELETE | `/livros/{id}` | remove um livro | 204 |
| POST | `/leitores` | cadastra um leitor | 201 + Location |
| GET | `/leitores?tipo=` | lista leitores com filtro opcional | 200 |
| GET | `/leitores/{id}` | busca um leitor | 200 |
| PUT | `/leitores/{id}` | atualiza um leitor | 200 |
| DELETE | `/leitores/{id}` | remove um leitor | 204 |
| POST | `/emprestimos` | realiza um empréstimo | 201 + Location |
| GET | `/emprestimos?leitorId=&ativos=` | lista empréstimos com filtros opcionais | 200 |
| GET | `/emprestimos/{id}` | busca um empréstimo | 200 |
| POST | `/emprestimos/{id}/devolucao` | registra a devolução e calcula a multa | 200 |
| GET | `/emprestimos/atrasados` | lista os empréstimos ativos com prazo vencido | 200 |

## Regras de negócio

| Código | Regra | Se violada |
|---|---|---|
| RN01 | ISBN não pode se repetir | 409 |
| RN02 | E-mail não pode se repetir | 409 |
| RN03 | Só empresta se houver exemplar disponível | 409 |
| RN04 | Limite de empréstimos ativos: ALUNO 3, PROFESSOR 5 | 409 |
| RN05 | Leitor com empréstimo atrasado não pega outro livro | 409 |
| RN06 | Prazo: ALUNO 7 dias, PROFESSOR 14 dias | — |
| RN07 | Multa = dias de atraso × valor diário (ALUNO R$ 1,00, PROFESSOR R$ 0,50) | — |
| RN08 | Empréstimo devolvido não pode ser devolvido de novo | 409 |
| RN09 | Livro ou leitor com empréstimo ativo não pode ser removido | 409 |
| RN10 | Livro, leitor ou empréstimo inexistente | 404 |

Prazos, limites e multas ficam no `application.yml` e são lidos com `@Value`.

## Estrutura do projeto

```text
src/main/java/br/edu/ifes/biblioteca
├── config        Clock e carga inicial
├── controller    recebe a requisição, valida com @Valid e devolve o status HTTP
├── dto           records de entrada (Request) e saída (Response)
├── exception     exceções de domínio e o @RestControllerAdvice
├── model         entidades Livro, Leitor, Emprestimo e o enum TipoLeitor
├── repository    interfaces no padrão do Spring Data
│   └── memoria   implementações em memória (Map)
├── service       regras de negócio
└── strategy      política de empréstimo por tipo de leitor
```

O fluxo de uma requisição é sempre: **Controller → Service → Repository**.

## Decisões de projeto

- **Camadas separadas.** O Controller só recebe e responde; todas as regras ficam no Service; o Repository só guarda e busca dados.
- **Repository como interface.** Cada repository tem uma interface (`findAll`, `findById`, `save`, `deleteById`, `existsBy...`) e uma implementação em memória. No Bloco 3 basta trocar a implementação pelo banco de dados.
- **DTOs com `record`.** As entidades nunca saem da API; o Service converte a entidade em `Response`.
- **Injeção de dependência pelo construtor**, usando `@RequiredArgsConstructor` do Lombok.
- **Strategy.** A interface `PoliticaEmprestimo` tem uma implementação para ALUNO e outra para PROFESSOR. O Spring injeta as duas em uma lista, e o `EmprestimoService` transforma essa lista em um `Map<TipoLeitor, PoliticaEmprestimo>`. Assim, o Service não usa `if` nem `switch` sobre o tipo do leitor.
- **Streams e Optional.** Filtros e relatórios são feitos com Streams; as buscas por id retornam `Optional`.
- **Clock.** As datas vêm de um bean `Clock` (`LocalDate.now(clock)`), o que facilita os testes.
- **Erros no formato ProblemDetail.** Um único `GlobalExceptionHandler` (estende `ResponseEntityExceptionHandler`) transforma `RecursoNaoEncontradoException` em 404, `RegraNegocioException` em 409 e erros de validação em 400 com o mapa `erros`.

## Exemplos de erro

Regra de negócio violada:

```json
{
  "title": "Conflict",
  "status": 409,
  "detail": "O leitor Ana Souza possui empréstimo atrasado",
  "instance": "/emprestimos"
}
```

Dados inválidos:

```json
{
  "title": "Erro de validação",
  "status": 400,
  "detail": "Um ou mais campos estão inválidos",
  "instance": "/livros",
  "erros": {
    "isbn": "O ISBN deve ter 13 dígitos",
    "quantidadeTotal": "A quantidade deve ser maior que zero"
  }
}
```

## Postman

Importe `postman/biblioteca.postman_collection.json`. A collection tem requisições de sucesso e de erro (400, 404 e 409) e usa a variável `baseUrl = http://localhost:8080`. Execute na ordem, logo após iniciar a aplicação.
