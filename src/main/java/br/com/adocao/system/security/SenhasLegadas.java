package br.com.adocao.system.security;

import br.com.adocao.system.model.Usuario;
import br.com.adocao.system.repository.UsuarioRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

// Versões antigas gravavam a senha em texto puro: aplica o hash e preserva o acesso dessas contas.
@Slf4j
@AllArgsConstructor
@Component
public class SenhasLegadas implements ApplicationRunner {

    private static final String PREFIXO_BCRYPT = "$2";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        List<Usuario> usuarios = usuarioRepository.findBySenhaNotLike(PREFIXO_BCRYPT + "%");

        usuarios.forEach(usuario -> usuario.setSenha(passwordEncoder.encode(usuario.getSenha())));
        usuarioRepository.saveAll(usuarios);

        if (!usuarios.isEmpty()) {
            log.info("Hash aplicado a {} senha(s) em texto puro", usuarios.size());
        }
    }
}
