-- V2__dados_iniciais.sql
-- Carga inicial (antes feita em Java com @PostConstruct). As datas dos empréstimos são
-- relativas a CURRENT_DATE para que, em qualquer dia em que o banco for criado,
-- exista um empréstimo ativo e atrasado e outro já devolvido com multa.

INSERT INTO categoria (nome, descricao) VALUES
    ('Programação', 'Linguagens, boas práticas e design de código'),
    ('Engenharia de Software', 'Processos, requisitos, arquitetura e qualidade'),
    ('Algoritmos', 'Estruturas de dados e análise de algoritmos'),
    ('Banco de Dados', 'Modelagem, SQL e sistemas gerenciadores');

INSERT INTO autor (nome, nacionalidade) VALUES
    ('Robert C. Martin', 'Americana'),
    ('Eric Evans', 'Americana'),
    ('Martin Fowler', 'Britânica'),
    ('Aditya Bhargava', 'Indiana'),
    ('Andrew Hunt', 'Americana'),
    ('David Thomas', 'Britânica'),
    ('Ian Sommerville', 'Britânica'),
    ('Ramez Elmasri', 'Egípcia');

INSERT INTO livro (titulo, isbn, ano_publicacao, quantidade_total, quantidade_disponivel, categoria_id) VALUES
    ('Código Limpo', '9788576082675', 2009, 3, 2, (SELECT id FROM categoria WHERE nome = 'Programação')),
    ('Domain-Driven Design', '9788550800653', 2016, 2, 1, (SELECT id FROM categoria WHERE nome = 'Programação')),
    ('Refatoração', '9788575227244', 2020, 2, 2, (SELECT id FROM categoria WHERE nome = 'Programação')),
    ('Entendendo Algoritmos', '9788575225639', 2017, 4, 4, (SELECT id FROM categoria WHERE nome = 'Algoritmos')),
    ('O Programador Pragmático', '9788577807000', 2010, 2, 2,
        (SELECT id FROM categoria WHERE nome = 'Engenharia de Software')),
    ('Engenharia de Software', '9788543024974', 2018, 3, 3,
        (SELECT id FROM categoria WHERE nome = 'Engenharia de Software')),
    ('Sistemas de Banco de Dados', '9788579360855', 2011, 1, 1,
        (SELECT id FROM categoria WHERE nome = 'Banco de Dados'));

INSERT INTO livro_autor (livro_id, autor_id) VALUES
    ((SELECT id FROM livro WHERE isbn = '9788576082675'), (SELECT id FROM autor WHERE nome = 'Robert C. Martin')),
    ((SELECT id FROM livro WHERE isbn = '9788550800653'), (SELECT id FROM autor WHERE nome = 'Eric Evans')),
    ((SELECT id FROM livro WHERE isbn = '9788575227244'), (SELECT id FROM autor WHERE nome = 'Martin Fowler')),
    ((SELECT id FROM livro WHERE isbn = '9788575225639'), (SELECT id FROM autor WHERE nome = 'Aditya Bhargava')),
    ((SELECT id FROM livro WHERE isbn = '9788577807000'), (SELECT id FROM autor WHERE nome = 'Andrew Hunt')),
    ((SELECT id FROM livro WHERE isbn = '9788577807000'), (SELECT id FROM autor WHERE nome = 'David Thomas')),
    ((SELECT id FROM livro WHERE isbn = '9788543024974'), (SELECT id FROM autor WHERE nome = 'Ian Sommerville')),
    ((SELECT id FROM livro WHERE isbn = '9788579360855'), (SELECT id FROM autor WHERE nome = 'Ramez Elmasri'));

INSERT INTO leitor (nome, email, tipo, logradouro, cidade, uf, cep) VALUES
    ('Ana Souza', 'ana.souza@campus.edu.br', 'ALUNO', 'Rua Bernardino Monteiro, 120', 'Santa Teresa', 'ES', '29650000'),
    ('Bruno Costa', 'bruno.costa@campus.edu.br', 'ALUNO', 'Rua Coronel Bonfim Júnior, 45', 'Santa Teresa', 'ES', '29650000'),
    ('Carlos Lima', 'carlos.lima@campus.edu.br', 'PROFESSOR', 'Avenida Jerônimo Vervloet, 300', 'Santa Teresa', 'ES', '29650000'),
    ('Daniela Rocha', 'daniela.rocha@campus.edu.br', 'PROFESSOR', 'Rua São Lourenço, 80', 'Colatina', 'ES', '29700010');

-- 1) ATIVO e ATRASADO: aluna, prazo de 7 dias vencido há 8 dias
INSERT INTO emprestimo (livro_id, leitor_id, data_emprestimo, data_prevista_devolucao, data_devolucao, multa, status)
VALUES ((SELECT id FROM livro WHERE isbn = '9788576082675'), (SELECT id FROM leitor WHERE email = 'ana.souza@campus.edu.br'),
        DATEADD('DAY', -15, CURRENT_DATE), DATEADD('DAY', -8, CURRENT_DATE), NULL, 0.00, 'ATIVO');

-- 2) DEVOLVIDO COM MULTA: professor devolveu 4 dias atrasado (4 x R$ 0,50)
INSERT INTO emprestimo (livro_id, leitor_id, data_emprestimo, data_prevista_devolucao, data_devolucao, multa, status)
VALUES ((SELECT id FROM livro WHERE isbn = '9788575225639'), (SELECT id FROM leitor WHERE email = 'carlos.lima@campus.edu.br'),
        DATEADD('DAY', -30, CURRENT_DATE), DATEADD('DAY', -16, CURRENT_DATE), DATEADD('DAY', -12, CURRENT_DATE), 2.00, 'DEVOLVIDO');

-- 3) ATIVO dentro do prazo
INSERT INTO emprestimo (livro_id, leitor_id, data_emprestimo, data_prevista_devolucao, data_devolucao, multa, status)
VALUES ((SELECT id FROM livro WHERE isbn = '9788550800653'), (SELECT id FROM leitor WHERE email = 'bruno.costa@campus.edu.br'),
        DATEADD('DAY', -2, CURRENT_DATE), DATEADD('DAY', 5, CURRENT_DATE), NULL, 0.00, 'ATIVO');

-- 4) DEVOLVIDO no prazo, sem multa
INSERT INTO emprestimo (livro_id, leitor_id, data_emprestimo, data_prevista_devolucao, data_devolucao, multa, status)
VALUES ((SELECT id FROM livro WHERE isbn = '9788576082675'), (SELECT id FROM leitor WHERE email = 'daniela.rocha@campus.edu.br'),
        DATEADD('DAY', -40, CURRENT_DATE), DATEADD('DAY', -26, CURRENT_DATE), DATEADD('DAY', -27, CURRENT_DATE), 0.00, 'DEVOLVIDO');

-- 5) DEVOLVIDO COM MULTA: aluna devolveu 3 dias atrasado (3 x R$ 1,00)
INSERT INTO emprestimo (livro_id, leitor_id, data_emprestimo, data_prevista_devolucao, data_devolucao, multa, status)
VALUES ((SELECT id FROM livro WHERE isbn = '9788575227244'), (SELECT id FROM leitor WHERE email = 'ana.souza@campus.edu.br'),
        DATEADD('DAY', -60, CURRENT_DATE), DATEADD('DAY', -53, CURRENT_DATE), DATEADD('DAY', -50, CURRENT_DATE), 3.00, 'DEVOLVIDO');
