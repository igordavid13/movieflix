package br.com.movieflix.infra.repository;

import java.util.List;
import java.util.Optional;

import br.com.movieflix.domain.entity.Usuario;
import br.com.movieflix.domain.repository.UsuarioRepository;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class UsuarioRepositoryImpl implements UsuarioRepository,
        PanacheRepository<br.com.movieflix.infra.persistence.entity.Usuario> {

    @Override
    public Usuario salvar(Usuario usuario) {
        var entity = new br.com.movieflix.infra.persistence.entity.Usuario();
        entity.nome = usuario.nome();
        entity.email = usuario.email();
        entity.pais = usuario.pais();
        entity.idade = usuario.idade();
        persist(entity);
        return converter(entity);
    }

    @Override
    public List<Usuario> listar() {
        return listAll(Sort.by("id")).stream().map(UsuarioRepositoryImpl::converter).toList();
    }

    @Override
    public Optional<Usuario> buscarPorId(Long id) {
        return findByIdOptional(id).map(UsuarioRepositoryImpl::converter);
    }

    private static Usuario converter(br.com.movieflix.infra.persistence.entity.Usuario entity) {
        return new Usuario(entity.id, entity.nome, entity.email, entity.pais, entity.idade);
    }
}
