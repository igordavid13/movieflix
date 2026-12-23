package br.com.movieflix.domain.repository;

import java.util.List;
import java.util.Optional;

import br.com.movieflix.domain.entity.Filme;

public interface FilmeRepository {
    Filme salvar(Filme filme);
    List<Filme> listar();
    Optional<Filme> buscarPorId(Long id);
}
