package br.com.adocao.system.docs;

import br.com.adocao.system.dto.AdocaoResponseDTO;
import br.com.adocao.system.dto.PaginaDTO;
import br.com.adocao.system.dto.ResumoAdminDTO;
import br.com.adocao.system.dto.UsuarioAdminRequestDTO;
import br.com.adocao.system.dto.UsuarioResponseDTO;
import br.com.adocao.system.dto.error.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Administração", description = "Operações exclusivas do perfil ADMIN")
public interface AdminControllerDoc {

    @Operation(summary = "Resumo do painel", description = "Indicadores calculados com consultas agregadas no banco.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resumo calculado"),
            @ApiResponse(responseCode = "403", description = "Exige perfil de administrador",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    ResumoAdminDTO resumo();

    @Operation(summary = "Listar adoções", description = "Lista paginada, da mais recente para a mais antiga, com filtro opcional por status.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de adoções"),
            @ApiResponse(responseCode = "400", description = "Status ou paginação inválidos",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    PaginaDTO<AdocaoResponseDTO> listarAdocoes(String status, int page, int size);

    @Operation(summary = "Editar usuário", description = "Altera dados, situação e perfil. Não altera CPF nem senha.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuário atualizado"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "E-mail em uso ou remoção do último administrador",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    UsuarioResponseDTO atualizarUsuario(Long id, UsuarioAdminRequestDTO dto);
}
