package br.com.movieflix.application.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FilmeRequest(
        @NotBlank @Size(max = 200) String titulo,
        @NotBlank @Size(max = 50) String genero,
        @NotNull @Min(1888) @Max(2100) Integer ano) {
}
