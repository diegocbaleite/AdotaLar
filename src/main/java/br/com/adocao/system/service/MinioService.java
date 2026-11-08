package br.com.adocao.system.service;

import io.minio.*;
import io.minio.errors.ErrorResponseException;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.UUID;

@Slf4j
@Service
public class MinioService {

    private static final long TAMANHO_MAXIMO = 5L * 1024 * 1024;

    public record Arquivo(InputStream conteudo, String contentType, long tamanho) {
    }

    private final MinioClient minioClient;
    private final String bucketName;

    public MinioService(
            @Value("${minio.url}") String url,
            @Value("${minio.access-key}") String accessKey,
            @Value("${minio.secret-key}") String secretKey,
            @Value("${minio.bucket}") String bucketName) {
        this.bucketName = bucketName;
        this.minioClient = MinioClient.builder()
                .endpoint(url)
                .credentials(accessKey, secretKey)
                // Com o MinIO lento, a falha precisa ser rápida para não prender as requisições.
                .httpClient(new OkHttpClient.Builder()
                        .connectTimeout(Duration.ofSeconds(3))
                        .readTimeout(Duration.ofSeconds(30))
                        .writeTimeout(Duration.ofSeconds(30))
                        .build())
                .build();
    }

    public String uploadImagem(MultipartFile file) {
        TipoImagem tipo = validarImagem(file);
        String fileName = UUID.randomUUID() + "." + tipo.extensao;

        try (InputStream inputStream = file.getInputStream()) {
            // Cria o bucket se não existir
            boolean exists = minioClient.bucketExists(
                    BucketExistsArgs.builder().bucket(bucketName).build());
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
            }

            // Envia o arquivo
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(fileName)
                            .stream(inputStream, file.getSize(), -1)
                            .contentType(tipo.contentType)
                            .build()
            );
        } catch (Exception e) {
            log.error("Falha ao enviar imagem para o MinIO", e);
            throw armazenamentoIndisponivel();
        }

        return fileName;
    }

    // A API entrega a imagem: assim o MinIO não precisa ficar exposto nem ter endereço público.
    public Arquivo abrir(String fileName) {
        try {
            StatObjectResponse dados = minioClient.statObject(
                    StatObjectArgs.builder().bucket(bucketName).object(fileName).build());

            InputStream conteudo = minioClient.getObject(
                    GetObjectArgs.builder().bucket(bucketName).object(fileName).build());

            return new Arquivo(conteudo, dados.contentType(), dados.size());
        } catch (ErrorResponseException e) {
            if ("NoSuchKey".equals(e.errorResponse().code()) || "NoSuchBucket".equals(e.errorResponse().code())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Foto não encontrada no armazenamento");
            }
            log.error("Falha ao ler imagem do MinIO", e);
            throw armazenamentoIndisponivel();
        } catch (Exception e) {
            log.error("Falha ao ler imagem do MinIO", e);
            throw armazenamentoIndisponivel();
        }
    }

    // A falha não desfaz a operação principal: no pior caso sobra um arquivo sem uso, registrado no log.
    public void remover(String fileName) {
        try {
            minioClient.removeObject(
                    RemoveObjectArgs.builder().bucket(bucketName).object(fileName).build());
        } catch (Exception e) {
            log.warn("Não foi possível remover o arquivo {} do MinIO", fileName, e);
        }
    }

    // Valida pelo conteúdo do arquivo, pois nome e Content-Type são informados pelo cliente.
    private TipoImagem validarImagem(MultipartFile file) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A foto está vazia");
        }

        if (file.getSize() > TAMANHO_MAXIMO) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "A foto deve ter no máximo 5 MB");
        }

        try (InputStream inputStream = file.getInputStream()) {
            byte[] inicio = inputStream.readNBytes(12);

            return Arrays.stream(TipoImagem.values())
                    .filter(tipo -> tipo.corresponde(inicio))
                    .findFirst()
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "A foto deve ser uma imagem JPEG, PNG ou WebP"
                    ));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Não foi possível ler a foto");
        }
    }

    private ResponseStatusException armazenamentoIndisponivel() {
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Serviço de armazenamento de imagens indisponível"
        );
    }

    private enum TipoImagem {
        JPEG("jpg", "image/jpeg"),
        PNG("png", "image/png"),
        WEBP("webp", "image/webp");

        private final String extensao;
        private final String contentType;

        TipoImagem(String extensao, String contentType) {
            this.extensao = extensao;
            this.contentType = contentType;
        }

        private boolean corresponde(byte[] b) {
            return switch (this) {
                case JPEG -> b.length >= 3
                        && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
                case PNG -> b.length >= 8
                        && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                        && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A;
                case WEBP -> b.length >= 12
                        && "RIFF".equals(new String(b, 0, 4, StandardCharsets.US_ASCII))
                        && "WEBP".equals(new String(b, 8, 4, StandardCharsets.US_ASCII));
            };
        }
    }
}
