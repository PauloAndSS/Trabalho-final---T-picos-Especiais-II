package br.edu.ifes.biblioteca.service;

import br.edu.ifes.biblioteca.dto.EmprestimoRequest;
import br.edu.ifes.biblioteca.dto.EmprestimoResponse;
import br.edu.ifes.biblioteca.exception.RecursoNaoEncontradoException;
import br.edu.ifes.biblioteca.exception.RegraNegocioException;
import br.edu.ifes.biblioteca.model.Emprestimo;
import br.edu.ifes.biblioteca.model.Leitor;
import br.edu.ifes.biblioteca.model.Livro;
import br.edu.ifes.biblioteca.model.StatusEmprestimo;
import br.edu.ifes.biblioteca.model.TipoLeitor;
import br.edu.ifes.biblioteca.repository.EmprestimoRepository;
import br.edu.ifes.biblioteca.repository.LeitorRepository;
import br.edu.ifes.biblioteca.repository.LivroRepository;
import br.edu.ifes.biblioteca.repository.spec.EmprestimoSpecs;
import br.edu.ifes.biblioteca.strategy.PoliticaEmprestimo;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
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

    /**
     * Operação atômica: diminuir a quantidade disponível do livro e gravar o empréstimo
     * acontecem na mesma transação. Se alguma regra falhar, nada é gravado.
     * Se outra transação alterar o mesmo livro antes do commit, o @Version faz este
     * UPDATE falhar (ObjectOptimisticLockingFailureException → 409) — RN14.
     */
    @Transactional
    public EmprestimoResponse realizar(EmprestimoRequest request) {
        Livro livro = livroRepository.findById(request.livroId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Livro " + request.livroId() + " não encontrado"));
        Leitor leitor = buscarLeitor(request.leitorId());
        PoliticaEmprestimo politica = politicas.get(leitor.getTipo());
        LocalDate hoje = LocalDate.now(clock);

        if (livro.getQuantidadeDisponivel() <= 0) {
            throw new RegraNegocioException("O livro " + livro.getTitulo() + " não possui exemplar disponível");
        }
        if (emprestimoRepository.existsByLeitorIdAndStatusAndDataPrevistaDevolucaoBefore(
                leitor.getId(), StatusEmprestimo.ATIVO, hoje)) {
            throw new RegraNegocioException("O leitor " + leitor.getNome() + " possui empréstimo atrasado");
        }
        long ativos = emprestimoRepository.countByLeitorIdAndStatus(leitor.getId(), StatusEmprestimo.ATIVO);
        if (ativos >= politica.limiteEmprestimos()) {
            throw new RegraNegocioException("O leitor " + leitor.getNome() + " atingiu o limite de "
                    + politica.limiteEmprestimos() + " empréstimos ativos");
        }

        livro.retirarExemplar(); // dirty checking: UPDATE ... where id=? and versao=?
        Emprestimo emprestimo = emprestimoRepository.save(
                new Emprestimo(livro, leitor, hoje, hoje.plusDays(politica.prazoEmDias())));
        return EmprestimoResponse.de(emprestimo, hoje);
    }

    public Page<EmprestimoResponse> listar(Long leitorId, StatusEmprestimo status, Pageable pageable) {
        LocalDate hoje = LocalDate.now(clock);
        Specification<Emprestimo> filtro = Specification.allOf(
                EmprestimoSpecs.leitorIgual(leitorId), EmprestimoSpecs.statusIgual(status));
        return emprestimoRepository.findAll(filtro, pageable)
                .map(emprestimo -> EmprestimoResponse.de(emprestimo, hoje));
    }

    public Page<EmprestimoResponse> listarAtrasados(Pageable pageable) {
        LocalDate hoje = LocalDate.now(clock);
        return emprestimoRepository.findByStatusAndDataPrevistaDevolucaoBefore(StatusEmprestimo.ATIVO, hoje, pageable)
                .map(emprestimo -> EmprestimoResponse.de(emprestimo, hoje));
    }

    public EmprestimoResponse buscarPorId(Long id) {
        return EmprestimoResponse.de(buscarEmprestimo(id), LocalDate.now(clock));
    }

    /** Operação atômica: registrar a devolução, calcular a multa e devolver o exemplar ao acervo. */
    @Transactional
    public EmprestimoResponse devolver(Long id) {
        Emprestimo emprestimo = buscarEmprestimo(id);
        if (!emprestimo.estaAtivo()) {
            throw new RegraNegocioException("O empréstimo " + id + " já foi devolvido");
        }
        PoliticaEmprestimo politica = politicas.get(emprestimo.getLeitor().getTipo());
        LocalDate hoje = LocalDate.now(clock);
        long diasAtraso = Math.max(0, ChronoUnit.DAYS.between(emprestimo.getDataPrevistaDevolucao(), hoje));

        emprestimo.registrarDevolucao(hoje, politica.calcularMulta(diasAtraso));
        emprestimo.getLivro().devolverExemplar();
        return EmprestimoResponse.de(emprestimo, hoje);
    }

    private Emprestimo buscarEmprestimo(Long id) {
        return emprestimoRepository.findDetalhadoById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empréstimo " + id + " não encontrado"));
    }

    private Leitor buscarLeitor(Long id) {
        return leitorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Leitor " + id + " não encontrado"));
    }
}
