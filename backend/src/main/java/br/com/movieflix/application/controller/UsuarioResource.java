package br.com.movieflix.application.controller;

import java.util.List;

import br.com.movieflix.application.dto.UsuarioRequest;
import br.com.movieflix.application.dto.UsuarioResponse;
import br.com.movieflix.domain.usecase.UsuarioService;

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

@Path("/usuarios")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UsuarioResource {
    private final UsuarioService usuarios;

    public UsuarioResource(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @POST
    @Transactional
    public Response criar(@Valid UsuarioRequest request, @Context UriInfo uriInfo) {
        UsuarioResponse usuario = UsuarioResponse.from(
                usuarios.criar(request.nome(), request.email(), request.pais(), request.idade()));
        return Response.created(uriInfo.getAbsolutePathBuilder().path(usuario.id().toString()).build())
                .entity(usuario).build();
    }

    @GET
    public List<UsuarioResponse> listar() {
        return usuarios.listar().stream().map(UsuarioResponse::from).toList();
    }
}
