package br.com.adocao.system.controller;

import br.com.adocao.system.docs.AnimalControllerDoc;
import br.com.adocao.system.dto.AnimalRequestDTO;
import br.com.adocao.system.dto.AnimalResponseDTO;
import br.com.adocao.system.service.AnimalService;
import br.com.adocao.system.service.MinioService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/api/animais")
public class AnimalController implements AnimalControllerDoc {

    private final AnimalService animalService;


    // POST /api/animais
    @Override
    @PostMapping
    public ResponseEntity<AnimalResponseDTO> salvar(
            @Valid @RequestBody AnimalRequestDTO dto) {

        AnimalResponseDTO animal = animalService.criar(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(animal);
    }

    // READ
    // GET /api/animais
    @Override
    @GetMapping
    public ResponseEntity<List<AnimalResponseDTO>> listar(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String especie,
            @RequestParam(required = false) String ordem,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Page<AnimalResponseDTO> animais =
                animalService.listar(status, nome, especie, ordem, page, size);

        if (animais.isEmpty()) {
            return ResponseEntity.noContent()
                    .header("X-Total-Count", String.valueOf(animais.getTotalElements()))
                    .header("X-Total-Pages", String.valueOf(animais.getTotalPages()))
                    .build();
        }

        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(animais.getTotalElements()))
                .header("X-Total-Pages", String.valueOf(animais.getTotalPages()))
                .body(animais.getContent());
    }

    // GET /api/animais/especies
    @Override
    @GetMapping("/especies")
    public List<String> listarEspecies() {
        return animalService.listarEspecies();
    }

    // GET /api/animais/{id}
    @Override
    @GetMapping("/{id}")
    public ResponseEntity<AnimalResponseDTO> buscar(
            @PathVariable Long id) {

        return ResponseEntity.ok(animalService.buscar(id));
    }

    // POST /api/animais/{id}/foto
    @Override
    @PostMapping(value = "/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AnimalResponseDTO> enviarFoto(
            @PathVariable Long id,
            @RequestPart("foto") MultipartFile foto) {

        return ResponseEntity.ok(animalService.salvarFoto(id, foto));
    }

    // GET /api/animais/{id}/foto
    @Override
    @GetMapping("/{id}/foto")
    public ResponseEntity<InputStreamResource> abrirFoto(
            @PathVariable Long id) {

        MinioService.Arquivo foto = animalService.abrirFoto(id);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic())
                .contentType(MediaType.parseMediaType(foto.contentType()))
                .contentLength(foto.tamanho())
                .body(new InputStreamResource(foto.conteudo()));
    }

    // DELETE /api/animais/{id}/foto
    @Override
    @DeleteMapping("/{id}/foto")
    public ResponseEntity<AnimalResponseDTO> removerFoto(
            @PathVariable Long id) {

        return ResponseEntity.ok(animalService.removerFoto(id));
    }

    // UPDATE
    // PUT /api/animais/{id}
    @Override
    @PutMapping("/{id}")
    public ResponseEntity<AnimalResponseDTO> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody AnimalRequestDTO dto) {

        AnimalResponseDTO animal =
                animalService.atualizar(id, dto);

        return ResponseEntity.ok(animal);
    }

    // DELETE
    // DELETE /api/animais/{id}
    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletar(
            @PathVariable Long id) {

        animalService.deletar(id);

        return ResponseEntity.noContent().build();
    }
}
