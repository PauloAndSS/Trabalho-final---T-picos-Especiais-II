package br.edu.ifes.biblioteca.dto;

import br.edu.ifes.biblioteca.model.Leitor;
import br.edu.ifes.biblioteca.model.TipoLeitor;
import java.time.LocalDateTime;

public record LeitorResponse(
        Long id,
        String nome,
        String email,
        TipoLeitor tipo,
        String telefone,
        EnderecoDto endereco,
        LocalDateTime criadoEm
) {

    public static LeitorResponse de(Leitor leitor) {
        return new LeitorResponse(leitor.getId(), leitor.getNome(), leitor.getEmail(), leitor.getTipo(),
                leitor.getTelefone(), EnderecoDto.de(leitor.getEndereco()), leitor.getCriadoEm());
    }
}
