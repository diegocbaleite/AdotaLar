package br.com.adocao.system;

import br.com.adocao.system.repository.AbrigoRepository;
import br.com.adocao.system.repository.AdocaoRepository;
import br.com.adocao.system.repository.AnimalRepository;
import br.com.adocao.system.repository.DoacaoRacaoRepository;
import br.com.adocao.system.repository.DoacaoRepository;
import br.com.adocao.system.repository.NecessidadeRacaoRepository;
import br.com.adocao.system.repository.UsuarioRepository;
import br.com.adocao.system.security.SenhasLegadas;
import br.com.adocao.system.repository.RecuperacaoSenhaRepository;
import br.com.adocao.system.service.EmailRecuperacao;
import br.com.adocao.system.service.MinioService;
import org.mockito.ArgumentCaptor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {

    private static final String EMAIL_ADMIN = "admin@adocao.local";
    private static final String SENHA_ADMIN = "admin12345";
    private static final String SENHA = "segredo123";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AdocaoRepository adocaoRepository;

    @Autowired
    private AnimalRepository animalRepository;

    @Autowired
    private AbrigoRepository abrigoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @MockBean
    private MinioService minioService;

    @MockBean
    private EmailRecuperacao emailRecuperacao;

    @Autowired
    private RecuperacaoSenhaRepository recuperacaoRepository;

    private Cookie admin;
    private long idAbrigo;

    @Value("${spring.datasource.url}")
    private String urlDoBanco;

    @Autowired
    private DoacaoRepository doacaoRepository;

    @Autowired
    private DoacaoRacaoRepository doacaoRacaoRepository;

    @Autowired
    private NecessidadeRacaoRepository necessidadeRacaoRepository;

    @Autowired
    private SenhasLegadas senhasLegadas;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void prepararDados() throws Exception {
        // Esta limpeza apaga tudo: nunca roda em um PostgreSQL que não seja de teste.
        assertThat(urlDoBanco.endsWith("_teste"))
                .as("Os testes exigem um banco com nome terminado em _teste: %s", urlDoBanco)
                .isTrue();

        doacaoRacaoRepository.deleteAll();
        necessidadeRacaoRepository.deleteAll();
        doacaoRepository.deleteAll();
        adocaoRepository.deleteAll();
        animalRepository.deleteAll();
        abrigoRepository.deleteAll();
        usuarioRepository.findAll().stream()
                .filter(usuario -> !EMAIL_ADMIN.equals(usuario.getEmail()))
                .forEach(usuarioRepository::delete);

        admin = login(EMAIL_ADMIN, SENHA_ADMIN);
        idAbrigo = executar(HttpMethod.POST, "/api/abrigos", admin, "{\"nome\":\"Abrigo A\"}", 201).get("idAbrigo").asLong();
    }

    // =====================================================
    // SESSÃO, CSRF E CORS
    // =====================================================

    @Test
    void loginGravaCookieHttpOnlySemExporOToken() throws Exception {
        criarUsuario("ana@x.com", "11111111111");

        MockHttpServletResponse resposta = mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana@x.com\",\"senha\":\"" + SENHA + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.autenticado").value(true))
                .andExpect(jsonPath("$.perfil").value("USUARIO"))
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andReturn()
                .getResponse();

        assertThat(resposta.getHeader("Set-Cookie"))
                .contains("adocao_sessao=", "HttpOnly", "SameSite=Lax");
    }

    @Test
    void escritaSemTokenCsrfERecusada() throws Exception {
        mvc.perform(post("/api/abrigos")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Abrigo B\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value(org.hamcrest.Matchers.containsString("Recarregue")));
    }

    @Test
    void sessaoInformaVisitanteELogoutEncerra() throws Exception {
        executar(HttpMethod.GET, "/api/auth/sessao", null, null, 200);
        assertThat(executar(HttpMethod.GET, "/api/auth/sessao", null, null, 200).get("autenticado").asBoolean()).isFalse();
        assertThat(executar(HttpMethod.GET, "/api/auth/sessao", admin, null, 200).get("perfil").asText()).isEqualTo("ADMIN");

        MockHttpServletResponse resposta = mvc.perform(post("/api/auth/logout").with(csrf()).cookie(admin))
                .andExpect(status().isNoContent())
                .andReturn()
                .getResponse();

        assertThat(resposta.getHeader("Set-Cookie")).contains("adocao_sessao=", "Max-Age=0");
    }

    @Test
    void cookieInvalidoViraVisitanteEmRotaPublicaE401EmRotaProtegida() throws Exception {
        Cookie invalido = new Cookie("adocao_sessao", "token.invalido.aqui");

        mvc.perform(request(HttpMethod.GET, "/api/animais").cookie(invalido))
                .andExpect(status().isNoContent())
                .andExpect(header().string("Set-Cookie", org.hamcrest.Matchers.containsString("Max-Age=0")));

        mvc.perform(request(HttpMethod.GET, "/api/adocoes").cookie(invalido))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void contaDesativadaPerdeASessaoNaHora() throws Exception {
        long id = criarUsuario("ana@x.com", "11111111111");
        Cookie ana = login("ana@x.com", SENHA);

        executar(HttpMethod.GET, "/api/adocoes", ana, null, 200);

        executar(HttpMethod.PUT, "/api/admin/usuarios/" + id, admin, adminJson("Ana", "ana@x.com", false, "USUARIO"), 200);

        executar(HttpMethod.GET, "/api/adocoes", ana, null, 401);
    }

    @Test
    void corsAceitaApenasOrigemConfiguradaComOsCabecalhosNecessarios() throws Exception {
        mvc.perform(options("/api/adocoes")
                        .header("Origin", "http://localhost:5180")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type,x-xsrf-token"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5180"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));

        mvc.perform(options("/api/adocoes")
                        .header("Origin", "http://evil.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void chamadaDeMesmaOrigemAtrasDeProxyNaoCaiNoCors() throws Exception {
        // O proxy preserva o Host: Origin e Host iguais não configuram requisição CORS.
        mvc.perform(request(HttpMethod.GET, "/api/animais")
                        .header("Host", "site.exemplo:8443")
                        .header("Origin", "http://site.exemplo:8443"))
                .andExpect(status().isNoContent());

        // Com o Host reescrito, a mesma chamada é tratada como outra origem: era a causa do 403.
        mvc.perform(request(HttpMethod.GET, "/api/animais")
                        .header("Host", "localhost:8080")
                        .header("Origin", "http://localhost:15173"))
                .andExpect(status().isForbidden());
    }

    @Test
    void respostasNuncaExpoemSenha() throws Exception {
        long id = criarUsuario("ana@x.com", "11111111111");

        String resposta = mvc.perform(request(HttpMethod.GET, "/api/usuarios/" + id).cookie(admin))
                .andReturn().getResponse().getContentAsString();

        assertThat(resposta).doesNotContain("senha", "$2a$");
    }

    // =====================================================
    // CONTA E SENHA
    // =====================================================

    @Test
    void senhaNaoESalvaEmTextoPuro() throws Exception {
        criarUsuario("ana@x.com", "11111111111");

        assertThat(usuarioRepository.findByEmail("ana@x.com").orElseThrow().getSenha())
                .isNotEqualTo(SENHA).startsWith("$2");
    }

    @Test
    void loginComSenhaErradaRetorna401() throws Exception {
        criarUsuario("ana@x.com", "11111111111");

        executar(HttpMethod.POST, "/api/auth/login", null,
                "{\"email\":\"ana@x.com\",\"senha\":\"errada12345\"}", 401);
    }

    @Test
    void perfilEditaDadosSemAlterarSenhaNemPermissoes() throws Exception {
        long id = criarUsuario("ana@x.com", "11111111111");
        Cookie ana = login("ana@x.com", SENHA);
        String hash = usuarioRepository.findById(id).orElseThrow().getSenha();

        String corpo = "{\"nome\":\"Ana Maria\",\"email\":\"ana@x.com\",\"idade\":31,"
                + "\"senha\":\"tentativa123\",\"perfil\":\"ADMIN\",\"ativo\":false,\"cpf\":\"99999999999\"}";

        JsonNode resposta = executar(HttpMethod.PUT, "/api/usuarios/" + id, ana, corpo, 200);

        assertThat(resposta.get("nome").asText()).isEqualTo("Ana Maria");
        assertThat(resposta.get("perfil").asText()).isEqualTo("USUARIO");
        assertThat(resposta.get("ativo").asBoolean()).isTrue();
        assertThat(resposta.get("cpf").asText()).isEqualTo("11111111111");
        assertThat(usuarioRepository.findById(id).orElseThrow().getSenha()).isEqualTo(hash);
    }

    @Test
    void trocaDeSenhaExigeSenhaAtualEEncerraSessoesAntigas() throws Exception {
        long id = criarUsuario("ana@x.com", "11111111111");
        Cookie ana = login("ana@x.com", SENHA);
        Cookie outraSessao = login("ana@x.com", SENHA);

        executar(HttpMethod.PUT, "/api/usuarios/" + id + "/senha", ana,
                "{\"senhaAtual\":\"errada12345\",\"novaSenha\":\"novaSenha123\"}", 400);
        executar(HttpMethod.PUT, "/api/usuarios/" + id + "/senha", ana,
                "{\"senhaAtual\":\"" + SENHA + "\",\"novaSenha\":\"curta\"}", 400);
        executar(HttpMethod.PUT, "/api/usuarios/" + id + "/senha", ana,
                "{\"senhaAtual\":\"" + SENHA + "\",\"novaSenha\":\"" + SENHA + "\"}", 400);

        // Uma senha atual errada não encerra a sessão.
        executar(HttpMethod.GET, "/api/adocoes", ana, null, 200);

        MockHttpServletResponse resposta = mvc.perform(request(HttpMethod.PUT, "/api/usuarios/" + id + "/senha")
                        .with(csrf())
                        .cookie(ana)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senhaAtual\":\"" + SENHA + "\",\"novaSenha\":\"novaSenha123\"}"))
                .andExpect(status().isNoContent())
                .andReturn()
                .getResponse();

        Cookie renovado = resposta.getCookie("adocao_sessao");

        executar(HttpMethod.GET, "/api/adocoes", renovado, null, 200);
        executar(HttpMethod.GET, "/api/adocoes", outraSessao, null, 401);
        executar(HttpMethod.POST, "/api/auth/login", null,
                "{\"email\":\"ana@x.com\",\"senha\":\"" + SENHA + "\"}", 401);
        login("ana@x.com", "novaSenha123");
    }

    @Test
    void ninguemTrocaASenhaDeOutraPessoaNemOAdmin() throws Exception {
        long id = criarUsuario("ana@x.com", "11111111111");
        String corpo = "{\"senhaAtual\":\"" + SENHA + "\",\"novaSenha\":\"novaSenha123\"}";

        executar(HttpMethod.PUT, "/api/usuarios/" + id + "/senha", admin, corpo, 403);
    }

    @Test
    void adminEditaCamposAutorizadosSemTocarNaSenhaOuCpf() throws Exception {
        long id = criarUsuario("ana@x.com", "11111111111");
        String hash = usuarioRepository.findById(id).orElseThrow().getSenha();
        Cookie ana = login("ana@x.com", SENHA);

        JsonNode resposta = executar(HttpMethod.PUT, "/api/admin/usuarios/" + id, admin,
                adminJson("Ana Editada", "ana2@x.com", true, "ADMIN"), 200);

        assertThat(resposta.get("nome").asText()).isEqualTo("Ana Editada");
        assertThat(resposta.get("perfil").asText()).isEqualTo("ADMIN");
        assertThat(resposta.get("cpf").asText()).isEqualTo("11111111111");
        assertThat(usuarioRepository.findById(id).orElseThrow().getSenha()).isEqualTo(hash);

        // O novo perfil vale sem novo login, pois é lido do banco a cada requisição.
        executar(HttpMethod.GET, "/api/admin/resumo", ana, null, 200);
    }

    @Test
    void adminNaoRemoveOProprioAcessoNemOUltimoAdministrador() throws Exception {
        long idAdmin = usuarioRepository.findByEmail(EMAIL_ADMIN).orElseThrow().getId();

        executar(HttpMethod.PUT, "/api/admin/usuarios/" + idAdmin, admin,
                adminJson("Administrador", EMAIL_ADMIN, true, "USUARIO"), 409);
        executar(HttpMethod.PUT, "/api/admin/usuarios/" + idAdmin, admin,
                adminJson("Administrador", EMAIL_ADMIN, false, "ADMIN"), 409);
        executar(HttpMethod.DELETE, "/api/usuarios/" + idAdmin, admin, null, 409);
    }

    @Test
    void headNaoExpoeListagemDeUsuariosParaUsuarioComum() throws Exception {
        criarUsuario("ana@x.com", "11111111111");
        Cookie ana = login("ana@x.com", SENHA);

        executar(HttpMethod.HEAD, "/api/usuarios?nome=Te", ana, null, 403);
        executar(HttpMethod.HEAD, "/api/usuarios/nome?nome=Te", ana, null, 403);
    }

    @Test
    void senhaLegadaEmTextoPuroRecebeHashEContinuaFuncionando() throws Exception {
        long id = criarUsuario("ana@x.com", "11111111111");
        var usuario = usuarioRepository.findById(id).orElseThrow();
        usuario.setSenha("senhaAntiga1");
        usuarioRepository.save(usuario);

        senhasLegadas.run(null);

        String salva = usuarioRepository.findById(id).orElseThrow().getSenha();
        assertThat(salva).startsWith("$2");
        assertThat(passwordEncoder.matches("senhaAntiga1", salva)).isTrue();
        login("ana@x.com", "senhaAntiga1");
    }

    @Test
    void cadastroPublicoNaoPermiteVirarAdmin() throws Exception {
        String corpo = "{\"nome\":\"Ana\",\"email\":\"ana@x.com\",\"cpf\":\"11111111111\",\"idade\":30,"
                + "\"senha\":\"" + SENHA + "\",\"perfil\":\"ADMIN\"}";

        executar(HttpMethod.POST, "/api/usuarios", null, corpo, 201);

        assertThat(usuarioRepository.findByEmail("ana@x.com").orElseThrow().getPerfil().name()).isEqualTo("USUARIO");
    }

    @Test
    void rotasProtegidasExigemSessaoEPerfil() throws Exception {
        criarUsuario("ana@x.com", "11111111111");
        Cookie ana = login("ana@x.com", SENHA);

        executar(HttpMethod.GET, "/api/adocoes", null, null, 401);
        executar(HttpMethod.GET, "/api/usuarios", ana, null, 403);
        executar(HttpMethod.GET, "/api/admin/resumo", ana, null, 403);
        executar(HttpMethod.GET, "/api/admin/adocoes", ana, null, 403);
        executar(HttpMethod.POST, "/api/animais", ana, animalJson("Mia", "DISPONIVEL"), 403);
        executar(HttpMethod.POST, "/api/animais", null, animalJson("Mia", "DISPONIVEL"), 401);
        executar(HttpMethod.GET, "/api/animais", null, null, 204);
    }

    @Test
    void usuarioNaoAcessaDadosDeOutroUsuario() throws Exception {
        long idAna = criarUsuario("ana@x.com", "11111111111");
        long idBia = criarUsuario("bia@x.com", "22222222222");
        Cookie bia = login("bia@x.com", SENHA);

        executar(HttpMethod.GET, "/api/usuarios/" + idAna, bia, null, 403);
        executar(HttpMethod.PUT, "/api/usuarios/" + idAna, bia,
                "{\"nome\":\"X\",\"email\":\"x@x.com\",\"idade\":30}", 403);
        executar(HttpMethod.DELETE, "/api/usuarios/" + idAna, bia, null, 403);
        executar(HttpMethod.GET, "/api/usuarios/" + idBia, bia, null, 200);

        long idAnimal = criarAnimal("Mia");
        executar(HttpMethod.POST, "/api/adocoes", bia, adocaoJson(idAna, idAnimal), 403);
    }

    @Test
    void usuarioNaoAlteraPedidoDeOutroUsuario() throws Exception {
        long idAna = criarUsuario("ana@x.com", "11111111111");
        long idBia = criarUsuario("bia@x.com", "22222222222");
        long idAnimal = criarAnimal("Mia");
        long outroAnimal = criarAnimal("Tom");
        Cookie ana = login("ana@x.com", SENHA);
        Cookie bia = login("bia@x.com", SENHA);

        long adocaoAna = criarAdocao(ana, idAna, idAnimal);
        criarAdocao(bia, idBia, idAnimal);

        executar(HttpMethod.GET, "/api/adocoes/" + adocaoAna, bia, null, 403);
        executar(HttpMethod.PATCH, "/api/adocoes/" + adocaoAna + "/cancelar", bia, null, 403);
        executar(HttpMethod.PUT, "/api/adocoes/" + adocaoAna, bia, adocaoJson(idBia, outroAnimal), 403);

        JsonNode daBia = executar(HttpMethod.GET, "/api/adocoes", bia, null, 200);
        assertThat(daBia).hasSize(1);
        assertThat(daBia.get(0).get("idUsuario").asLong()).isEqualTo(idBia);
        assertThat(executar(HttpMethod.GET, "/api/adocoes", admin, null, 200)).hasSize(2);
    }

    // =====================================================
    // REGRAS DE ADOÇÃO
    // =====================================================

    @Test
    void naoPermiteSolicitacaoDuplicadaMasPermiteNovaAposCancelar() throws Exception {
        long idAna = criarUsuario("ana@x.com", "11111111111");
        long idAnimal = criarAnimal("Mia");
        Cookie ana = login("ana@x.com", SENHA);

        long adocao = criarAdocao(ana, idAna, idAnimal);
        executar(HttpMethod.POST, "/api/adocoes", ana, adocaoJson(idAna, idAnimal), 409);

        JsonNode cancelada = executar(HttpMethod.PATCH, "/api/adocoes/" + adocao + "/cancelar", ana, null, 200);
        assertThat(cancelada.get("status").asText()).isEqualTo("CANCELADA");
        executar(HttpMethod.PATCH, "/api/adocoes/" + adocao + "/cancelar", ana, null, 409);

        criarAdocao(ana, idAna, idAnimal);
    }

    @Test
    void aprovarAdotaOAnimalERecusaAsDemaisSolicitacoes() throws Exception {
        long idAna = criarUsuario("ana@x.com", "11111111111");
        long idBia = criarUsuario("bia@x.com", "22222222222");
        long idAnimal = criarAnimal("Mia");
        Cookie ana = login("ana@x.com", SENHA);

        long adocaoAna = criarAdocao(ana, idAna, idAnimal);
        long adocaoBia = criarAdocao(login("bia@x.com", SENHA), idBia, idAnimal);

        executar(HttpMethod.PATCH, "/api/adocoes/" + adocaoAna + "/aprovar", ana, null, 403);
        executar(HttpMethod.PATCH, "/api/adocoes/" + adocaoAna + "/aprovar", admin, null, 200);
        executar(HttpMethod.PATCH, "/api/adocoes/" + adocaoAna + "/aprovar", admin, null, 409);
        executar(HttpMethod.PATCH, "/api/adocoes/" + adocaoBia + "/aprovar", admin, null, 409);

        assertThat(executar(HttpMethod.GET, "/api/adocoes/" + adocaoBia, admin, null, 200).get("status").asText())
                .isEqualTo("RECUSADA");
        assertThat(statusDoAnimal(idAnimal)).isEqualTo("ADOTADO");
    }

    @Test
    void aprovacoesConcorrentesAdotamOAnimalUmaUnicaVez() throws Exception {
        long idAnimal = criarAnimal("Mia");
        List<Long> adocoes = new ArrayList<>();

        for (int i = 0; i < 6; i++) {
            long idUsuario = criarUsuario("u" + i + "@x.com", "3333333333" + i);
            adocoes.add(criarAdocao(admin, idUsuario, idAnimal));
        }

        ExecutorService executor = Executors.newFixedThreadPool(adocoes.size());
        List<Callable<Integer>> tarefas = new ArrayList<>();
        for (long adocao : adocoes) {
            tarefas.add(() -> mvc.perform(request(HttpMethod.PATCH, "/api/adocoes/" + adocao + "/aprovar")
                            .with(csrf()).cookie(admin))
                    .andReturn().getResponse().getStatus());
        }

        List<Integer> resultados = new ArrayList<>();
        for (Future<Integer> futuro : executor.invokeAll(tarefas)) {
            resultados.add(futuro.get());
        }
        executor.shutdown();

        assertThat(resultados).containsOnly(200, 409);
        assertThat(resultados.stream().filter(codigo -> codigo == 200)).hasSize(1);
        assertThat(executar(HttpMethod.GET, "/api/admin/adocoes?status=APROVADA", admin, null, 200).get("totalItens").asInt())
                .isEqualTo(1);
    }

    @Test
    void bancoRecusaDuasAdocoesAprovadasDoMesmoAnimal() throws Exception {
        long idAna = criarUsuario("ana@x.com", "11111111111");
        long idBia = criarUsuario("bia@x.com", "22222222222");
        long idAnimal = criarAnimal("Mia");

        long adocaoAna = criarAdocao(admin, idAna, idAnimal);
        long adocaoBia = criarAdocao(admin, idBia, idAnimal);

        var primeira = adocaoRepository.findById(adocaoAna).orElseThrow();
        primeira.setStatus(br.com.adocao.system.enums.StatusAdocao.APROVADA);
        adocaoRepository.saveAndFlush(primeira);

        var segunda = adocaoRepository.findById(adocaoBia).orElseThrow();
        segunda.setStatus(br.com.adocao.system.enums.StatusAdocao.APROVADA);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> adocaoRepository.saveAndFlush(segunda))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @Test
    void adocaoAprovadaNaoPodeSerAlteradaNemCancelada() throws Exception {
        long idAna = criarUsuario("ana@x.com", "11111111111");
        long idAnimal = criarAnimal("Mia");
        long outroAnimal = criarAnimal("Tom");
        long adocao = criarAdocao(admin, idAna, idAnimal);

        executar(HttpMethod.PATCH, "/api/adocoes/" + adocao + "/aprovar", admin, null, 200);

        executar(HttpMethod.PUT, "/api/adocoes/" + adocao, admin, adocaoJson(idAna, outroAnimal), 409);
        executar(HttpMethod.PATCH, "/api/adocoes/" + adocao + "/cancelar", admin, null, 409);
        assertThat(statusDoAnimal(outroAnimal)).isEqualTo("DISPONIVEL");
    }

    @Test
    void trocaDeAnimalExigeAnimalDisponivel() throws Exception {
        long idAna = criarUsuario("ana@x.com", "11111111111");
        long idAnimal = criarAnimal("Mia");
        long outroAnimal = criarAnimal("Tom");
        Cookie ana = login("ana@x.com", SENHA);
        long adocao = criarAdocao(ana, idAna, idAnimal);
        long adotado = executar(HttpMethod.POST, "/api/animais", admin, animalJson("Ze", "ADOTADO"), 201).get("id").asLong();

        executar(HttpMethod.PUT, "/api/adocoes/" + adocao, ana, adocaoJson(idAna, adotado), 409);

        JsonNode trocada = executar(HttpMethod.PUT, "/api/adocoes/" + adocao, ana, adocaoJson(idAna, outroAnimal), 200);
        assertThat(trocada.get("nomeAnimal").asText()).isEqualTo("Tom");

        // A troca libera a chave de unicidade do animal anterior.
        criarAdocao(ana, idAna, idAnimal);
    }

    @Test
    void desfazerDevolveOAnimalEMantemOHistorico() throws Exception {
        long idAna = criarUsuario("ana@x.com", "11111111111");
        long idAnimal = criarAnimal("Mia");
        Cookie ana = login("ana@x.com", SENHA);
        long adocao = criarAdocao(ana, idAna, idAnimal);

        executar(HttpMethod.PATCH, "/api/adocoes/" + adocao + "/desfazer", admin, null, 409);
        executar(HttpMethod.PATCH, "/api/adocoes/" + adocao + "/aprovar", admin, null, 200);

        executar(HttpMethod.PATCH, "/api/adocoes/" + adocao + "/desfazer", ana, null, 403);
        JsonNode desfeita = executar(HttpMethod.PATCH, "/api/adocoes/" + adocao + "/desfazer", admin, null, 200);

        assertThat(desfeita.get("status").asText()).isEqualTo("DESFEITA");
        assertThat(statusDoAnimal(idAnimal)).isEqualTo("DISPONIVEL");

        // O animal pode ser solicitado e aprovado de novo.
        long nova = criarAdocao(ana, idAna, idAnimal);
        executar(HttpMethod.PATCH, "/api/adocoes/" + nova + "/aprovar", admin, null, 200);
    }

    @Test
    void marcarAnimalComoAdotadoRecusaPendentes() throws Exception {
        long idAna = criarUsuario("ana@x.com", "11111111111");
        long idAnimal = criarAnimal("Mia");
        long adocao = criarAdocao(admin, idAna, idAnimal);

        executar(HttpMethod.PUT, "/api/animais/" + idAnimal, admin, animalJson("Mia", "ADOTADO"), 200);

        assertThat(executar(HttpMethod.GET, "/api/adocoes/" + adocao, admin, null, 200).get("status").asText())
                .isEqualTo("RECUSADA");
    }

    @Test
    void exclusaoRespeitaVinculosAtivosERemoveHistoricoEncerrado() throws Exception {
        long idAna = criarUsuario("ana@x.com", "11111111111");
        long idAnimal = criarAnimal("Mia");
        long adocao = criarAdocao(admin, idAna, idAnimal);

        executar(HttpMethod.DELETE, "/api/abrigos/" + idAbrigo, admin, null, 409);
        executar(HttpMethod.DELETE, "/api/animais/" + idAnimal, admin, null, 409);
        executar(HttpMethod.DELETE, "/api/usuarios/" + idAna, admin, null, 409);

        executar(HttpMethod.PATCH, "/api/adocoes/" + adocao + "/cancelar", admin, null, 200);

        executar(HttpMethod.DELETE, "/api/usuarios/" + idAna, admin, null, 200);
        executar(HttpMethod.DELETE, "/api/animais/" + idAnimal, admin, null, 204);
        executar(HttpMethod.DELETE, "/api/abrigos/" + idAbrigo, admin, null, 204);
        assertThat(adocaoRepository.findAll()).isEmpty();
    }

    @Test
    void idadeDoAnimalPodeSerInformadaEmMeses() throws Exception {
        String filhote = "{\"nome\":\"Tico\",\"especie\":\"Gato\",\"idade\":%d,\"unidadeIdade\":\"%s\",\"idAbrigo\":" + idAbrigo + "}";

        JsonNode criado = executar(HttpMethod.POST, "/api/animais", admin, filhote.formatted(3, "MESES"), 201);
        assertThat(criado.get("idade").asInt()).isZero();
        assertThat(criado.get("idadeMeses").asInt()).isEqualTo(3);
        assertThat(criado.get("idadeFormatada").asText()).isEqualTo("3 meses");

        long id = criado.get("id").asLong();
        JsonNode atualizado = executar(HttpMethod.PUT, "/api/animais/" + id, admin, filhote.formatted(14, "MESES"), 200);
        assertThat(atualizado.get("idade").asInt()).isEqualTo(1);
        assertThat(atualizado.get("idadeFormatada").asText()).isEqualTo("1 ano e 2 meses");

        // Reenviar a idade em anos completos não descarta os meses já registrados.
        JsonNode reenviado = executar(HttpMethod.PUT, "/api/animais/" + id, admin, filhote.formatted(1, "ANOS"), 200);
        assertThat(reenviado.get("idadeMeses").asInt()).isEqualTo(14);

        executar(HttpMethod.PUT, "/api/animais/" + id, admin, filhote.formatted(41, "ANOS"), 400);
    }

    // =====================================================
    // BUSCA, FILTROS E PAGINAÇÃO
    // =====================================================

    @Test
    void filtrosCombinadosEPaginacaoNoBanco() throws Exception {
        criarAnimal("Mia");
        criarAnimal("Miau_100%");
        executar(HttpMethod.POST, "/api/animais", admin, animalJson("Mimi", "ADOTADO"), 201);
        executar(HttpMethod.POST, "/api/animais", admin,
                "{\"nome\":\"Rex\",\"especie\":\"Cão\",\"idade\":2,\"idAbrigo\":" + idAbrigo + "}", 201);

        mvc.perform(request(HttpMethod.GET, "/api/animais?nome=MI&especie=gato&status=DISPONIVEL&ordem=nome&size=1"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "2"))
                .andExpect(header().string("X-Total-Pages", "2"))
                .andExpect(jsonPath("$[0].nome").value("Mia"));

        mvc.perform(request(HttpMethod.GET, "/api/animais?nome=MI&especie=gato&status=DISPONIVEL&ordem=nome&size=1&page=1"))
                .andExpect(jsonPath("$[0].nome").value("Miau_100%"));

        // Curingas digitados na busca são tratados como texto.
        mvc.perform(request(HttpMethod.GET, "/api/animais").param("nome", "_100%"))
                .andExpect(header().string("X-Total-Count", "1"));
        mvc.perform(request(HttpMethod.GET, "/api/animais").param("nome", "%"))
                .andExpect(header().string("X-Total-Count", "1"));

        // Tentativa de injeção vira busca sem resultado.
        mvc.perform(request(HttpMethod.GET, "/api/animais").param("nome", "' OR 1=1 --"))
                .andExpect(status().isNoContent());

        assertThat(executar(HttpMethod.GET, "/api/animais/especies", null, null, 200)).hasSize(2);

        executar(HttpMethod.GET, "/api/animais?status=FOO", null, null, 400);
        executar(HttpMethod.GET, "/api/animais?ordem=senha", null, null, 400);
        executar(HttpMethod.GET, "/api/animais?size=0", null, null, 400);
        executar(HttpMethod.GET, "/api/animais?size=101", null, null, 400);
        executar(HttpMethod.GET, "/api/animais?page=-1", null, null, 400);
    }

    @Test
    void abrigoSemResultadoRetorna204() throws Exception {
        executar(HttpMethod.GET, "/api/abrigos/nome?nome=zzz", null, null, 204);
        assertThat(executar(HttpMethod.GET, "/api/abrigos/nome?nome=abrigo", null, null, 200)).hasSize(1);

        executar(HttpMethod.DELETE, "/api/abrigos/" + idAbrigo, admin, null, 204);
        executar(HttpMethod.GET, "/api/abrigos", null, null, 204);
    }

    @Test
    void errosTemFormatoUnico() throws Exception {
        mvc.perform(request(HttpMethod.GET, "/api/animais/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value("Animal não encontrado"));

        mvc.perform(request(HttpMethod.GET, "/api/animais/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Parâmetro com formato inválido"));
    }

    // =====================================================
    // PAINEL
    // =====================================================

    @Test
    void resumoCorrespondeAsRegrasDocumentadas() throws Exception {
        long idAna = criarUsuario("ana@x.com", "11111111111");
        long idBia = criarUsuario("bia@x.com", "22222222222");
        executar(HttpMethod.PUT, "/api/admin/usuarios/" + idBia, admin, adminJson("Bia", "bia@x.com", false, "USUARIO"), 200);

        long mia = criarAnimal("Mia");
        long tom = criarAnimal("Tom");
        long lua = criarAnimal("Lua");

        executar(HttpMethod.PATCH, "/api/adocoes/" + criarAdocao(admin, idAna, mia) + "/aprovar", admin, null, 200);
        criarAdocao(admin, idAna, tom);
        executar(HttpMethod.PATCH, "/api/adocoes/" + criarAdocao(admin, idAna, lua) + "/cancelar", admin, null, 200);

        JsonNode resumo = executar(HttpMethod.GET, "/api/admin/resumo", admin, null, 200);

        assertThat(resumo.get("adocoesPendentes").asInt()).isEqualTo(1);
        assertThat(resumo.get("adocoesAprovadas").asInt()).isEqualTo(1);
        assertThat(resumo.get("animaisDisponiveis").asInt()).isEqualTo(2);
        assertThat(resumo.get("animaisAdotados").asInt()).isEqualTo(1);
        assertThat(resumo.get("abrigos").asInt()).isEqualTo(1);
        assertThat(resumo.get("usuariosAtivos").asInt()).isEqualTo(2);
        assertThat(resumo.get("usuariosInativos").asInt()).isEqualTo(1);

        JsonNode pendentes = executar(HttpMethod.GET, "/api/admin/adocoes?status=PENDENTE&size=1", admin, null, 200);
        assertThat(pendentes.get("totalItens").asInt()).isEqualTo(1);
        assertThat(pendentes.get("itens").get(0).get("nomeAnimal").asText()).isEqualTo("Tom");
        assertThat(pendentes.get("itens").get(0).get("nomeUsuario").asText()).isEqualTo("Teste");

        executar(HttpMethod.GET, "/api/admin/adocoes?status=INVALIDO", admin, null, 400);
    }

    // =====================================================
    // RECUPERAÇÃO DE SENHA
    // =====================================================

    private String pedirTokenDeRecuperacao(String email) throws Exception {
        clearInvocations(emailRecuperacao);
        executar(HttpMethod.POST, "/api/auth/esqueci-senha", null, "{\"email\":\"" + email + "\"}", 202);

        ArgumentCaptor<String> link = ArgumentCaptor.forClass(String.class);
        verify(emailRecuperacao).enviar(eq(email), any(), link.capture());
        assertThat(link.getValue()).startsWith("http://localhost:5180/redefinir-senha#token=");
        return link.getValue().substring(link.getValue().indexOf("#token=") + 7);
    }

    private String redefinirJson(String token, String senha) {
        return "{\"token\":\"" + token + "\",\"novaSenha\":\"" + senha + "\"}";
    }

    @Test
    void recuperacaoTrocaASenhaEEncerraAsSessoes() throws Exception {
        long id = criarUsuario("ana@x.com", "11111111111");
        Cookie sessaoAntiga = login("ana@x.com", SENHA);

        String token = pedirTokenDeRecuperacao("ana@x.com");

        // O banco guarda só o hash.
        assertThat(recuperacaoRepository.findAll()).hasSize(1);
        assertThat(recuperacaoRepository.findAll().get(0).getTokenHash()).isNotEqualTo(token).hasSize(64);

        // Enquanto não for usado, o pedido não muda a senha atual.
        login("ana@x.com", SENHA);

        executar(HttpMethod.POST, "/api/auth/redefinir-senha", null, redefinirJson(token, "curta"), 400);
        executar(HttpMethod.POST, "/api/auth/redefinir-senha", null, redefinirJson(token, "novaSenha123"), 204);

        assertThat(usuarioRepository.findById(id).orElseThrow().getSenha()).startsWith("$2");
        executar(HttpMethod.GET, "/api/adocoes", sessaoAntiga, null, 401);
        executar(HttpMethod.POST, "/api/auth/login", null,
                "{\"email\":\"ana@x.com\",\"senha\":\"" + SENHA + "\"}", 401);
        login("ana@x.com", "novaSenha123");

        // O link vale uma única vez.
        executar(HttpMethod.POST, "/api/auth/redefinir-senha", null, redefinirJson(token, "outraSenha123"), 400);
        assertThat(recuperacaoRepository.findAll()).isEmpty();
    }

    @Test
    void respostaNaoRevelaSeOEmailTemCadastro() throws Exception {
        criarUsuario("ana@x.com", "11111111111");
        clearInvocations(emailRecuperacao);

        String existente = mvc.perform(post("/api/auth/esqueci-senha").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"ana@x.com\"}"))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        String inexistente = mvc.perform(post("/api/auth/esqueci-senha").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"ninguem@x.com\"}"))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();

        assertThat(existente).isEqualTo(inexistente);
        verify(emailRecuperacao, never()).enviar(eq("ninguem@x.com"), any(), any());
    }

    @Test
    void tokenExpiradoOuInventadoERecusado() throws Exception {
        criarUsuario("ana@x.com", "11111111111");
        String token = pedirTokenDeRecuperacao("ana@x.com");

        var recuperacao = recuperacaoRepository.findAll().get(0);
        recuperacao.setExpiraEm(LocalDateTime.now().minusMinutes(1));
        recuperacaoRepository.save(recuperacao);

        executar(HttpMethod.POST, "/api/auth/redefinir-senha", null, redefinirJson(token, "novaSenha123"), 400);
        executar(HttpMethod.POST, "/api/auth/redefinir-senha", null, redefinirJson("inventado", "novaSenha123"), 400);
        login("ana@x.com", SENHA);
    }

    @Test
    void novoPedidoLogoEmSeguidaNaoReenviaNemInvalidaOLink() throws Exception {
        criarUsuario("ana@x.com", "11111111111");
        String token = pedirTokenDeRecuperacao("ana@x.com");

        clearInvocations(emailRecuperacao);
        executar(HttpMethod.POST, "/api/auth/esqueci-senha", null, "{\"email\":\"ana@x.com\"}", 202);
        verify(emailRecuperacao, never()).enviar(any(), any(), any());

        executar(HttpMethod.POST, "/api/auth/redefinir-senha", null, redefinirJson(token, "novaSenha123"), 204);
    }

    @Test
    void contaDesativadaNaoRecuperaSenhaEExclusaoLimpaOsTokens() throws Exception {
        long id = criarUsuario("ana@x.com", "11111111111");
        String token = pedirTokenDeRecuperacao("ana@x.com");

        executar(HttpMethod.PUT, "/api/admin/usuarios/" + id, admin, adminJson("Ana", "ana@x.com", false, "USUARIO"), 200);
        executar(HttpMethod.POST, "/api/auth/redefinir-senha", null, redefinirJson(token, "novaSenha123"), 400);

        executar(HttpMethod.DELETE, "/api/usuarios/" + id, admin, null, 200);
        assertThat(recuperacaoRepository.findAll()).isEmpty();
    }

    // =====================================================
    // DOAÇÕES
    // =====================================================

    @Test
    void visitanteInformaDoacaoEAdminConfirma() throws Exception {
        long comPix = executar(HttpMethod.POST, "/api/abrigos", admin,
                "{\"nome\":\"Abrigo Pix\",\"chavePix\":\"pix@abrigo.exemplo\"}", 201).get("idAbrigo").asLong();

        JsonNode registrada = executar(HttpMethod.POST, "/api/doacoes", null,
                "{\"idAbrigo\":" + comPix + ",\"valor\":25.50,\"nomeDoador\":\"Ana\",\"emailDoador\":\"ana@x.com\"}", 201);

        assertThat(registrada.get("chavePix").asText()).isEqualTo("pix@abrigo.exemplo");
        assertThat(registrada.has("emailDoador")).isFalse();

        // Anônima também vale.
        executar(HttpMethod.POST, "/api/doacoes", null, "{\"idAbrigo\":" + comPix + ",\"valor\":10}", 201);

        long id = registrada.get("idDoacao").asLong();
        criarUsuario("bia@x.com", "22222222222");
        Cookie bia = login("bia@x.com", SENHA);

        executar(HttpMethod.GET, "/api/admin/doacoes", null, null, 401);
        executar(HttpMethod.GET, "/api/admin/doacoes", bia, null, 403);
        executar(HttpMethod.PATCH, "/api/admin/doacoes/" + id + "/confirmar", bia, null, 403);

        assertThat(executar(HttpMethod.GET, "/api/admin/doacoes?status=INFORMADA", admin, null, 200).get("totalItens").asInt())
                .isEqualTo(2);

        executar(HttpMethod.PATCH, "/api/admin/doacoes/" + id + "/confirmar", admin, null, 200);
        executar(HttpMethod.PATCH, "/api/admin/doacoes/" + id + "/cancelar", admin, null, 409);

        JsonNode resumo = executar(HttpMethod.GET, "/api/admin/resumo", admin, null, 200);
        assertThat(resumo.get("doacoesInformadas").asInt()).isEqualTo(1);
        assertThat(resumo.get("totalDoacoesConfirmadas").decimalValue()).isEqualByComparingTo("25.50");

        // Abrigo com doações preserva o histórico.
        executar(HttpMethod.DELETE, "/api/abrigos/" + comPix, admin, null, 409);
    }

    @Test
    void doacaoValidaValorEChavePix() throws Exception {
        executar(HttpMethod.POST, "/api/doacoes", null, "{\"idAbrigo\":" + idAbrigo + ",\"valor\":10}", 409);

        long comPix = executar(HttpMethod.POST, "/api/abrigos", admin,
                "{\"nome\":\"Abrigo Pix\",\"chavePix\":\"pix@abrigo.exemplo\"}", 201).get("idAbrigo").asLong();

        executar(HttpMethod.POST, "/api/doacoes", null, "{\"idAbrigo\":" + comPix + ",\"valor\":0.5}", 400);
        executar(HttpMethod.POST, "/api/doacoes", null, "{\"idAbrigo\":" + comPix + ",\"valor\":1000000}", 400);
        executar(HttpMethod.POST, "/api/doacoes", null, "{\"idAbrigo\":" + comPix + ",\"valor\":10.123}", 400);
        executar(HttpMethod.POST, "/api/doacoes", null, "{\"idAbrigo\":" + comPix + "}", 400);
        executar(HttpMethod.POST, "/api/doacoes", null, "{\"idAbrigo\":999999,\"valor\":10}", 404);
    }

    // =====================================================
    // DOAÇÃO DE RAÇÃO
    // =====================================================

    @Test
    void visitantePrometeRacaoEAdminRecebe() throws Exception {
        executar(HttpMethod.POST, "/api/admin/racao/necessidades", null,
                "{\"idAbrigo\":" + idAbrigo + ",\"descricao\":\"Ração\",\"metaKg\":100}", 401);
        executar(HttpMethod.POST, "/api/admin/racao/necessidades", admin,
                "{\"idAbrigo\":" + idAbrigo + ",\"descricao\":\"Ração para cães\",\"metaKg\":100}", 201);

        long necessidade = executar(HttpMethod.GET, "/api/racao/necessidades", null, null, 200)
                .get(0).get("idNecessidade").asLong();

        String promessa = "{\"idNecessidade\":" + necessidade + ",\"nomeDoador\":\"Ana\",\"contato\":\"ana@x.com\",\"quantidadeKg\":%d}";

        JsonNode primeira = executar(HttpMethod.POST, "/api/racao/doacoes", null, promessa.formatted(10), 201);
        assertThat(primeira.get("nomeAbrigo").asText()).isEqualTo("Abrigo A");
        long id = primeira.get("idDoacao").asLong();
        executar(HttpMethod.POST, "/api/racao/doacoes", null, promessa.formatted(5), 201);

        JsonNode lista = executar(HttpMethod.GET, "/api/racao/necessidades", null, null, 200).get(0);
        assertThat(lista.get("prometidoKg").asInt()).isEqualTo(15);
        assertThat(lista.get("recebidoKg").asInt()).isZero();
        assertThat(lista.toString()).doesNotContain("ana@x.com");

        criarUsuario("bia@x.com", "22222222222");
        Cookie bia = login("bia@x.com", SENHA);
        executar(HttpMethod.GET, "/api/admin/racao/doacoes", bia, null, 403);
        executar(HttpMethod.PATCH, "/api/admin/racao/doacoes/" + id + "/receber", bia, null, 403);

        executar(HttpMethod.PATCH, "/api/admin/racao/doacoes/" + id + "/receber", admin, null, 200);
        executar(HttpMethod.PATCH, "/api/admin/racao/doacoes/" + id + "/cancelar", admin, null, 409);

        JsonNode depois = executar(HttpMethod.GET, "/api/racao/necessidades", null, null, 200).get(0);
        assertThat(depois.get("recebidoKg").asInt()).isEqualTo(10);
        assertThat(depois.get("prometidoKg").asInt()).isEqualTo(5);

        JsonNode resumo = executar(HttpMethod.GET, "/api/admin/resumo", admin, null, 200);
        assertThat(resumo.get("racaoRecebidaKg").asInt()).isEqualTo(10);
        assertThat(resumo.get("doacoesRacaoPrometidas").asInt()).isEqualTo(1);

        executar(HttpMethod.DELETE, "/api/abrigos/" + idAbrigo, admin, null, 409);

        // Campanha encerrada some da lista pública e não aceita novas promessas.
        executar(HttpMethod.PATCH, "/api/admin/racao/necessidades/" + necessidade + "/encerrar", admin, null, 204);
        executar(HttpMethod.PATCH, "/api/admin/racao/necessidades/" + necessidade + "/encerrar", admin, null, 409);
        assertThat(executar(HttpMethod.GET, "/api/racao/necessidades", null, null, 200)).isEmpty();
        assertThat(executar(HttpMethod.GET, "/api/admin/racao/necessidades", admin, null, 200)).hasSize(1);
        executar(HttpMethod.POST, "/api/racao/doacoes", null, promessa.formatted(1), 409);
    }

    @Test
    void promessaDeRacaoValidaOsDados() throws Exception {
        executar(HttpMethod.POST, "/api/admin/racao/necessidades", admin,
                "{\"idAbrigo\":" + idAbrigo + ",\"descricao\":\"Ração\",\"metaKg\":0}", 400);
        executar(HttpMethod.POST, "/api/admin/racao/necessidades", admin,
                "{\"idAbrigo\":" + idAbrigo + ",\"descricao\":\"Ração\",\"metaKg\":10}", 201);
        long necessidade = executar(HttpMethod.GET, "/api/racao/necessidades", null, null, 200)
                .get(0).get("idNecessidade").asLong();

        executar(HttpMethod.POST, "/api/racao/doacoes", null,
                "{\"idNecessidade\":" + necessidade + ",\"contato\":\"x\",\"quantidadeKg\":1}", 400);
        executar(HttpMethod.POST, "/api/racao/doacoes", null,
                "{\"idNecessidade\":" + necessidade + ",\"nomeDoador\":\"A\",\"contato\":\"x\",\"quantidadeKg\":0}", 400);
        executar(HttpMethod.POST, "/api/racao/doacoes", null,
                "{\"idNecessidade\":" + necessidade + ",\"nomeDoador\":\"A\",\"contato\":\"x\",\"quantidadeKg\":1,\"dataEntrega\":\"2000-01-01\"}", 400);
        executar(HttpMethod.POST, "/api/racao/doacoes", null,
                "{\"idNecessidade\":999999,\"nomeDoador\":\"A\",\"contato\":\"x\",\"quantidadeKg\":1}", 404);
    }

    // =====================================================
    // FOTOS
    // =====================================================

    @Test
    void fotoEEnviadaEntregueSubstituidaERemovidaSemDeixarArquivoOrfao() throws Exception {
        long idAnimal = criarAnimal("Mia");
        MockMultipartFile foto = new MockMultipartFile("foto", "mia.png", "image/png", new byte[]{1});
        byte[] conteudo = {1, 2, 3};

        when(minioService.uploadImagem(any())).thenReturn("a.png", "b.png");
        when(minioService.abrir("a.png"))
                .thenReturn(new MinioService.Arquivo(new ByteArrayInputStream(conteudo), "image/png", conteudo.length));

        mvc.perform(multipart("/api/animais/" + idAnimal + "/foto").file(foto).with(csrf()))
                .andExpect(status().isUnauthorized());

        mvc.perform(multipart("/api/animais/" + idAnimal + "/foto").file(foto).with(csrf()).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fotoUrl").value(org.hamcrest.Matchers.startsWith("/api/animais/" + idAnimal + "/foto")));

        mvc.perform(request(HttpMethod.GET, "/api/animais/" + idAnimal + "/foto"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(conteudo));

        // Editar os dados não apaga a referência da foto enviada.
        JsonNode editado = executar(HttpMethod.PUT, "/api/animais/" + idAnimal, admin, animalJson("Mia", "DISPONIVEL"), 200);
        assertThat(editado.get("fotoUrl").asText()).startsWith("/api/animais/");

        // Substituir remove o arquivo anterior.
        mvc.perform(multipart("/api/animais/" + idAnimal + "/foto").file(foto).with(csrf()).cookie(admin))
                .andExpect(status().isOk());
        verify(minioService).remover("a.png");

        // Remover limpa referência e arquivo.
        JsonNode semFoto = executar(HttpMethod.DELETE, "/api/animais/" + idAnimal + "/foto", admin, null, 200);
        assertThat(semFoto.get("fotoUrl").isNull()).isTrue();
        verify(minioService).remover("b.png");
        executar(HttpMethod.GET, "/api/animais/" + idAnimal + "/foto", null, null, 404);
    }

    @Test
    void falhaNoArmazenamentoNaoAlteraOAnimal() throws Exception {
        long idAnimal = criarAnimal("Mia");
        MockMultipartFile foto = new MockMultipartFile("foto", "mia.png", "image/png", new byte[]{1});

        when(minioService.uploadImagem(any())).thenThrow(new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "Serviço de armazenamento de imagens indisponível"));

        mvc.perform(multipart("/api/animais/" + idAnimal + "/foto").file(foto).with(csrf()).cookie(admin))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensagem").value("Serviço de armazenamento de imagens indisponível"));

        assertThat(executar(HttpMethod.GET, "/api/animais/" + idAnimal, null, null, 200).get("fotoUrl").isNull()).isTrue();
        verify(minioService, never()).remover(any());
    }

    @Test
    void excluirAnimalRemoveAFoto() throws Exception {
        long idAnimal = criarAnimal("Mia");
        MockMultipartFile foto = new MockMultipartFile("foto", "mia.png", "image/png", new byte[]{1});

        when(minioService.uploadImagem(any())).thenReturn("arquivo.png");

        mvc.perform(multipart("/api/animais/" + idAnimal + "/foto").file(foto).with(csrf()).cookie(admin))
                .andExpect(status().isOk());

        executar(HttpMethod.DELETE, "/api/animais/" + idAnimal, admin, null, 204);
        verify(minioService).remover("arquivo.png");
    }

    // =====================================================
    // AUXILIARES
    // =====================================================

    private long criarUsuario(String email, String cpf) throws Exception {
        String corpo = "{\"nome\":\"Teste\",\"email\":\"" + email + "\",\"cpf\":\"" + cpf
                + "\",\"idade\":30,\"senha\":\"" + SENHA + "\"}";

        return executar(HttpMethod.POST, "/api/usuarios", null, corpo, 201).get("usuario").get("id").asLong();
    }

    private long criarAnimal(String nome) throws Exception {
        String corpo = "{\"nome\":\"" + nome + "\",\"especie\":\"Gato\",\"idade\":2,\"idAbrigo\":" + idAbrigo + "}";

        return executar(HttpMethod.POST, "/api/animais", admin, corpo, 201).get("id").asLong();
    }

    private long criarAdocao(Cookie sessao, long idUsuario, long idAnimal) throws Exception {
        return executar(HttpMethod.POST, "/api/adocoes", sessao, adocaoJson(idUsuario, idAnimal), 201).get("idAdocao").asLong();
    }

    private String statusDoAnimal(long idAnimal) throws Exception {
        return executar(HttpMethod.GET, "/api/animais/" + idAnimal, null, null, 200).get("status").asText();
    }

    private String animalJson(String nome, String status) {
        return "{\"nome\":\"" + nome + "\",\"especie\":\"Gato\",\"idade\":2,\"status\":\"" + status
                + "\",\"idAbrigo\":" + idAbrigo + "}";
    }

    private String adocaoJson(long idUsuario, long idAnimal) {
        return "{\"idUsuario\":" + idUsuario + ",\"idAnimal\":" + idAnimal + "}";
    }

    private String adminJson(String nome, String email, boolean ativo, String perfil) {
        return "{\"nome\":\"" + nome + "\",\"email\":\"" + email + "\",\"idade\":30,\"ativo\":" + ativo
                + ",\"perfil\":\"" + perfil + "\"}";
    }

    private Cookie login(String email, String senha) throws Exception {
        String corpo = "{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}";

        return mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getCookie("adocao_sessao");
    }

    private JsonNode executar(HttpMethod metodo, String url, Cookie sessao, String corpo, int statusEsperado) throws Exception {
        MockHttpServletRequestBuilder requisicao = request(metodo, url).with(csrf());

        if (sessao != null) {
            requisicao.cookie(sessao);
        }

        if (corpo != null) {
            requisicao.contentType(MediaType.APPLICATION_JSON).content(corpo);
        }

        String resposta = mvc.perform(requisicao)
                .andExpect(status().is(statusEsperado))
                .andReturn()
                .getResponse()
                .getContentAsString();

        return resposta.isEmpty() ? objectMapper.nullNode() : objectMapper.readTree(resposta);
    }
}
