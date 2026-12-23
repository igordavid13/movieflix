package br.com.movieflix;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import br.com.movieflix.domain.entity.Avaliacao;
import br.com.movieflix.domain.entity.Filme;
import br.com.movieflix.domain.entity.Usuario;
import br.com.movieflix.domain.repository.AvaliacaoRepository;
import br.com.movieflix.domain.repository.FilmeRepository;
import br.com.movieflix.domain.repository.UsuarioRepository;
import br.com.movieflix.domain.usecase.AvaliacaoService;
import br.com.movieflix.domain.usecase.UsuarioService;
import br.com.movieflix.domain.usecase.ValidadorEmail;

class AvaliacaoServiceTest {
    @Test
    void salvaAvaliacaoValida() {
        AvaliacaoRepository avaliacoes = Mockito.mock(AvaliacaoRepository.class);
        UsuarioRepository usuarios = Mockito.mock(UsuarioRepository.class);
        FilmeRepository filmes = Mockito.mock(FilmeRepository.class);
        var service = new AvaliacaoService(avaliacoes, usuarios, filmes);
        when(usuarios.buscarPorId(1L)).thenReturn(Optional.of(new Usuario(1L, "Ana", "ana@exemplo.com", "Brasil", 28)));
        when(filmes.buscarPorId(2L)).thenReturn(Optional.of(new Filme(2L, "Matrix", "Ficcao", 1999)));
        when(avaliacoes.salvar(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Avaliacao resposta = service.criar(1L, 2L, 5);

        ArgumentCaptor<Avaliacao> captor = ArgumentCaptor.forClass(Avaliacao.class);
        verify(avaliacoes).salvar(captor.capture());
        assertEquals(1L, captor.getValue().usuarioId());
        assertEquals(2L, captor.getValue().filmeId());
        assertEquals(5, captor.getValue().nota());
        assertNotNull(resposta.dataAvaliacao());
    }

    @Test
    void rejeitaNotaInvalidaSemAcessarPersistencia() {
        AvaliacaoRepository avaliacoes = Mockito.mock(AvaliacaoRepository.class);
        UsuarioRepository usuarios = Mockito.mock(UsuarioRepository.class);
        FilmeRepository filmes = Mockito.mock(FilmeRepository.class);
        var service = new AvaliacaoService(avaliacoes, usuarios, filmes);

        assertThrows(IllegalArgumentException.class, () -> service.criar(1L, 2L, 6));
        verifyNoInteractions(avaliacoes, usuarios, filmes);
    }

    @Test
    void rejeitaEmailInvalidoNoDominio() {
        UsuarioRepository usuarios = Mockito.mock(UsuarioRepository.class);
        ValidadorEmail email = Mockito.mock(ValidadorEmail.class);
        var service = new UsuarioService(usuarios, email);
        when(email.valido("invalido@")).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> service.criar("Ana", "invalido@", "Brasil", 28));
        verifyNoInteractions(usuarios);
    }
}
