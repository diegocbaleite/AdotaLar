package br.com.adocao.system.docs;

import br.com.adocao.system.dto.AdocaoRequestDTO;
import br.com.adocao.system.dto.AdocaoResponseDTO;
import br.com.adocao.system.dto.error.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

@Tag(name = "Adoções", description = "Solicitações de adoção: PENDENTE -> APROVADA, RECUSADA ou CANCELADA; APROVADA -> DESFEITA")
public interface AdocaoControllerDoc {

    @Operation(summary = "Cadastrar uma adoção", description = "Registra uma solicitação de adoção para o próprio usuário. Administradores podem registrar para qualquer usuário.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Adoção cadastrada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Solicitação em nome de outro usuário",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Usuário ou animal não encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Animal indisponível ou solicitação duplicada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    AdocaoResponseDTO salvar(AdocaoRequestDTO dto);

    @Operation(summary = "Listar adoções", description = "Administradores veem todas as adoções; usuários veem apenas as próprias. Para listas paginadas, use GET /api/admin/adocoes.")
    @ApiResponse(responseCode = "200", description = "Lista de adoções retornada")
    List<AdocaoResponseDTO> listar();

    @Operation(summary = "Buscar adoção por ID", description = "Retorna uma adoção do próprio usuário. Administradores podem consultar qualquer adoção.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Adoção encontrada"),
            @ApiResponse(responseCode = "403", description = "Adoção de outro usuário",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Adoção não encontrada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    AdocaoResponseDTO buscar(Long id);

    @Operation(summary = "Atualizar adoção", description = "Troca o animal (ou, se administrador, o usuário) de uma solicitação pendente.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Adoção atualizada com sucesso"),
            @ApiResponse(responseCode = "403", description = "Adoção de outro usuário",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Adoção, usuário ou animal não encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Solicitação não pendente, animal indisponível ou solicitação duplicada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    AdocaoResponseDTO atualizar(Long id, AdocaoRequestDTO dto);

    @Operation(summary = "Cancelar solicitação", description = "Encerra uma solicitação pendente e mantém o registro no histórico.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Solicitação cancelada"),
            @ApiResponse(responseCode = "403", description = "Adoção de outro usuário",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Adoção não encontrada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "A solicitação não está pendente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    AdocaoResponseDTO cancelar(Long id);

    @Operation(summary = "Aprovar adoção", description = "Aprova a solicitação, marca o animal como adotado e recusa as demais solicitações pendentes dele. Exige perfil de administrador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Adoção aprovada com sucesso"),
            @ApiResponse(responseCode = "403", description = "Exige perfil de administrador",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Adoção não encontrada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Solicitação não pendente ou animal indisponível",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    AdocaoResponseDTO aprovar(Long id);

    @Operation(summary = "Desfazer adoção", description = "Encerra uma adoção aprovada e devolve o animal para DISPONIVEL. As solicitações recusadas não são reabertas. Exige perfil de administrador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Adoção desfeita"),
            @ApiResponse(responseCode = "403", description = "Exige perfil de administrador",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Adoção não encontrada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "A adoção não está aprovada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    AdocaoResponseDTO desfazer(Long id);
}
