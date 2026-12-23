package br.com.movieflix.infra.validation;

import br.com.movieflix.domain.usecase.ValidadorEmail;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Email;

@ApplicationScoped
public class ValidadorEmailBeanValidation implements ValidadorEmail {
    private final Validator validator;

    public ValidadorEmailBeanValidation(Validator validator) {
        this.validator = validator;
    }

    @Override
    public boolean valido(String email) {
        return validator.validateValue(EmailConstraint.class, "email", email).isEmpty();
    }

    public static class EmailConstraint {
        @Email
        String email;
    }
}
