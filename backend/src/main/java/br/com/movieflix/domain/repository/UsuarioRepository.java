package br.com.movieflix.domain.repository;

import java.util.List;
import java.util.Optional;

import br.com.movieflix.domain.entity.Usuario;

public interface UsuarioRepository {
    Usuario salvar(Usuario usuario);
    List<Usuario> listar();
    Optional<Usuario> buscarPorId(Long id);
}
