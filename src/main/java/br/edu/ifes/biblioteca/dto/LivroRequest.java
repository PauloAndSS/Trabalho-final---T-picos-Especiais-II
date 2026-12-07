package br.edu.ifes.biblioteca.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record LivroRequest(

        @NotBlank(message = "O título é obrigatório")
        @Size(max = 150, message = "O título deve ter até 150 caracteres")
        String titulo,

        @NotBlank(message = "O ISBN é obrigatório")
        @Pattern(regexp = "\\d{13}", message = "O ISBN deve ter 13 dígitos")
        String isbn,

        @NotNull(message = "O ano de publicação é obrigatório")
        @Min(value = 1450, message = "O ano de publicação deve ser a partir de 1450")
        Integer anoPublicacao,

        @NotNull(message = "A quantidade é obrigatória")
        @Positive(message = "A quantidade deve ser maior que zero")
        Integer quantidadeTotal,

        @NotNull(message = "A categoria é obrigatória")
        @Positive(message = "O id da categoria deve ser maior que zero")
        Long categoriaId,

        @NotEmpty(message = "O livro deve ter pelo menos um autor")
        List<@NotNull(message = "O id do autor é obrigatório")
             @Positive(message = "O id do autor deve ser maior que zero") Long> autoresIds
) {
}
