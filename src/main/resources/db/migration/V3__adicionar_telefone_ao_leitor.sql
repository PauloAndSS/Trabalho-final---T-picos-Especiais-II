-- V3__adicionar_telefone_ao_leitor.sql
-- Evolução do esquema: o leitor passa a ter um telefone de contato (opcional).
-- A coluna é anulável para não quebrar as linhas que já existem.

ALTER TABLE leitor ADD COLUMN telefone VARCHAR(11);

UPDATE leitor SET telefone = '27999990001' WHERE email = 'ana.souza@campus.edu.br';
UPDATE leitor SET telefone = '27999990003' WHERE email = 'carlos.lima@campus.edu.br';
