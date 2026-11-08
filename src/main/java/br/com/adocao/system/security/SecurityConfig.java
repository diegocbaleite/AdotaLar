package br.com.adocao.system.security;

import br.com.adocao.system.dto.error.ApiErrorResponse;
import br.com.adocao.system.repository.UsuarioRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            CookieSessao cookieSessao,
            JwtDecoder jwtDecoder,
            UsuarioRepository usuarioRepository,
            AuthenticationEntryPoint naoAutenticado,
            AccessDeniedHandler semPermissao,
            @Value("${sessao.cookie-secure}") boolean secure) throws Exception {

        CookieCsrfTokenRepository csrfRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfRepository.setCookieCustomizer(cookie -> cookie.secure(secure).sameSite("Lax"));

        http
                // A sessão está em cookie, então escritas exigem o token CSRF no cabeçalho X-XSRF-TOKEN.
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfRepository)
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                        // O padrão renova o token a cada login, mas aqui toda requisição com cookie
                        // parece um login novo: o token seria apagado e as escritas falhariam.
                        .sessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy()))
                .cors(Customizer.withDefaults())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(
                        new SessaoFilter(cookieSessao, jwtDecoder, usuarioRepository),
                        UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new CsrfCookieFilter(), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/error").permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/usuarios", "/api/doacoes", "/api/racao/doacoes").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/animais/**", "/api/abrigos/**", "/api/racao/necessidades").permitAll()
                        .requestMatchers("/api/animais/**", "/api/abrigos/**", "/api/admin/**").hasRole("ADMIN")
                        // Sem filtro de método: @GetMapping também atende HEAD, que revelaria os totais.
                        .requestMatchers("/api/usuarios", "/api/usuarios/nome").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/adocoes/*/aprovar", "/api/adocoes/*/desfazer").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(erros -> erros
                        .authenticationEntryPoint(naoAutenticado)
                        .accessDeniedHandler(semPermissao));

        return http.build();
    }

    @Bean
    public AuthenticationEntryPoint naoAutenticado(ObjectMapper objectMapper) {
        return (request, response, ex) -> escreverErro(
                response, objectMapper, HttpStatus.UNAUTHORIZED, "Autenticação necessária");
    }

    @Bean
    public AccessDeniedHandler semPermissao(ObjectMapper objectMapper) {
        return (request, response, ex) -> escreverErro(
                response,
                objectMapper,
                HttpStatus.FORBIDDEN,
                ex instanceof CsrfException
                        ? "Não foi possível validar a requisição. Recarregue a página e tente novamente."
                        : "Acesso negado");
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey chaveJwt) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(chaveJwt));
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey chaveJwt) {
        return NimbusJwtDecoder.withSecretKey(chaveJwt)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    @Bean
    public SecretKey chaveJwt(@Value("${jwt.secret}") String segredo) {
        byte[] bytes = segredo.getBytes(StandardCharsets.UTF_8);

        // HS256 exige uma chave de pelo menos 256 bits.
        if (bytes.length < 32) {
            throw new IllegalStateException("jwt.secret deve ter pelo menos 32 bytes");
        }

        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${cors.origens}") List<String> origens) {

        // A sessão usa credenciais: curinga liberaria qualquer site a agir pelo usuário.
        if (origens.stream().anyMatch(origem -> origem.contains("*"))) {
            throw new IllegalStateException("cors.origens deve listar origens exatas, sem curingas");
        }

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origens);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN"));
        config.setExposedHeaders(List.of("X-Total-Count", "X-Total-Pages"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    private void escreverErro(
            HttpServletResponse response,
            ObjectMapper objectMapper,
            HttpStatus status,
            String mensagem) throws IOException {

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), new ApiErrorResponse(status.value(), mensagem));
    }

    // O token CSRF é gerado sob demanda; lê-lo garante o envio do cookie na consulta da sessão e no Swagger.
    // Só nessas rotas: se toda resposta o criasse, chamadas simultâneas gerariam tokens diferentes.
    private static final class CsrfCookieFilter extends OncePerRequestFilter {

        @Override
        protected void doFilterInternal(
                HttpServletRequest request,
                HttpServletResponse response,
                FilterChain chain) throws ServletException, IOException {

            String rota = request.getRequestURI();
            CsrfToken token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
            if (token != null && (rota.equals("/api/auth/sessao") || rota.startsWith("/v3/api-docs"))) {
                token.getToken();
            }
            chain.doFilter(request, response);
        }
    }
}
