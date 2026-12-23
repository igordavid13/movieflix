package br.com.movieflix.infra.repository;

import java.util.List;
import java.util.Optional;

import br.com.movieflix.domain.entity.Filme;
import br.com.movieflix.domain.repository.FilmeRepository;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class FilmeRepositoryImpl implements FilmeRepository,
        PanacheRepository<br.com.movieflix.infra.persistence.entity.Filme> {

    @Override
    public Filme salvar(Filme filme) {
        var entity = new br.com.movieflix.infra.persistence.entity.Filme();
        entity.titulo = filme.titulo();
        entity.genero = filme.genero();
        entity.ano = filme.ano();
        persist(entity);
        return converter(entity);
    }

    @Override
    public List<Filme> listar() {
        return listAll(Sort.by("id")).stream().map(FilmeRepositoryImpl::converter).toList();
    }

    @Override
    public Optional<Filme> buscarPorId(Long id) {
        return findByIdOptional(id).map(FilmeRepositoryImpl::converter);
    }

    private static Filme converter(br.com.movieflix.infra.persistence.entity.Filme entity) {
        return new Filme(entity.id, entity.titulo, entity.genero, entity.ano);
    }
}
