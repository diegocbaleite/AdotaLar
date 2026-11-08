package br.com.adocao.system;

import br.com.adocao.system.repository.AbrigoRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Repete o caminho do navegador, com cookie e cabeçalho reais. Fica separado porque o atalho
// csrf() dos testes troca o repositório de tokens no filtro compartilhado do contexto.
@SpringBootTest(properties = "jwt.expiracao-minutos=119")
@AutoConfigureMockMvc
@DirtiesContext
class CsrfFluxoRealTest {

    private static final String NOME_ABRIGO = "Abrigo do fluxo real de CSRF";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AbrigoRepository abrigoRepository;

    @AfterEach
    void limpar() {
        abrigoRepository.findAll().stream()
                .filter(abrigo -> abrigo.getNome().startsWith(NOME_ABRIGO))
                .forEach(abrigoRepository::delete);
    }

    @Test
    void tokenContinuaValidoDepoisDoLoginEEntreRequisicoes() throws Exception {
        Cookie csrf = mvc.perform(get("/api/auth/sessao"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getCookie("XSRF-TOKEN");

        assertThat(csrf).isNotNull();

        MockHttpServletResponse login = mvc.perform(post("/api/auth/login")
                        .cookie(csrf)
                        .header("X-XSRF-TOKEN", csrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@adocao.local\",\"senha\":\"admin12345\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse();

        Cookie sessao = login.getCookie("adocao_sessao");

        // Com o cookie já emitido, uma leitura autenticada não pode apagá-lo nem trocá-lo.
        MockHttpServletResponse leitura = mvc.perform(get("/api/auth/sessao").cookie(sessao, csrf))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse();

        assertThat(leitura.getHeaders("Set-Cookie")).noneMatch(valor -> valor.startsWith("XSRF-TOKEN"));

        for (int i = 1; i <= 2; i++) {
            mvc.perform(post("/api/abrigos")
                            .cookie(sessao, csrf)
                            .header("X-XSRF-TOKEN", csrf.getValue())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nome\":\"" + NOME_ABRIGO + " " + i + "\"}"))
                    .andExpect(status().isCreated());
        }

        // Token errado continua sendo recusado.
        mvc.perform(post("/api/abrigos")
                        .cookie(sessao, csrf)
                        .header("X-XSRF-TOKEN", "token-errado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"" + NOME_ABRIGO + " 3\"}"))
                .andExpect(status().isForbidden());
    }
}
