package br.edu.ifes.biblioteca.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoriaRequest(

        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 60, message = "O nome deve ter até 60 caracteres")
        String nome,

        @Size(max = 255, message = "A descrição deve ter até 255 caracteres")
        String descricao
) {
}
