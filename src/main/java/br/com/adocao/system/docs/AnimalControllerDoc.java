package br.com.adocao.system.docs;

import br.com.adocao.system.dto.AnimalRequestDTO;
import br.com.adocao.system.dto.AnimalResponseDTO;
import br.com.adocao.system.dto.error.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

@Tag(
        name = "Animais",
        description = "Gerenciamento dos animais disponíveis para adoção"
)
public interface AnimalControllerDoc {

    @Operation(
            summary = "Cadastrar animal",
            description = "Cadastra um novo animal no sistema."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Animal cadastrado com sucesso"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados do animal inválidos",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            )
    })
    ResponseEntity<AnimalResponseDTO> salvar(
            AnimalRequestDTO dto
    );

    @Operation(
            summary = "Listar animais",
            description = """
                    Lista os animais com paginação no banco. Os filtros status, nome (parte do nome)
                    e especie (exata) podem ser combinados. A ordem aceita recentes (padrão) ou nome.
                    O tamanho máximo da página é 100. Os totais vêm nos cabeçalhos X-Total-Count e X-Total-Pages.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Animais encontrados"
            ),
            @ApiResponse(
                    responseCode = "204",
                    description = "Nenhum animal encontrado"
            )
    })
    ResponseEntity<List<AnimalResponseDTO>> listar(
            String status,
            String nome,
            String especie,
            String ordem,
            int page,
            int size
    );

    @Operation(
            summary = "Listar espécies",
            description = "Retorna as espécies cadastradas, para uso em filtros."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Espécies encontradas"
    )
    List<String> listarEspecies();

    @Operation(
            summary = "Buscar animal por ID",
            description = "Retorna os dados de um animal existente."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Animal encontrado"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Animal não encontrado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            )
    })
    ResponseEntity<AnimalResponseDTO> buscar(Long id);

    @Operation(
            summary = "Enviar foto do animal",
            description = "Armazena uma imagem JPEG, PNG ou WebP de até 5 MB no MinIO. Exige perfil de administrador."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Foto enviada com sucesso"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Arquivo não é uma imagem aceita",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Animal não encontrado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "413",
                    description = "Arquivo acima do tamanho máximo",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "503",
                    description = "Armazenamento de imagens indisponível",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            )
    })
    ResponseEntity<AnimalResponseDTO> enviarFoto(Long id, MultipartFile foto);

    @Operation(
            summary = "Abrir foto do animal",
            description = "Entrega a imagem armazenada. O MinIO não é acessado diretamente pelo navegador."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Imagem do animal"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Animal ou foto não encontrados",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            )
    })
    ResponseEntity<InputStreamResource> abrirFoto(Long id);

    @Operation(
            summary = "Remover foto do animal",
            description = "Remove a foto enviada, a referência no animal e o arquivo no MinIO. Exige perfil de administrador."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Foto removida"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Animal ou foto não encontrados",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            )
    })
    ResponseEntity<AnimalResponseDTO> removerFoto(Long id);

    @Operation(
            summary = "Atualizar animal",
            description = "Atualiza os dados de um animal existente."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Animal atualizado com sucesso"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Animal não encontrado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            )
    })
    ResponseEntity<AnimalResponseDTO> atualizar(
            Long id,
            AnimalRequestDTO dto
    );

    @Operation(
            summary = "Remover animal por ID",
            description = "Remove um animal cadastrado no sistema."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "204",
                    description = "Animal removido com sucesso"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Animal não encontrado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ApiErrorResponse.class
                            )
                    )
            )
    })
    ResponseEntity<Void> deletar(Long id);
}