package br.com.movieflix.application.controller;

import java.util.List;

import br.com.movieflix.application.dto.AvaliacaoRequest;
import br.com.movieflix.application.dto.AvaliacaoResponse;
import br.com.movieflix.domain.usecase.AvaliacaoService;

import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

@Path("/avaliacoes")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AvaliacaoResource {
    private final AvaliacaoService avaliacoes;

    public AvaliacaoResource(AvaliacaoService avaliacoes) {
        this.avaliacoes = avaliacoes;
    }

    @POST
    @Transactional
    public Response criar(@Valid AvaliacaoRequest request, @Context UriInfo uriInfo) {
        AvaliacaoResponse avaliacao = AvaliacaoResponse.from(
                avaliacoes.criar(request.usuarioId(), request.filmeId(), request.nota()));
        return Response.created(uriInfo.getAbsolutePathBuilder().path(avaliacao.id().toString()).build())
                .entity(avaliacao).build();
    }

    @GET
    public List<AvaliacaoResponse> listar() {
        return avaliacoes.listar().stream().map(AvaliacaoResponse::from).toList();
    }
}
