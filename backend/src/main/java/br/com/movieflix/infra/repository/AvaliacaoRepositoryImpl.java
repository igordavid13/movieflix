package br.com.movieflix.infra.repository;

import java.util.List;

import br.com.movieflix.domain.entity.Avaliacao;
import br.com.movieflix.domain.repository.AvaliacaoRepository;
import br.com.movieflix.infra.persistence.entity.Filme;
import br.com.movieflix.infra.persistence.entity.Usuario;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class AvaliacaoRepositoryImpl implements AvaliacaoRepository,
        PanacheRepository<br.com.movieflix.infra.persistence.entity.Avaliacao> {

    @Override
    public Avaliacao salvar(Avaliacao avaliacao) {
        var entity = new br.com.movieflix.infra.persistence.entity.Avaliacao();
        entity.usuario = getEntityManager().getReference(Usuario.class, avaliacao.usuarioId());
        entity.filme = getEntityManager().getReference(Filme.class, avaliacao.filmeId());
        entity.nota = avaliacao.nota();
        entity.dataAvaliacao = avaliacao.dataAvaliacao();
        persist(entity);
        return converter(entity);
    }

    @Override
    public List<Avaliacao> listar() {
        return listAll(Sort.by("id")).stream().map(AvaliacaoRepositoryImpl::converter).toList();
    }

    @Override
    public List<Avaliacao> listarPorFilme(Long filmeId) {
        return list("filme.id", Sort.by("id"), filmeId).stream()
                .map(AvaliacaoRepositoryImpl::converter).toList();
    }

    private static Avaliacao converter(br.com.movieflix.infra.persistence.entity.Avaliacao entity) {
        return new Avaliacao(entity.id, entity.usuario.id, entity.filme.id, entity.nota, entity.dataAvaliacao);
    }
}
