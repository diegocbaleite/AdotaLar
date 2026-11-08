package br.com.adocao.system;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

// Repete os cabeçalhos enviados pelo nginx ao Tomcat real, pois o MockMvc ignora X-Forwarded-*.
// Usa socket porque os clientes HTTP do Java não permitem definir o cabeçalho Host.
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "cors.origens=http://cliente-externo.exemplo")
class ProxyTomcatRealTest {

    @LocalServerPort
    private int porta;

    @Test
    void siteAtrasDoNginxEMesmaOrigemEmQualquerEndereco() throws IOException {
        assertThat(status("192.168.0.10:5180", "http://192.168.0.10:5180", "X-Forwarded-Proto: http\r\nX-Forwarded-Port: 5180\r\n"))
                .isEqualTo(200);
    }

    @Test
    void siteDeTerceiroContinuaRecusado() throws IOException {
        assertThat(status("192.168.0.10:5180", "http://site-de-terceiro.exemplo", "X-Forwarded-Proto: http\r\nX-Forwarded-Port: 5180\r\n"))
                .isEqualTo(403);
    }

    @Test
    void clienteExternoConfiguradoEAceito() throws IOException {
        assertThat(status("192.168.0.10:5180", "http://cliente-externo.exemplo", "X-Forwarded-Proto: http\r\nX-Forwarded-Port: 5180\r\n"))
                .isEqualTo(200);
    }

    private int status(String host, String origem, String encaminhamento) throws IOException {
        try (Socket socket = new Socket("127.0.0.1", porta)) {
            String requisicao = "GET /api/auth/sessao HTTP/1.1\r\n"
                    + "Host: " + host + "\r\n"
                    + "Origin: " + origem + "\r\n"
                    + encaminhamento
                    + "Connection: close\r\n\r\n";
            socket.getOutputStream().write(requisicao.getBytes(StandardCharsets.US_ASCII));
            socket.getOutputStream().flush();

            String resposta = new String(socket.getInputStream().readAllBytes(), StandardCharsets.ISO_8859_1);
            return Integer.parseInt(resposta.split(" ", 3)[1]);
        }
    }
}
