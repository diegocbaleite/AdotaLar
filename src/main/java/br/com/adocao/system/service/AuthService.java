package br.com.adocao.system.service;

import br.com.adocao.system.dto.LoginRequestDTO;
import br.com.adocao.system.dto.SessaoResponseDTO;
import br.com.adocao.system.model.Usuario;
import br.com.adocao.system.repository.UsuarioRepository;
import br.com.adocao.system.security.UsuarioAutenticado;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@AllArgsConstructor
@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioAutenticado usuarioAutenticado;

    public Usuario validarCredenciais(LoginRequestDTO dto) {

        return usuarioRepository.findByEmail(dto.email())
                .filter(Usuario::getAtivo)
                .filter(encontrado -> passwordEncoder.matches(dto.senha(), encontrado.getSenha()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "E-mail ou senha inválidos"
                ));
    }

    public SessaoResponseDTO sessaoAtual() {

        if (!usuarioAutenticado.autenticado()) {
            return SessaoResponseDTO.anonima();
        }

        return usuarioRepository.findById(usuarioAutenticado.id())
                .map(usuario -> new SessaoResponseDTO(
                        true,
                        usuario.getId(),
                        usuario.getNome(),
                        usuario.getPerfil(),
                        usuarioAutenticado.expiraEm()
                ))
                .orElseGet(SessaoResponseDTO::anonima);
    }
}
