package br.edu.ifes.biblioteca.service;

import br.edu.ifes.biblioteca.dto.EmprestimoRequest;
import br.edu.ifes.biblioteca.dto.EmprestimoResponse;
import br.edu.ifes.biblioteca.exception.RecursoNaoEncontradoException;
import br.edu.ifes.biblioteca.exception.RegraNegocioException;
import br.edu.ifes.biblioteca.model.Emprestimo;
import br.edu.ifes.biblioteca.model.Leitor;
import br.edu.ifes.biblioteca.model.Livro;
import br.edu.ifes.biblioteca.model.TipoLeitor;
import br.edu.ifes.biblioteca.repository.EmprestimoRepository;
import br.edu.ifes.biblioteca.repository.LeitorRepository;
import br.edu.ifes.biblioteca.repository.LivroRepository;
import br.edu.ifes.biblioteca.strategy.PoliticaEmprestimo;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class EmprestimoService {

    private final EmprestimoRepository emprestimoRepository;
    private final LivroRepository livroRepository;
    private final LeitorRepository leitorRepository;
    private final Clock clock;
    private final Map<TipoLeitor, PoliticaEmprestimo> politicas;

    public EmprestimoService(EmprestimoRepository emprestimoRepository,
                             LivroRepository livroRepository,
                             LeitorRepository leitorRepository,
                             Clock clock,
                             List<PoliticaEmprestimo> politicas) {
        this.emprestimoRepository = emprestimoRepository;
        this.livroRepository = livroRepository;
        this.leitorRepository = leitorRepository;
        this.clock = clock;
        this.politicas = politicas.stream()
                .collect(Collectors.toMap(PoliticaEmprestimo::tipo, Function.identity()));
    }

    public EmprestimoResponse realizar(EmprestimoRequest request) {
        Livro livro = buscarLivro(request.livroId());
        Leitor leitor = buscarLeitor(request.leitorId());
        PoliticaEmprestimo politica = politicas.get(leitor.getTipo());
        LocalDate hoje = LocalDate.now(clock);

        long emprestados = emprestimoRepository.countByLivroIdAndDataDevolucaoIsNull(livro.getId());
        if (emprestados >= livro.getQuantidadeTotal()) {
            throw new RegraNegocioException("O livro " + livro.getTitulo() + " não possui exemplar disponível");
        }

        List<Emprestimo> ativosDoLeitor = emprestimoRepository.findAll().stream()
                .filter(emprestimo -> emprestimo.getLeitorId().equals(leitor.getId()))
                .filter(Emprestimo::estaAtivo)
                .toList();

        if (ativosDoLeitor.size() >= politica.limiteEmprestimos()) {
            throw new RegraNegocioException("O leitor " + leitor.getNome() + " atingiu o limite de "
                    + politica.limiteEmprestimos() + " empréstimos ativos");
        }

        boolean possuiAtraso = ativosDoLeitor.stream().anyMatch(emprestimo -> emprestimo.estaAtrasado(hoje));
        if (possuiAtraso) {
            throw new RegraNegocioException("O leitor " + leitor.getNome() + " possui empréstimo atrasado");
        }

        Emprestimo emprestimo = new Emprestimo(null, livro.getId(), leitor.getId(), hoje,
                hoje.plusDays(politica.prazoEmDias()), null, new BigDecimal("0.00"));
        return toResponse(emprestimoRepository.save(emprestimo));
    }

    public List<EmprestimoResponse> listar(Long leitorId, Boolean ativos) {
        return emprestimoRepository.findAll().stream()
                .filter(emprestimo -> leitorId == null || emprestimo.getLeitorId().equals(leitorId))
                .filter(emprestimo -> ativos == null || emprestimo.estaAtivo() == ativos)
                .map(this::toResponse)
                .toList();
    }

    public EmprestimoResponse buscarPorId(Long id) {
        return toResponse(buscarEmprestimo(id));
    }

    public EmprestimoResponse devolver(Long id) {
        Emprestimo emprestimo = buscarEmprestimo(id);
        if (!emprestimo.estaAtivo()) {
            throw new RegraNegocioException("O empréstimo " + id + " já foi devolvido");
        }

        Leitor leitor = buscarLeitor(emprestimo.getLeitorId());
        PoliticaEmprestimo politica = politicas.get(leitor.getTipo());
        LocalDate hoje = LocalDate.now(clock);
        long diasAtraso = Math.max(0, ChronoUnit.DAYS.between(emprestimo.getDataPrevistaDevolucao(), hoje));

        emprestimo.setDataDevolucao(hoje);
        emprestimo.setMulta(politica.calcularMulta(diasAtraso));
        return toResponse(emprestimoRepository.save(emprestimo));
    }

    public List<EmprestimoResponse> listarAtrasados() {
        LocalDate hoje = LocalDate.now(clock);
        return emprestimoRepository.findAll().stream()
                .filter(emprestimo -> emprestimo.estaAtrasado(hoje))
                .map(this::toResponse)
                .toList();
    }

    private Emprestimo buscarEmprestimo(Long id) {
        return emprestimoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empréstimo " + id + " não encontrado"));
    }

    private Livro buscarLivro(Long id) {
        return livroRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Livro " + id + " não encontrado"));
    }

    private Leitor buscarLeitor(Long id) {
        return leitorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Leitor " + id + " não encontrado"));
    }

    private EmprestimoResponse toResponse(Emprestimo emprestimo) {
        String titulo = livroRepository.findById(emprestimo.getLivroId()).map(Livro::getTitulo).orElse(null);
        String leitor = leitorRepository.findById(emprestimo.getLeitorId()).map(Leitor::getNome).orElse(null);
        return new EmprestimoResponse(emprestimo.getId(), emprestimo.getLivroId(), titulo,
                emprestimo.getLeitorId(), leitor, emprestimo.getDataEmprestimo(),
                emprestimo.getDataPrevistaDevolucao(), emprestimo.getDataDevolucao(), emprestimo.getMulta());
    }
}
