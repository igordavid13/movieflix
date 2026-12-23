package br.com.movieflix.domain.usecase;

import java.time.LocalDateTime;
import java.util.List;

import br.com.movieflix.domain.entity.Avaliacao;
import br.com.movieflix.domain.exception.CampoInvalidoException;
import br.com.movieflix.domain.exception.RecursoNaoEncontradoException;
import br.com.movieflix.domain.repository.AvaliacaoRepository;
import br.com.movieflix.domain.repository.FilmeRepository;
import br.com.movieflix.domain.repository.UsuarioRepository;

public class AvaliacaoService {
    private final AvaliacaoRepository avaliacoes;
    private final UsuarioRepository usuarios;
    private final FilmeRepository filmes;

    public AvaliacaoService(AvaliacaoRepository avaliacoes, UsuarioRepository usuarios, FilmeRepository filmes) {
        this.avaliacoes = avaliacoes;
        this.usuarios = usuarios;
        this.filmes = filmes;
    }

    public Avaliacao criar(Long usuarioId, Long filmeId, Integer nota) {
        if (usuarioId == null || filmeId == null) {
            throw new CampoInvalidoException("Usuário e filme são obrigatórios");
        }
        Validacao.intervalo(nota, 1, 5, "nota");
        usuarios.buscarPorId(usuarioId).orElseThrow(
                () -> new RecursoNaoEncontradoException("Usuário " + usuarioId + " não encontrado"));
        filmes.buscarPorId(filmeId).orElseThrow(
                () -> new RecursoNaoEncontradoException("Filme " + filmeId + " não encontrado"));
        return avaliacoes.salvar(new Avaliacao(null, usuarioId, filmeId, nota, LocalDateTime.now()));
    }

    public List<Avaliacao> listar() {
        return avaliacoes.listar();
    }

    public List<Avaliacao> listarPorFilme(Long filmeId) {
        filmes.buscarPorId(filmeId).orElseThrow(
                () -> new RecursoNaoEncontradoException("Filme " + filmeId + " não encontrado"));
        return avaliacoes.listarPorFilme(filmeId);
    }
}
