package br.com.adocao.system.security;

import br.com.adocao.system.model.Usuario;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
public class JwtService {

    static final String CLAIM_VERSAO = "versao";

    private final JwtEncoder jwtEncoder;
    private final Duration validade;

    public JwtService(
            JwtEncoder jwtEncoder,
            @Value("${jwt.expiracao-minutos}") long expiracaoMinutos) {
        this.jwtEncoder = jwtEncoder;
        this.validade = Duration.ofMinutes(expiracaoMinutos);
    }

    public Duration validade() {
        return validade;
    }

    public String gerarToken(Usuario usuario) {
        Instant agora = Instant.now();

        // O perfil não vai no token: é lido do banco a cada requisição, para valer imediatamente.
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(usuario.getId().toString())
                .issuedAt(agora)
                .expiresAt(agora.plus(validade))
                .claim(CLAIM_VERSAO, usuario.getSessaoVersao())
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
