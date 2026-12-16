package br.edu.ifrn.chamados.config;

import br.edu.ifrn.chamados.mapper.TextoMapper;
import br.edu.ifrn.chamados.model.TipoUsuario;
import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import br.edu.ifrn.chamados.security.Senhas;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdministradorInicial implements CommandLineRunner {

    private final UsuarioRepository usuarios;
    private final Senhas senhas;
    private final String email;
    private final String senha;

    public AdministradorInicial(UsuarioRepository usuarios, Senhas senhas,
                                @Value("${app.admin.email}") String email,
                                @Value("${app.admin.senha}") String senha) {
        this.usuarios = usuarios;
        this.senhas = senhas;
        this.email = TextoMapper.normalizarEmail(email);
        this.senha = senha;
    }

    @Override
    @Transactional
    public void run(String... args) {
        var existente = usuarios.findByEmailIgnoreCase(email);
        if (existente.isPresent()) {
            if (existente.get().getTipo() != TipoUsuario.ADMIN) {
                throw new IllegalStateException("ADMIN_EMAIL já pertence a um usuário sem perfil de administrador.");
            }
            return;
        }
        Usuario admin = new Usuario();
        admin.setEmail(email);
        admin.setNome("Administrador");
        admin.setMatricula("ADMIN");
        admin.setTipo(TipoUsuario.ADMIN);
        admin.setSenha(senhas.codificar(senha));
        admin.setAtivo(true);
        usuarios.save(admin);
    }
}
