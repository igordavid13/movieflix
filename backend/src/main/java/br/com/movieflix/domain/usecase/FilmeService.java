package br.com.movieflix.domain.usecase;

import java.util.List;

import br.com.movieflix.domain.entity.Filme;
import br.com.movieflix.domain.exception.RecursoNaoEncontradoException;
import br.com.movieflix.domain.repository.FilmeRepository;

public class FilmeService {
    private final FilmeRepository repository;

    public FilmeService(FilmeRepository repository) {
        this.repository = repository;
    }

    public Filme criar(String titulo, String genero, Integer ano) {
        Validacao.texto(titulo, 200, "titulo");
        Validacao.texto(genero, 50, "genero");
        Validacao.intervalo(ano, 1888, 2100, "ano");
        return repository.salvar(new Filme(null, titulo, genero, ano));
    }

    public List<Filme> listar() {
        return repository.listar();
    }

    public Filme buscarPorId(Long id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Filme " + id + " não encontrado"));
    }
}
