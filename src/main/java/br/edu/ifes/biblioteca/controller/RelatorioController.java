package br.edu.ifes.biblioteca.controller;

import br.edu.ifes.biblioteca.dto.LivroRanking;
import br.edu.ifes.biblioteca.service.RelatorioService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/relatorios")
@RequiredArgsConstructor
public class RelatorioController {

    private final RelatorioService relatorioService;

    @GetMapping("/livros-mais-emprestados")
    public List<LivroRanking> livrosMaisEmprestados(
            @RequestParam(defaultValue = "5")
            @Min(value = 1, message = "O limite deve ser no mínimo 1")
            @Max(value = 100, message = "O limite deve ser no máximo 100") int limite) {
        return relatorioService.livrosMaisEmprestados(limite);
    }
}
