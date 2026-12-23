package br.com.movieflix.domain.usecase;

import java.util.List;

import br.com.movieflix.domain.entity.Usuario;
import br.com.movieflix.domain.exception.CampoInvalidoException;
import br.com.movieflix.domain.repository.UsuarioRepository;

public class UsuarioService {
    private final UsuarioRepository repository;
    private final ValidadorEmail validadorEmail;

    public UsuarioService(UsuarioRepository repository, ValidadorEmail validadorEmail) {
        this.repository = repository;
        this.validadorEmail = validadorEmail;
    }

    public Usuario criar(String nome, String email, String pais, Integer idade) {
        Validacao.texto(nome, 100, "nome");
        Validacao.texto(email, 150, "email");
        if (!validadorEmail.valido(email)) {
            throw new CampoInvalidoException("email inválido");
        }
        Validacao.texto(pais, 60, "pais");
        Validacao.intervalo(idade, 1, 120, "idade");
        return repository.salvar(new Usuario(null, nome, email, pais, idade));
    }

    public List<Usuario> listar() {
        return repository.listar();
    }
}
