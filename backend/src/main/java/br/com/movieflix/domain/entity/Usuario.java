package br.com.movieflix.domain.entity;

public record Usuario(Long id, String nome, String email, String pais, Integer idade) {
}
