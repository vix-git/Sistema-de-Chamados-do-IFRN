package br.edu.ifrn.chamados.exception;

public class EmailDuplicadoException extends RegraNegocioException {
    public EmailDuplicadoException(String email) {
        super("Já existe um usuário cadastrado com o email " + email + ".");
    }
}
