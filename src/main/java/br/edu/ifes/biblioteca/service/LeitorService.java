package br.edu.ifes.biblioteca.service;

import br.edu.ifes.biblioteca.dto.LeitorRequest;
import br.edu.ifes.biblioteca.dto.LeitorResponse;
import br.edu.ifes.biblioteca.exception.RecursoNaoEncontradoException;
import br.edu.ifes.biblioteca.exception.RegraNegocioException;
import br.edu.ifes.biblioteca.model.Leitor;
import br.edu.ifes.biblioteca.model.StatusEmprestimo;
import br.edu.ifes.biblioteca.model.TipoLeitor;
import br.edu.ifes.biblioteca.repository.EmprestimoRepository;
import br.edu.ifes.biblioteca.repository.LeitorRepository;
import br.edu.ifes.biblioteca.repository.spec.LeitorSpecs;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LeitorService {

    private final LeitorRepository leitorRepository;
    private final EmprestimoRepository emprestimoRepository;

    @Transactional
    public LeitorResponse cadastrar(LeitorRequest request) {
        if (leitorRepository.existsByEmailIgnoreCase(request.email())) {
            throw new RegraNegocioException("Já existe um leitor com o e-mail " + request.email());
        }
        Leitor leitor = new Leitor();
        preencher(leitor, request);
        return LeitorResponse.de(leitorRepository.save(leitor));
    }

    public Page<LeitorResponse> listar(String nome, TipoLeitor tipo, Pageable pageable) {
        Specification<Leitor> filtro = Specification.allOf(LeitorSpecs.nomeContem(nome), LeitorSpecs.tipoIgual(tipo));
        return leitorRepository.findAll(filtro, pageable).map(LeitorResponse::de);
    }

    public LeitorResponse buscarPorId(Long id) {
        return LeitorResponse.de(buscarLeitor(id));
    }

    @Transactional
    public LeitorResponse atualizar(Long id, LeitorRequest request) {
        Leitor leitor = buscarLeitor(id);
        if (leitorRepository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) {
            throw new RegraNegocioException("Já existe um leitor com o e-mail " + request.email());
        }
        preencher(leitor, request);
        return LeitorResponse.de(leitor);
    }

    @Transactional
    public void remover(Long id) {
        Leitor leitor = buscarLeitor(id);
        if (emprestimoRepository.existsByLeitorIdAndStatus(id, StatusEmprestimo.ATIVO)) {
            throw new RegraNegocioException("O leitor possui empréstimo ativo e não pode ser removido");
        }
        leitorRepository.delete(leitor);
        leitorRepository.flush();
    }

    private void preencher(Leitor leitor, LeitorRequest request) {
        leitor.setNome(request.nome().trim());
        leitor.setEmail(request.email().trim().toLowerCase());
        leitor.setTipo(request.tipo());
        leitor.setTelefone(request.telefone());
        leitor.setEndereco(request.endereco().paraEntidade());
    }

    private Leitor buscarLeitor(Long id) {
        return leitorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Leitor " + id + " não encontrado"));
    }
}
