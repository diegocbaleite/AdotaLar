package br.com.adocao.system.docs;

import br.com.adocao.system.dto.DoacaoRegistradaDTO;
import br.com.adocao.system.dto.DoacaoRequestDTO;
import br.com.adocao.system.dto.DoacaoResponseDTO;
import br.com.adocao.system.dto.PaginaDTO;
import br.com.adocao.system.dto.error.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Doações", description = "Doações por PIX direto ao abrigo. O sistema não processa pagamentos: registra a intenção, e o administrador confirma o recebimento.")
public interface DoacaoControllerDoc {

    @Operation(summary = "Informar uma doação", description = "Aberto a qualquer pessoa, sem login. Retorna a chave PIX do abrigo. Nome, e-mail e mensagem são opcionais.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Doação registrada; falta pagar pelo PIX"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Abrigo não encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "O abrigo não tem chave PIX cadastrada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    DoacaoRegistradaDTO informar(DoacaoRequestDTO dto);

    @Operation(summary = "Listar doações", description = "Lista paginada, com filtro opcional por status. Exige perfil de administrador.")
    @ApiResponse(responseCode = "200", description = "Página de doações")
    PaginaDTO<DoacaoResponseDTO> listar(String status, int page, int size);

    @Operation(summary = "Confirmar recebimento", description = "Marca como CONFIRMADA uma doação INFORMADA. Exige perfil de administrador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Doação confirmada"),
            @ApiResponse(responseCode = "409", description = "A doação já foi analisada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    DoacaoResponseDTO confirmar(Long id);

    @Operation(summary = "Cancelar doação", description = "Marca como CANCELADA uma doação INFORMADA, quando o pagamento não chegou. Exige perfil de administrador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Doação cancelada"),
            @ApiResponse(responseCode = "409", description = "A doação já foi analisada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    DoacaoResponseDTO cancelar(Long id);
}
