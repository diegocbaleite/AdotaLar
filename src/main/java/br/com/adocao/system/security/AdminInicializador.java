package br.com.adocao.system.security;

import br.com.adocao.system.enums.Perfil;
import br.com.adocao.system.model.Usuario;
import br.com.adocao.system.repository.UsuarioRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// O cadastro público sempre cria USUARIO, então o primeiro ADMIN nasce da configuração.
@Slf4j
@Component
public class AdminInicializador implements ApplicationRunner {

    private static final String CPF_ADMIN = "00000000000";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String senha;

    public AdminInicializador(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @Value("${admin.email}") String email,
            @Value("${admin.senha}") String senha) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.senha = senha;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || senha.isBlank() || usuarioRepository.countByPerfilAndAtivoTrue(Perfil.ADMIN) > 0) {
            return;
        }

        // Um conflito aqui não pode impedir a aplicação de subir.
        if (usuarioRepository.existsByEmail(email) || usuarioRepository.existsByCpf(CPF_ADMIN)) {
            log.warn("Não há administrador ativo e o administrador inicial não pôde ser criado: e-mail ou CPF já em uso");
            return;
        }

        Usuario admin = new Usuario();
        admin.setNome("Administrador");
        admin.setEmail(email);
        admin.setCpf(CPF_ADMIN);
        admin.setIdade(18);
        admin.setSenha(passwordEncoder.encode(senha));
        admin.setPerfil(Perfil.ADMIN);

        usuarioRepository.save(admin);
    }
}
