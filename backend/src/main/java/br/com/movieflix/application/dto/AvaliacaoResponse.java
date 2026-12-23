package br.com.movieflix.application.dto;

import java.time.LocalDateTime;

import br.com.movieflix.domain.entity.Avaliacao;

public record AvaliacaoResponse(Long id, Long usuarioId, Long filmeId, Integer nota, LocalDateTime dataAvaliacao) {
    public static AvaliacaoResponse from(Avaliacao avaliacao) {
        return new AvaliacaoResponse(avaliacao.id(), avaliacao.usuarioId(), avaliacao.filmeId(),
                avaliacao.nota(), avaliacao.dataAvaliacao());
    }
}
