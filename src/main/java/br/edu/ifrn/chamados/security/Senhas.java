package br.edu.ifrn.chamados.security;

import br.edu.ifrn.chamados.exception.ParametroInvalidoException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class Senhas {

    private final BCryptPasswordEncoder encoder;

    public Senhas(BCryptPasswordEncoder encoder) {
        this.encoder = encoder;
    }

    public String codificar(String senha) {
        validarFormato(senha);
        if (senha.isBlank() || senha.length() < 8) {
            throw new ParametroInvalidoException("A senha deve conter pelo menos 8 caracteres.");
        }
        return encoder.encode(senha);
    }

    public void validarFormato(String senha) {
        if (senha.getBytes(StandardCharsets.UTF_8).length > 72 || senha.indexOf(0) >= 0) {
            throw new ParametroInvalidoException("A senha deve ter até 72 bytes e não pode conter caracteres nulos.");
        }
    }
}
