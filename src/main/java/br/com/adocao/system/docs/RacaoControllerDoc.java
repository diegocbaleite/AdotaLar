package br.com.adocao.system.docs;

import br.com.adocao.system.dto.DoacaoRacaoRegistradaDTO;
import br.com.adocao.system.dto.DoacaoRacaoRequestDTO;
import br.com.adocao.system.dto.DoacaoRacaoResponseDTO;
import br.com.adocao.system.dto.NecessidadeRacaoDTO;
import br.com.adocao.system.dto.NecessidadeRacaoRequestDTO;
import br.com.adocao.system.dto.PaginaDTO;
import br.com.adocao.system.dto.error.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

@Tag(name = "Doação de ração", description = "Campanhas dos abrigos e promessas de entrega, confirmadas pelo administrador ao receber")
public interface RacaoControllerDoc {

    @Operation(summary = "Listar campanhas ativas", description = "Público. Mostra meta, kg recebidos e kg prometidos, sem dados dos doadores.")
    @ApiResponse(responseCode = "200", description = "Campanhas ativas")
    List<NecessidadeRacaoDTO> listarAtivas();

    @Operation(summary = "Prometer uma doação", description = "Aberto a qualquer pessoa, sem login. Retorna onde entregar.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Promessa registrada"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Campanha não encontrada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Campanha encerrada",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    DoacaoRacaoRegistradaDTO prometer(DoacaoRacaoRequestDTO dto);

    @Operation(summary = "Listar todas as campanhas", description = "Inclui as encerradas. Exige perfil de administrador.")
    @ApiResponse(responseCode = "200", description = "Campanhas")
    List<NecessidadeRacaoDTO> listarTodas();

    @Operation(summary = "Criar campanha", description = "Exige perfil de administrador.")
    @ApiResponse(responseCode = "201", description = "Campanha criada")
    void criar(NecessidadeRacaoRequestDTO dto);

    @Operation(summary = "Encerrar campanha", description = "Deixa de aceitar promessas; as já feitas continuam valendo. Exige perfil de administrador.")
    @ApiResponse(responseCode = "204", description = "Campanha encerrada")
    void encerrar(Long id);

    @Operation(summary = "Listar doações de ração", description = "Lista paginada, com contato do doador. Exige perfil de administrador.")
    @ApiResponse(responseCode = "200", description = "Página de doações")
    PaginaDTO<DoacaoRacaoResponseDTO> listarDoacoes(String status, int page, int size);

    @Operation(summary = "Marcar como recebida", description = "Só a partir de PROMETIDA. Exige perfil de administrador.")
    @ApiResponse(responseCode = "200", description = "Doação recebida")
    DoacaoRacaoResponseDTO receber(Long id);

    @Operation(summary = "Cancelar doação de ração", description = "Só a partir de PROMETIDA. Exige perfil de administrador.")
    @ApiResponse(responseCode = "200", description = "Doação cancelada")
    DoacaoRacaoResponseDTO cancelar(Long id);
}
