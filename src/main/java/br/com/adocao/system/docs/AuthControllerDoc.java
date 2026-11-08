package br.com.adocao.system.docs;

import br.com.adocao.system.dto.EsqueciSenhaRequestDTO;
import br.com.adocao.system.dto.LoginRequestDTO;
import br.com.adocao.system.dto.RedefinirSenhaRequestDTO;
import br.com.adocao.system.dto.SessaoResponseDTO;
import br.com.adocao.system.dto.error.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;

@Tag(name = "Autenticação", description = "Sessão em cookie HttpOnly; escritas exigem o cabeçalho X-XSRF-TOKEN")
public interface AuthControllerDoc {

    @Operation(summary = "Fazer login", description = "Valida as credenciais e grava o cookie de sessão.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login realizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "E-mail ou senha inválidos",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    SessaoResponseDTO login(LoginRequestDTO dto, @Parameter(hidden = true) HttpServletResponse response);

    @Operation(summary = "Solicitar recuperação de senha", description = "Envia um link válido por 30 minutos. A resposta é a mesma para e-mails com e sem cadastro.")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Pedido aceito"),
            @ApiResponse(responseCode = "400", description = "E-mail inválido",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    void esqueciSenha(EsqueciSenhaRequestDTO dto);

    @Operation(summary = "Redefinir a senha", description = "Usa o token do link, que vale uma única vez, e encerra todas as sessões do usuário.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Senha redefinida"),
            @ApiResponse(responseCode = "400", description = "Link inválido ou expirado, ou senha fora das regras",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    void redefinirSenha(RedefinirSenhaRequestDTO dto);

    @Operation(summary = "Consultar a sessão", description = "Informa quem está autenticado. Sem sessão válida, retorna autenticado = false.")
    @ApiResponse(responseCode = "200", description = "Situação da sessão")
    SessaoResponseDTO sessao();

    @Operation(summary = "Encerrar a sessão", description = "Remove o cookie de sessão.")
    @ApiResponse(responseCode = "204", description = "Sessão encerrada")
    void logout(@Parameter(hidden = true) HttpServletResponse response);
}
