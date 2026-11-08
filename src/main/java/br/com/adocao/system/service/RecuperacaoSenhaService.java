package br.com.adocao.system.service;

import br.com.adocao.system.dto.RedefinirSenhaRequestDTO;
import br.com.adocao.system.model.RecuperacaoSenha;
import br.com.adocao.system.model.Usuario;
import br.com.adocao.system.repository.RecuperacaoSenhaRepository;
import br.com.adocao.system.repository.UsuarioRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class RecuperacaoSenhaService {

    private static final int VALIDADE_MINUTOS = 30;
    private static final int INTERVALO_SEGUNDOS = 60;

    private final SecureRandom aleatorio = new SecureRandom();
    private final RecuperacaoSenhaRepository recuperacaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailRecuperacao emailRecuperacao;
    private final String urlDoSite;

    public RecuperacaoSenhaService(
            RecuperacaoSenhaRepository recuperacaoRepository,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            EmailRecuperacao emailRecuperacao,
            @Value("${recuperacao.url-site}") String urlDoSite) {
        this.recuperacaoRepository = recuperacaoRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailRecuperacao = emailRecuperacao;
        this.urlDoSite = urlDoSite;
    }

    // Não informa o resultado: a resposta é a mesma para e-mails com e sem cadastro.
    @Transactional
    public void solicitar(String email) {
        LocalDateTime agora = LocalDateTime.now();

        recuperacaoRepository.excluirExpiradas(agora);

        usuarioRepository.findByEmail(email.trim())
                .filter(Usuario::getAtivo)
                .filter(usuario -> !recuperacaoRepository.existsByUsuarioIdAndCriadaEmAfter(
                        usuario.getId(), agora.minusSeconds(INTERVALO_SEGUNDOS)))
                .ifPresent(usuario -> criarEEnviar(usuario, agora));
    }

    @Transactional
    public void redefinir(RedefinirSenhaRequestDTO dto) {
        String hash = hash(dto.token());

        RecuperacaoSenha recuperacao = recuperacaoRepository.findByTokenHash(hash)
                .filter(encontrada -> encontrada.getExpiraEm().isAfter(LocalDateTime.now()))
                .filter(encontrada -> encontrada.getUsuario().getAtivo())
                .orElseThrow(this::linkInvalido);

        if (recuperacaoRepository.consumir(hash) == 0) {
            throw linkInvalido();
        }

        Usuario usuario = recuperacao.getUsuario();
        usuario.setSenha(passwordEncoder.encode(dto.novaSenha()));
        // Quem invadiu a conta perde o acesso junto com a senha antiga.
        usuario.setSessaoVersao(usuario.getSessaoVersao() + 1);
        usuarioRepository.save(usuario);

        recuperacaoRepository.excluirDoUsuario(usuario.getId());
    }

    private void criarEEnviar(Usuario usuario, LocalDateTime agora) {
        // Só o link mais recente vale.
        recuperacaoRepository.excluirDoUsuario(usuario.getId());

        byte[] bytes = new byte[32];
        aleatorio.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RecuperacaoSenha recuperacao = new RecuperacaoSenha();
        recuperacao.setUsuario(usuario);
        recuperacao.setTokenHash(hash(token));
        recuperacao.setCriadaEm(agora);
        recuperacao.setExpiraEm(agora.plusMinutes(VALIDADE_MINUTOS));
        recuperacaoRepository.save(recuperacao);

        // O token vai depois de #, que o navegador não envia ao servidor nem a outros sites.
        // O endereço vem da configuração: usar o cabeçalho Host permitiria forjar o link do e-mail.
        emailRecuperacao.enviar(usuario.getEmail(), usuario.getNome(), urlDoSite + "/redefinir-senha#token=" + token);
    }

    private ResponseStatusException linkInvalido() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Este link é inválido ou expirou. Solicite um novo"
        );
    }

    private String hash(String token) {
        try {
            byte[] resumo = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumo);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível", e);
        }
    }
}
