package br.edu.ifes.biblioteca.model;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class Leitor {

    private Long id;
    private String nome;
    private String email;
    private TipoLeitor tipo;
}
