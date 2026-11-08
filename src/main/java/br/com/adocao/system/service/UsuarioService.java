package br.com.adocao.system.service;

import br.com.adocao.system.dto.TrocaSenhaRequestDTO;
import br.com.adocao.system.dto.UsuarioAdminRequestDTO;
import br.com.adocao.system.dto.UsuarioPerfilRequestDTO;
import br.com.adocao.system.dto.UsuarioRequestDTO;
import br.com.adocao.system.dto.UsuarioResponseDTO;
import br.com.adocao.system.enums.Perfil;
import br.com.adocao.system.enums.StatusAdocao;
import br.com.adocao.system.mapper.UsuarioMapper;
import br.com.adocao.system.model.Usuario;
import br.com.adocao.system.repository.AdocaoRepository;
import br.com.adocao.system.repository.UsuarioRepository;
import br.com.adocao.system.security.UsuarioAutenticado;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@AllArgsConstructor
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final AdocaoRepository adocaoRepository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioAutenticado usuarioAutenticado;

    // BUSCAR POR ID
    public UsuarioResponseDTO buscar(Long id) {

        usuarioAutenticado.exigirProprioOuAdmin(id);

        return UsuarioMapper.toResponseDTO(buscarUsuario(id));
    }

    // CRIAR
    public UsuarioResponseDTO criar(UsuarioRequestDTO dto) {

        validarCpfEmailIdade(dto);
        Usuario usuario = UsuarioMapper.toEntity(dto);
        usuario.setSenha(passwordEncoder.encode(dto.senha()));
        Usuario salvo = usuarioRepository.save(usuario);
        return UsuarioMapper.toResponseDTO(salvo);
    }

    // ATUALIZAR OS PRÓPRIOS DADOS (OU DE TERCEIROS, SE ADMIN), SEM SENHA E SEM PERMISSÕES
    public UsuarioResponseDTO atualizar(Long id, UsuarioPerfilRequestDTO dto) {

        usuarioAutenticado.exigirProprioOuAdmin(id);

        Usuario usuario = buscarUsuario(id);

        validarEmailDisponivel(usuario, dto.email());

        usuario.setNome(dto.nome());
        usuario.setEmail(dto.email());
        usuario.setIdade(dto.idade());
        usuario.setTelefone(dto.telefone());
        usuario.setEndereco(dto.endereco());

        return UsuarioMapper.toResponseDTO(usuarioRepository.save(usuario));
    }

    // EDIÇÃO ADMINISTRATIVA: NÃO ALTERA CPF NEM SENHA
    @Transactional
    public UsuarioResponseDTO atualizarComoAdmin(Long id, UsuarioAdminRequestDTO dto) {

        Usuario usuario = buscarUsuario(id);

        validarEmailDisponivel(usuario, dto.email());

        boolean perdeAdmin = usuario.getPerfil() == Perfil.ADMIN
                && (dto.perfil() != Perfil.ADMIN || !dto.ativo());

        if (perdeAdmin) {
            if (usuarioAutenticado.id().equals(id)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Você não pode remover seu próprio acesso de administrador"
                );
            }
            validarNaoEhUltimoAdmin(usuario);
        }

        usuario.setNome(dto.nome());
        usuario.setEmail(dto.email());
        usuario.setIdade(dto.idade());
        usuario.setTelefone(dto.telefone());
        usuario.setEndereco(dto.endereco());
        usuario.setAtivo(dto.ativo());
        usuario.setPerfil(dto.perfil());

        return UsuarioMapper.toResponseDTO(usuarioRepository.save(usuario));
    }

    // TROCAR A PRÓPRIA SENHA: NEM O ADMINISTRADOR ALTERA SENHAS DE TERCEIROS
    @Transactional
    public Usuario trocarSenha(Long id, TrocaSenhaRequestDTO dto) {

        if (!usuarioAutenticado.id().equals(id)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Somente o próprio usuário pode trocar a senha"
            );
        }

        Usuario usuario = buscarUsuario(id);

        // 400, e não 401: a sessão continua válida, só a confirmação da senha falhou.
        if (!passwordEncoder.matches(dto.senhaAtual(), usuario.getSenha())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A senha atual está incorreta");
        }

        if (passwordEncoder.matches(dto.novaSenha(), usuario.getSenha())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A nova senha deve ser diferente da atual");
        }

        usuario.setSenha(passwordEncoder.encode(dto.novaSenha()));
        usuario.setSessaoVersao(usuario.getSessaoVersao() + 1);

        return usuarioRepository.save(usuario);
    }

    // LISTAR COM PAGINAÇÃO, BUSCA E FILTRO POR STATUS
    public Page<UsuarioResponseDTO> listar(
            String status,
            String nome,
            int page,
            int size
    ) {

        Pageable pageable = Paginacao.criar(page, size, Sort.by("nome").and(Sort.by("id")));
        Boolean ativo = converterStatus(status);
        boolean comNome = nome != null && !nome.isBlank();

        Page<Usuario> pagina;

        if (comNome && ativo != null) {
            pagina = usuarioRepository.findByNomeContainingIgnoreCaseAndAtivo(nome.trim(), ativo, pageable);
        } else if (comNome) {
            pagina = usuarioRepository.findByNomeContainingIgnoreCase(nome.trim(), pageable);
        } else if (ativo != null) {
            pagina = usuarioRepository.findByAtivo(ativo, pageable);
        } else {
            pagina = usuarioRepository.findAll(pageable);
        }

        return pagina.map(UsuarioMapper::toResponseDTO);
    }

    // EXCLUIR
    @Transactional
    public void deletar(Long id) {

        usuarioAutenticado.exigirProprioOuAdmin(id);

        Usuario usuario = buscarUsuario(id);

        if (usuario.getPerfil() == Perfil.ADMIN) {
            validarNaoEhUltimoAdmin(usuario);
        }

        if (adocaoRepository.existsByUsuarioIdAndStatusIn(id, List.of(StatusAdocao.PENDENTE, StatusAdocao.APROVADA))) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O usuário possui adoções pendentes ou aprovadas"
            );
        }

        // Registros encerrados são dados pessoais sem efeito sobre os animais e saem junto com a conta.
        adocaoRepository.excluirHistoricoDoUsuario(id);
        usuarioRepository.delete(usuario);
    }

    private Usuario buscarUsuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuário não encontrado"
                ));
    }

    private void validarEmailDisponivel(Usuario usuario, String email) {
        if (!usuario.getEmail().equals(email) && usuarioRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "E-mail já em uso");
        }
    }

    private void validarNaoEhUltimoAdmin(Usuario usuario) {
        if (usuario.getAtivo() && usuarioRepository.countByPerfilAndAtivoTrue(Perfil.ADMIN) <= 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O sistema precisa de pelo menos um administrador ativo"
            );
        }
    }

    private Boolean converterStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }

        return switch (status.trim().toLowerCase()) {
            case "ativo", "true" -> true;
            case "inativo", "false" -> false;
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Status inválido. Use ativo ou inativo"
            );
        };
    }

    // VALIDAÇÕES
    private void validarCpfEmailIdade(UsuarioRequestDTO dto) {

        if (usuarioRepository.existsByCpf(dto.cpf())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "CPF já cadastrado"
            );
        }

        if (usuarioRepository.existsByEmail(dto.email())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "E-mail já cadastrado"
            );
        }

        if (dto.idade() < 18) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Idade mínima para cadastro é 18 anos"
            );
        }
    }

    // BUSCAR POR NOME
    public List<UsuarioResponseDTO> buscarPorNome(String nome) {

        Pageable pageable = Paginacao.criar(0, 100, Sort.by("nome"));

        return usuarioRepository.findByNomeContainingIgnoreCase(nome, pageable)
                .map(UsuarioMapper::toResponseDTO)
                .getContent();
    }
}
