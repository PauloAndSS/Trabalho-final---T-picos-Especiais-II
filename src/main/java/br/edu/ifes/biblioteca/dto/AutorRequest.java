package br.edu.ifes.biblioteca.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AutorRequest(

        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 100, message = "O nome deve ter até 100 caracteres")
        String nome,

        @Size(max = 60, message = "A nacionalidade deve ter até 60 caracteres")
        String nacionalidade
) {
}
