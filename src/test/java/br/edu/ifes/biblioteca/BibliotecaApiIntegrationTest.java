package br.edu.ifes.biblioteca;

import java.time.Clock;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class BibliotecaApiIntegrationTest {
    private final MockMvc mvc;
    private final Clock clock;

    @Autowired
    BibliotecaApiIntegrationTest(MockMvc mvc, Clock clock) {
        this.mvc = mvc;
        this.clock = clock;
    }

    @Test
    void cargaInicialFiltrosERelatorio() throws Exception {
        mvc.perform(get("/livros"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].quantidadeDisponivel").value(1));
        mvc.perform(get("/livros?autor=martin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/livros?disponivel=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(get("/leitores?tipo=PROFESSOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nome").value("Carlos Lima"));
        mvc.perform(get("/emprestimos?leitorId=1&ativos=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].titulo").value("Código Limpo"))
                .andExpect(jsonPath("$[0].leitor").value("Ana Souza"));
        mvc.perform(get("/emprestimos/atrasados"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void crudDeLivrosERn01() throws Exception {
        String entrada = """
                {"titulo":"Arquitetura Limpa","autor":"Robert Martin",
                 "isbn":"9780000000001","anoPublicacao":2017,"quantidadeTotal":4}
                """;
        String location = mvc.perform(post("/livros")
                        .contentType(MediaType.APPLICATION_JSON).content(entrada))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/livros/4")))
                .andExpect(jsonPath("$.quantidadeDisponivel").value(4))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Arquitetura Limpa"));
        mvc.perform(put("/livros/4").contentType(MediaType.APPLICATION_JSON)
                        .content(entrada.replace("Arquitetura Limpa", "Arquitetura de APIs")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Arquitetura de APIs"));
        mvc.perform(post("/livros").contentType(MediaType.APPLICATION_JSON).content(entrada))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409));
        mvc.perform(delete("/livros/4")).andExpect(status().isNoContent());
        mvc.perform(get("/livros/4")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.instance").value("/livros/4"));
    }

    @Test
    void validacoesRetornamProblemDetailComCampos() throws Exception {
        mvc.perform(post("/livros").contentType(MediaType.APPLICATION_JSON).content("""
                {"titulo":"", "autor":"", "isbn":"abc", "anoPublicacao":1200,
                 "quantidadeTotal":0}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Erro de validação"))
                .andExpect(jsonPath("$.erros.isbn").value("O ISBN deve ter 13 dígitos"))
                .andExpect(jsonPath("$.erros.quantidadeTotal")
                        .value("A quantidade deve ser maior que zero"));
        mvc.perform(post("/emprestimos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"livroId\":0,\"leitorId\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.livroId").exists())
                .andExpect(jsonPath("$.erros.leitorId").exists());
        mvc.perform(post("/leitores").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Ana\",\"email\":\"invalido\",\"tipo\":\"ALUNO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.email").exists());
    }

    @Test
    void crudDeLeitoresERn02() throws Exception {
        String entrada = """
                {"nome":"João Silva","email":"joao@campus.edu.br","tipo":"PROFESSOR"}
                """;
        mvc.perform(post("/leitores").contentType(MediaType.APPLICATION_JSON).content(entrada))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/leitores/3")));
        mvc.perform(get("/leitores/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("PROFESSOR"));
        mvc.perform(put("/leitores/3").contentType(MediaType.APPLICATION_JSON)
                        .content(entrada.replace("João Silva", "João Nogueira")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("João Nogueira"));
        mvc.perform(post("/leitores").contentType(MediaType.APPLICATION_JSON).content(entrada))
                .andExpect(status().isConflict());
        mvc.perform(delete("/leitores/3")).andExpect(status().isNoContent());
        mvc.perform(get("/leitores/3")).andExpect(status().isNotFound());
    }

    @Test
    void novaLocacaoProfessorTemPrazoDeQuatorzeDiasESemMulta() throws Exception {
        mvc.perform(post("/emprestimos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"livroId\":2,\"leitorId\":2}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/emprestimos/2")))
                .andExpect(jsonPath("$.dataEmprestimo").value(LocalDate.now(clock).toString()))
                .andExpect(jsonPath("$.dataPrevistaDevolucao")
                        .value(LocalDate.now(clock).plusDays(14).toString()))
                .andExpect(jsonPath("$.multa").value(0));
        mvc.perform(get("/livros/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeDisponivel").value(0));
        mvc.perform(post("/emprestimos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"livroId\":2,\"leitorId\":2}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/emprestimos/2/devolucao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.multa").value(0))
                .andExpect(jsonPath("$.dataDevolucao").value(LocalDate.now(clock).toString()));
        mvc.perform(get("/emprestimos?ativos=false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(post("/emprestimos/2/devolucao"))
                .andExpect(status().isConflict());
    }

    @Test
    void atrasoBloqueiaAlunoECobraOitoReaisNaDevolucao() throws Exception {
        mvc.perform(post("/emprestimos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"livroId\":2,\"leitorId\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("atrasado")));
        mvc.perform(post("/emprestimos/1/devolucao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.multa").value(8))
                .andExpect(jsonPath("$.dataDevolucao").value(LocalDate.now(clock).toString()));
        mvc.perform(get("/emprestimos/atrasados"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(post("/emprestimos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"livroId\":2,\"leitorId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dataPrevistaDevolucao")
                        .value(LocalDate.now(clock).plusDays(7).toString()));
        mvc.perform(post("/emprestimos/1/devolucao"))
                .andExpect(status().isConflict());
    }

    @Test
    void limitesEstoqueELimiteDeProfessor() throws Exception {
        String[] livros = {"1", "2", "3", "3", "3"};
        for (String livro : livros) {
            mvc.perform(post("/emprestimos").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"livroId\":" + livro + ",\"leitorId\":2}"))
                    .andExpect(status().isCreated());
        }
        mvc.perform(get("/livros?disponivel=false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(post("/livros").contentType(MediaType.APPLICATION_JSON).content("""
                {"titulo":"Mais um livro", "autor":"Autora", "isbn":"9780000000002",
                 "anoPublicacao":2020, "quantidadeTotal":1}
                """))
                .andExpect(status().isCreated());
        mvc.perform(post("/emprestimos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"livroId\":4,\"leitorId\":2}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("limite de 5")));
    }

    @Test
    void exclusaoComEmprestimoAtivoENaoEncontrado() throws Exception {
        mvc.perform(delete("/livros/1"))
                .andExpect(status().isConflict());
        mvc.perform(delete("/leitores/1"))
                .andExpect(status().isConflict());
        mvc.perform(get("/livros/9999"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/leitores/9999"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/emprestimos/9999"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/emprestimos/9999/devolucao"))
                .andExpect(status().isNotFound());
    }
}
