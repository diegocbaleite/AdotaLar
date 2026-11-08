package br.com.adocao.system.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Roda apenas com um MinIO real disponível (no CI, ou informando as variáveis localmente).
@EnabledIfEnvironmentVariable(named = "MINIO_TEST_URL", matches = ".+")
class MinioRealIntegrationTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4};

    @Test
    void enviaLeERemoveUmaImagem() throws Exception {
        MinioService minioService = new MinioService(
                System.getenv("MINIO_TEST_URL"),
                System.getenv("MINIO_ACCESS_KEY"),
                System.getenv("MINIO_SECRET_KEY"),
                "adocao-teste");

        String nome = minioService.uploadImagem(new MockMultipartFile("foto", "x.bin", "text/plain", PNG));

        MinioService.Arquivo arquivo = minioService.abrir(nome);
        assertThat(arquivo.contentType()).isEqualTo("image/png");
        try (var conteudo = arquivo.conteudo()) {
            assertThat(conteudo.readAllBytes()).isEqualTo(PNG);
        }

        minioService.remover(nome);

        assertThatThrownBy(() -> minioService.abrir(nome))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex ->
                        assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
