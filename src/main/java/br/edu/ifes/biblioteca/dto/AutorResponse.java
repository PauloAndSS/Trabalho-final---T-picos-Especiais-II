package br.edu.ifes.biblioteca.dto;

import br.edu.ifes.biblioteca.model.Autor;

public record AutorResponse(Long id, String nome, String nacionalidade) {

    public static AutorResponse de(Autor autor) {
        return new AutorResponse(autor.getId(), autor.getNome(), autor.getNacionalidade());
    }
}
