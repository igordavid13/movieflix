package br.com.movieflix.application.producer;

import br.com.movieflix.domain.repository.AvaliacaoRepository;
import br.com.movieflix.domain.repository.FilmeRepository;
import br.com.movieflix.domain.repository.UsuarioRepository;
import br.com.movieflix.domain.usecase.AvaliacaoService;
import br.com.movieflix.domain.usecase.FilmeService;
import br.com.movieflix.domain.usecase.UsuarioService;
import br.com.movieflix.domain.usecase.ValidadorEmail;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

@ApplicationScoped
public class ServiceProducer {
    @Produces
    @ApplicationScoped
    FilmeService filmes(FilmeRepository repository) {
        return new FilmeService(repository);
    }

    @Produces
    @ApplicationScoped
    UsuarioService usuarios(UsuarioRepository repository, ValidadorEmail validadorEmail) {
        return new UsuarioService(repository, validadorEmail);
    }

    @Produces
    @ApplicationScoped
    AvaliacaoService avaliacoes(AvaliacaoRepository avaliacoes, UsuarioRepository usuarios, FilmeRepository filmes) {
        return new AvaliacaoService(avaliacoes, usuarios, filmes);
    }
}
