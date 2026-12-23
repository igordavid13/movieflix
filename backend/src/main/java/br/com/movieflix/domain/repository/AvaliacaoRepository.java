package br.com.movieflix.domain.repository;

import java.util.List;

import br.com.movieflix.domain.entity.Avaliacao;

public interface AvaliacaoRepository {
    Avaliacao salvar(Avaliacao avaliacao);
    List<Avaliacao> listar();
    List<Avaliacao> listarPorFilme(Long filmeId);
}
