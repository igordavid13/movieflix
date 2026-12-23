package br.com.movieflix.domain.entity;

import java.time.LocalDateTime;

public record Avaliacao(Long id, Long usuarioId, Long filmeId, Integer nota, LocalDateTime dataAvaliacao) {
}
