package br.com.adocao.system.controller;

import br.com.adocao.system.docs.UsuarioControllerDoc;
import br.com.adocao.system.dto.TrocaSenhaRequestDTO;
import br.com.adocao.system.dto.UsuarioPerfilRequestDTO;
import br.com.adocao.system.dto.UsuarioRequestDTO;
import br.com.adocao.system.dto.UsuarioResponseDTO;
import br.com.adocao.system.model.Usuario;
import br.com.adocao.system.security.CookieSessao;
import br.com.adocao.system.service.UsuarioService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@AllArgsConstructor
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController implements UsuarioControllerDoc {

    private final UsuarioService usuarioService;
    private final CookieSessao cookieSessao;

    // CREATE
    // POST http://localhost:8080/api/usuarios
    @Override
    @PostMapping
    public ResponseEntity<Map<String, Object>> criar(
            @Valid @RequestBody UsuarioRequestDTO dto) {

        UsuarioResponseDTO novo = usuarioService.criar(dto);

        Map<String, Object> resposta = new HashMap<>();
        resposta.put("mensagem", "Usuário cadastrado com sucesso!");
        resposta.put("usuario", novo);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(resposta);
    }

    // BUSCAR POR ID
    // GET http://localhost:8080/api/usuarios/1
    @Override
    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponseDTO> buscar(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                usuarioService.buscar(id)
        );
    }


    // BUSCAR POR NOME  //GET http://localhost:8080/api/usuarios/nome?nome=
    @Override
    @GetMapping("/nome")
    public ResponseEntity<List<UsuarioResponseDTO>> buscarPorNome(
            @RequestParam String nome) {

        List<UsuarioResponseDTO> usuarios = usuarioService.buscarPorNome(nome);

        if (usuarios.isEmpty()) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.ok(usuarios);
    }

    // LISTAR GET http://localhost:8080/api/usuarios
    @Override
    @GetMapping
    public ResponseEntity<List<UsuarioResponseDTO>> listar(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String nome,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Page<UsuarioResponseDTO> usuarios = usuarioService.listar(status, nome, page, size);

        if (usuarios.isEmpty()) {
            return ResponseEntity.noContent()
                    .header("X-Total-Count", String.valueOf(usuarios.getTotalElements()))
                    .header("X-Total-Pages", String.valueOf(usuarios.getTotalPages()))
                    .build();
        }

        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(usuarios.getTotalElements()))
                .header("X-Total-Pages", String.valueOf(usuarios.getTotalPages()))
                .body(usuarios.getContent());
    }

    // PUT http://localhost:8080/api/usuarios/{id}
    @Override
    @PutMapping("/{id}")
    public ResponseEntity<UsuarioResponseDTO> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioPerfilRequestDTO dto) {

        return ResponseEntity.ok(usuarioService.atualizar(id, dto)
        );
    }

    // PUT http://localhost:8080/api/usuarios/{id}/senha
    @Override
    @PutMapping("/{id}/senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void trocarSenha(
            @PathVariable Long id,
            @Valid @RequestBody TrocaSenhaRequestDTO dto,
            HttpServletResponse response) {

        Usuario usuario = usuarioService.trocarSenha(id, dto);

        // Sessões anteriores deixam de valer; a atual recebe um novo cookie.
        cookieSessao.emitir(response, usuario);
    }

    // DELETE http://localhost:8080/api/usuarios/{id}
    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deletar(
            @PathVariable Long id) {

        usuarioService.deletar(id);

        Map<String, Object> resposta = new HashMap<>();
        resposta.put("mensagem", "Usuário excluído com sucesso!");
        resposta.put("status", 200);

        return ResponseEntity.ok(resposta);
    }
}
