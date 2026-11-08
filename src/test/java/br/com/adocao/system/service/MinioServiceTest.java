package br.com.adocao.system.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MinioServiceTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};

    private final MinioService minioService =
            new MinioService("http://localhost:1", "chave", "segredo", "adocao");

    @Test
    void recusaArquivoQueNaoEhImagemMesmoComContentTypeDeImagem() {
        MockMultipartFile falsaImagem = new MockMultipartFile(
                "foto", "foto.png", "image/png", "<script>alert(1)</script>".getBytes());

        assertStatus(falsaImagem, HttpStatus.BAD_REQUEST);
    }

    @Test
    void recusaArquivoVazioEAcimaDoLimite() {
        assertStatus(new MockMultipartFile("foto", "foto.png", "image/png", new byte[0]), HttpStatus.BAD_REQUEST);
        assertStatus(
                new MockMultipartFile("foto", "foto.png", "image/png", new byte[5 * 1024 * 1024 + 1]),
                HttpStatus.PAYLOAD_TOO_LARGE);
    }

    @Test
    void imagemValidaComArmazenamentoForaDoArRetorna503() {
        assertStatus(new MockMultipartFile("foto", "foto.png", "image/png", PNG), HttpStatus.SERVICE_UNAVAILABLE);
    }

    private void assertStatus(MockMultipartFile arquivo, HttpStatus esperado) {
        assertThatThrownBy(() -> minioService.uploadImagem(arquivo))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex ->
                        assertThat(ex.getStatusCode()).isEqualTo(esperado));
    }
}
