package br.edu.ifes.biblioteca.dto;

import br.edu.ifes.biblioteca.model.Endereco;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EnderecoDto(

        @NotBlank(message = "O logradouro é obrigatório")
        @Size(max = 150, message = "O logradouro deve ter até 150 caracteres")
        String logradouro,

        @NotBlank(message = "A cidade é obrigatória")
        @Size(max = 80, message = "A cidade deve ter até 80 caracteres")
        String cidade,

        @NotBlank(message = "A UF é obrigatória")
        @Pattern(regexp = "[A-Z]{2}", message = "A UF deve ter 2 letras maiúsculas")
        String uf,

        @NotBlank(message = "O CEP é obrigatório")
        @Pattern(regexp = "\\d{8}", message = "O CEP deve ter 8 dígitos, sem traço")
        String cep
) {

    public static EnderecoDto de(Endereco endereco) {
        return new EnderecoDto(endereco.getLogradouro(), endereco.getCidade(), endereco.getUf(), endereco.getCep());
    }

    public Endereco paraEntidade() {
        return new Endereco(logradouro, cidade, uf, cep);
    }
}
