package br.edu.ifes.biblioteca.service;

import br.edu.ifes.biblioteca.dto.LeitorRequest;
import br.edu.ifes.biblioteca.dto.LeitorResponse;
import br.edu.ifes.biblioteca.exception.RecursoNaoEncontradoException;
import br.edu.ifes.biblioteca.exception.RegraNegocioException;
import br.edu.ifes.biblioteca.model.Leitor;
import br.edu.ifes.biblioteca.model.TipoLeitor;
import br.edu.ifes.biblioteca.repository.EmprestimoRepository;
import br.edu.ifes.biblioteca.repository.LeitorRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LeitorService {

    private final LeitorRepository leitorRepository;
    private final EmprestimoRepository emprestimoRepository;

    public LeitorResponse cadastrar(LeitorRequest request) {
        if (leitorRepository.existsByEmail(request.email())) {
            throw new RegraNegocioException("Já existe um leitor com o e-mail " + request.email());
        }
        Leitor leitor = new Leitor(null, request.nome(), request.email(), request.tipo());
        return toResponse(leitorRepository.save(leitor));
    }

    public List<LeitorResponse> listar(TipoLeitor tipo) {
        return leitorRepository.findAll().stream()
                .filter(leitor -> tipo == null || leitor.getTipo() == tipo)
                .map(this::toResponse)
                .toList();
    }

    public LeitorResponse buscarPorId(Long id) {
        return toResponse(buscarLeitor(id));
    }

    public LeitorResponse atualizar(Long id, LeitorRequest request) {
        Leitor leitor = buscarLeitor(id);
        if (leitorRepository.existsByEmailAndIdNot(request.email(), id)) {
            throw new RegraNegocioException("Já existe um leitor com o e-mail " + request.email());
        }
        leitor.setNome(request.nome());
        leitor.setEmail(request.email());
        leitor.setTipo(request.tipo());
        return toResponse(leitorRepository.save(leitor));
    }

    public void remover(Long id) {
        buscarLeitor(id);
        if (emprestimoRepository.existsByLeitorIdAndDataDevolucaoIsNull(id)) {
            throw new RegraNegocioException("O leitor possui empréstimo ativo e não pode ser removido");
        }
        leitorRepository.deleteById(id);
    }

    private Leitor buscarLeitor(Long id) {
        return leitorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Leitor " + id + " não encontrado"));
    }

    private LeitorResponse toResponse(Leitor leitor) {
        return new LeitorResponse(leitor.getId(), leitor.getNome(), leitor.getEmail(), leitor.getTipo());
    }
}
