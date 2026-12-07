package br.edu.ifes.biblioteca;

import br.edu.ifes.biblioteca.model.Livro;
import br.edu.ifes.biblioteca.repository.LivroRepository;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Cada teste sobe a aplicação com um H2 em memória novo, criado pelas migrations V1, V2 e V3.
 * Dados iniciais (V2): livro 1 "Código Limpo" (3 exemplares, 1 emprestado e atrasado com a aluna 1),
 * livro 2 "Domain-Driven Design" (2 exemplares, 1 emprestado no prazo com o aluno 2) e
 * livro 7 "Sistemas de Banco de Dados" (1 exemplar). Leitores 1 e 2 são ALUNO; 3 e 4, PROFESSOR.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:${random.uuid};DB_CLOSE_DELAY=-1",
        "spring.jpa.show-sql=false",
        "spring.jpa.properties.hibernate.generate_statistics=true"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class BibliotecaApiIntegrationTest {

    private final MockMvc mvc;
    private final LivroRepository livroRepository;
    private final TransactionTemplate transacao;
    private final Statistics estatisticas;

    @Autowired
    BibliotecaApiIntegrationTest(MockMvc mvc, LivroRepository livroRepository, TransactionTemplate transacao,
                                 EntityManagerFactory emf) {
        this.mvc = mvc;
        this.livroRepository = livroRepository;
        this.transacao = transacao;
        this.estatisticas = emf.unwrap(SessionFactory.class).getStatistics();
    }

    @Test
    void migrationsCriamDadosIniciaisEListagensSaoPaginadasEFiltradas() throws Exception {
        mvc.perform(get("/livros?categoriaId=1&disponivel=true&page=0&size=2&sort=titulo,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].titulo").value("Código Limpo"))
                .andExpect(jsonPath("$.content[0].categoria").value("Programação"))
                .andExpect(jsonPath("$.content[0].autores[0]").value("Robert C. Martin"))
                .andExpect(jsonPath("$.content[0].quantidadeDisponivel").value(2))
                .andExpect(jsonPath("$.content[1].titulo").value("Domain-Driven Design"))
                .andExpect(jsonPath("$.page.size").value(2))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.totalPages").value(2));

        mvc.perform(get("/livros?autor=thomas"))
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].autores", contains("Andrew Hunt", "David Thomas")));
        mvc.perform(get("/livros?titulo=ENGENHARIA"))
                .andExpect(jsonPath("$.content[0].isbn").value("9788543024974"));
        mvc.perform(get("/livros?sort=titulo,desc&size=1"))
                .andExpect(jsonPath("$.content[0].titulo").value("Sistemas de Banco de Dados"));
        mvc.perform(get("/livros?size=1000"))
                .andExpect(jsonPath("$.page.size").value(100)); // max-page-size

        mvc.perform(get("/autores?nome=martin"))
                .andExpect(jsonPath("$.page.totalElements").value(2));
        mvc.perform(get("/categorias"))
                .andExpect(jsonPath("$.page.totalElements").value(4))
                .andExpect(jsonPath("$.content[0].nome").value("Algoritmos"));
        mvc.perform(get("/leitores?tipo=PROFESSOR"))
                .andExpect(jsonPath("$.page.totalElements").value(2));
        mvc.perform(get("/leitores?nome=ana"))
                .andExpect(jsonPath("$.content[0].telefone").value("27999990001"))
                .andExpect(jsonPath("$.content[0].endereco.cidade").value("Santa Teresa"));

        mvc.perform(get("/emprestimos/atrasados"))
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].leitor").value("Ana Souza"))
                .andExpect(jsonPath("$.content[0].atrasado").value(true));
        mvc.perform(get("/emprestimos?status=DEVOLVIDO&leitorId=3"))
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].multa").value(2.00));

        mvc.perform(get("/relatorios/livros-mais-emprestados?limite=3"))
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].titulo").value("Código Limpo"))
                .andExpect(jsonPath("$[0].totalEmprestimos").value(2));
    }

    @Test
    void listagemDeEmprestimosNaoTemNMaisUm() throws Exception {
        estatisticas.clear();
        mvc.perform(get("/emprestimos?size=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].leitor").exists())
                .andExpect(jsonPath("$.page.totalElements").value(5));
        // um SELECT com livro e leitor juntos + o COUNT da paginação
        assertThat(estatisticas.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void categoriasEAutoresComRn11() throws Exception {
        String location = postar("/categorias", """
                {"nome":"Redes","descricao":"Protocolos e infraestrutura"}""")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/categorias/5")))
                .andReturn().getResponse().getHeader("Location");

        postar("/categorias", """
                {"nome":"redes"}""")
                .andExpect(status().isConflict());
        mvc.perform(delete("/categorias/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("possui livros")));
        mvc.perform(delete(location)).andExpect(status().isNoContent());
        mvc.perform(delete("/categorias/99")).andExpect(status().isNotFound());

        postar("/autores", """
                {"nome":"Kent Beck","nacionalidade":"Americana"}""")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/autores/9")));
        postar("/autores", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.nome").exists());
    }

    @Test
    void crudDeLivrosComRn01Rn12Rn13() throws Exception {
        String livro = """
                {"titulo":"Arquitetura Limpa","isbn":"9788550804606","anoPublicacao":2019,
                 "quantidadeTotal":2,"categoriaId":2,"autoresIds":[1]}""";
        postar("/livros", livro)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/livros/8")))
                .andExpect(jsonPath("$.quantidadeDisponivel").value(2))
                .andExpect(jsonPath("$.categoria.nome").value("Engenharia de Software"))
                .andExpect(jsonPath("$.autores[0].nome").value("Robert C. Martin"));

        postar("/livros", livro).andExpect(status().isConflict());                          // RN01
        postar("/livros", livro.replace("[1]", "[]").replace("4606", "0000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.autoresIds").exists());                          // RN12
        postar("/livros", livro.replace("\"categoriaId\":2", "\"categoriaId\":99").replace("4606", "0000"))
                .andExpect(status().isNotFound());                                            // RN12
        postar("/livros", livro.replace("[1]", "[1,77]").replace("4606", "0000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail", containsString("77")));                       // RN12

        mvc.perform(put("/livros/8").contentType(MediaType.APPLICATION_JSON)
                        .content(livro.replace("\"quantidadeTotal\":2", "\"quantidadeTotal\":5")
                                .replace("[1]", "[1,3]")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeDisponivel").value(5))
                .andExpect(jsonPath("$.autores", hasSize(2)));

        // RN13: o livro 2 tem 1 exemplar emprestado; empresta o outro e tenta reduzir para 1
        postar("/emprestimos", """
                {"livroId":2,"leitorId":3}""").andExpect(status().isCreated());
        mvc.perform(put("/livros/2").contentType(MediaType.APPLICATION_JSON).content("""
                        {"titulo":"Domain-Driven Design","isbn":"9788550800653","anoPublicacao":2016,
                         "quantidadeTotal":1,"categoriaId":1,"autoresIds":[2]}"""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("2 exemplares emprestados")));

        mvc.perform(delete("/livros/2")).andExpect(status().isConflict());                  // RN09
        mvc.perform(delete("/livros/8")).andExpect(status().isNoContent());
        mvc.perform(get("/livros/8")).andExpect(status().isNotFound());                    // RN10
    }

    @Test
    void leitoresComEnderecoEmbutidoERn02() throws Exception {
        String leitor = """
                {"nome":"Eva Martins","email":"eva@campus.edu.br","tipo":"ALUNO","telefone":"27988887777",
                 "endereco":{"logradouro":"Rua A, 1","cidade":"Santa Teresa","uf":"ES","cep":"29650000"}}""";
        postar("/leitores", leitor)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/leitores/5")))
                .andExpect(jsonPath("$.endereco.uf").value("ES"))
                .andExpect(jsonPath("$.criadoEm").exists());

        postar("/leitores", leitor.replace("Eva Martins", "Outra Eva")).andExpect(status().isConflict()); // RN02
        postar("/leitores", leitor.replace("\"ES\"", "\"es\"").replace("eva@", "eva2@"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros['endereco.uf']").exists());
        postar("/leitores", leitor.replace("\"ALUNO\"", "\"VISITANTE\"").replace("eva@", "eva2@"))
                .andExpect(status().isBadRequest());

        mvc.perform(put("/leitores/5").contentType(MediaType.APPLICATION_JSON)
                        .content(leitor.replace("\"ALUNO\"", "\"PROFESSOR\"")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("PROFESSOR"));

        mvc.perform(delete("/leitores/1")).andExpect(status().isConflict());                // RN09
        mvc.perform(delete("/leitores/5")).andExpect(status().isNoContent());
        mvc.perform(get("/leitores/5")).andExpect(status().isNotFound());
    }

    @Test
    void emprestimoEDevolucaoAtualizamOEstoqueNaMesmaTransacao() throws Exception {
        postar("/emprestimos", """
                {"livroId":7,"leitorId":3}""")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/emprestimos/6")))
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.dataPrevistaDevolucao").exists());
        mvc.perform(get("/livros/7")).andExpect(jsonPath("$.quantidadeDisponivel").value(0)); // RN03

        postar("/emprestimos", """
                {"livroId":7,"leitorId":4}""")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("não possui exemplar disponível")));

        mvc.perform(post("/emprestimos/6/devolucao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DEVOLVIDO"))
                .andExpect(jsonPath("$.multa").value(0.00));
        mvc.perform(get("/livros/7")).andExpect(jsonPath("$.quantidadeDisponivel").value(1));
        mvc.perform(post("/emprestimos/6/devolucao")).andExpect(status().isConflict());     // RN08

        // RN05 + atomicidade: a aluna 1 tem empréstimo atrasado; nada pode ser gravado
        postar("/emprestimos", """
                {"livroId":4,"leitorId":1}""")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("atrasado")));
        mvc.perform(get("/livros/4")).andExpect(jsonPath("$.quantidadeDisponivel").value(4));

        // RN07: devolução do atrasado — 8 dias × R$ 1,00 (aluno)
        mvc.perform(post("/emprestimos/1/devolucao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.multa").value(8.00));

        postar("/emprestimos", """
                {"livroId":4,"leitorId":99}""").andExpect(status().isNotFound());
        postar("/emprestimos", "{}").andExpect(status().isBadRequest());
    }

    @Test
    void limiteDeEmprestimosAtivosPorTipoDeLeitor() throws Exception {
        // aluno 2 já tem 1 ativo; limite do aluno é 3 (RN04)
        postar("/emprestimos", "{\"livroId\":3,\"leitorId\":2}").andExpect(status().isCreated());
        postar("/emprestimos", "{\"livroId\":4,\"leitorId\":2}").andExpect(status().isCreated());
        postar("/emprestimos", "{\"livroId\":5,\"leitorId\":2}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("limite de 3")));

        // prazo do professor é 14 dias (RN06)
        postar("/emprestimos", "{\"livroId\":5,\"leitorId\":4}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dataPrevistaDevolucao").value(
                        java.time.LocalDate.now().plusDays(14).toString()));
    }

    @Test
    void versionImpedeQueUmaAlteracaoDesatualizadaSobrescrevaOutra() throws Exception {
        // "requisição A" lê o livro 7 (último exemplar)...
        Livro lidoPelaRequisicaoA = transacao.execute(status -> livroRepository.findById(7L).orElseThrow());

        // ...enquanto a "requisição B" empresta o mesmo exemplar e confirma primeiro
        postar("/emprestimos", "{\"livroId\":7,\"leitorId\":3}").andExpect(status().isCreated());

        // quando A tenta gravar com a versão antiga, o UPDATE ... where versao=? não encontra a linha
        lidoPelaRequisicaoA.retirarExemplar();
        assertThatThrownBy(() -> transacao.executeWithoutResult(status -> livroRepository.save(lidoPelaRequisicaoA)))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        mvc.perform(get("/livros/7")).andExpect(jsonPath("$.quantidadeDisponivel").value(0));
    }

    @Test
    void errosSaoRespondidosComProblemDetail() throws Exception {
        mvc.perform(get("/livros/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Recurso não encontrado"))
                .andExpect(jsonPath("$.instance").value("/livros/999"));
        mvc.perform(get("/livros?sort=inexistente")).andExpect(status().isBadRequest());
        mvc.perform(get("/leitores?tipo=VISITANTE")).andExpect(status().isBadRequest());
        mvc.perform(get("/relatorios/livros-mais-emprestados?limite=0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.limite").exists());

        // livro 4 só tem empréstimo devolvido: a FK do banco recusa e o advice responde 409 genérico
        mvc.perform(delete("/livros/4"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Violação de integridade"))
                .andExpect(jsonPath("$.detail", not(containsString("FK_"))));
    }

    private ResultActions postar(String uri, String json) throws Exception {
        return mvc.perform(post(uri).contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
