package br.com.movieflix.application.controller;

import java.util.List;

import br.com.movieflix.application.dto.AvaliacaoResponse;
import br.com.movieflix.application.dto.FilmeRequest;
import br.com.movieflix.application.dto.FilmeResponse;
import br.com.movieflix.domain.usecase.AvaliacaoService;
import br.com.movieflix.domain.usecase.FilmeService;

import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

@Path("/filmes")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class FilmeResource {
    private final FilmeService filmes;
    private final AvaliacaoService avaliacoes;

    public FilmeResource(FilmeService filmes, AvaliacaoService avaliacoes) {
        this.filmes = filmes;
        this.avaliacoes = avaliacoes;
    }

    @POST
    @Transactional
    public Response criar(@Valid FilmeRequest request, @Context UriInfo uriInfo) {
        FilmeResponse filme = FilmeResponse.from(filmes.criar(request.titulo(), request.genero(), request.ano()));
        return Response.created(uriInfo.getAbsolutePathBuilder().path(filme.id().toString()).build())
                .entity(filme).build();
    }

    @GET
    public List<FilmeResponse> listar() {
        return filmes.listar().stream().map(FilmeResponse::from).toList();
    }

    @GET
    @Path("/{id}")
    public FilmeResponse buscarPorId(@PathParam("id") Long id) {
        return FilmeResponse.from(filmes.buscarPorId(id));
    }

    @GET
    @Path("/{id}/avaliacoes")
    public List<AvaliacaoResponse> listarAvaliacoes(@PathParam("id") Long id) {
        return avaliacoes.listarPorFilme(id).stream().map(AvaliacaoResponse::from).toList();
    }
}
