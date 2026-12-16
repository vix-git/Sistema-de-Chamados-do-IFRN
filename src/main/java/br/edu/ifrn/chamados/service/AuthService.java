package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.LoginRequest;
import br.edu.ifrn.chamados.dto.LoginResponse;
import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.security.JwtService;
import br.edu.ifrn.chamados.security.Senhas;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authentication;
    private final JwtService jwt;
    private final Senhas senhas;

    public AuthService(AuthenticationManager authentication, JwtService jwt, Senhas senhas) {
        this.authentication = authentication;
        this.jwt = jwt;
        this.senhas = senhas;
    }

    public LoginResponse login(LoginRequest request) {
        senhas.validarFormato(request.senha());
        var credencial = UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.senha());
        Usuario usuario = (Usuario) authentication.authenticate(credencial).getPrincipal();
        return new LoginResponse(jwt.emitir(usuario), "Bearer");
    }
}
