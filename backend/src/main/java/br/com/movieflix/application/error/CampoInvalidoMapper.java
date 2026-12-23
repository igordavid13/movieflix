package br.com.movieflix.application.error;

import br.com.movieflix.application.dto.ErroResponse;
import br.com.movieflix.domain.exception.CampoInvalidoException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class CampoInvalidoMapper implements ExceptionMapper<CampoInvalidoException> {
    @Override
    public Response toResponse(CampoInvalidoException exception) {
        return Response.status(Response.Status.BAD_REQUEST)
                .type(MediaType.APPLICATION_JSON_TYPE)
                .entity(new ErroResponse(400, exception.getMessage()))
                .build();
    }
}
