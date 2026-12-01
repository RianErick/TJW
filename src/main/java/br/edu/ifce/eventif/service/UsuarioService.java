package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.domain.Perfil;
import br.edu.ifce.eventif.domain.Usuario;
import br.edu.ifce.eventif.dto.CadastroForm;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          PerfilRepository perfilRepository,
                          PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** RF01: toda conta nova nasce com ROLE_PARTICIPANTE. */
    @Transactional
    public Usuario cadastrar(CadastroForm form) {
        String email = normalizarEmail(form.getEmail());
        if (!form.getSenha().equals(form.getConfirmacaoSenha())) {
            throw new RegraNegocioException("As senhas não conferem.");
        }
        // RN01: email único
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new RegraNegocioException("Já existe uma conta com o email " + email + ".");
        }
        Usuario usuario = new Usuario(form.getNome().trim(), email, passwordEncoder.encode(form.getSenha()));
        usuario.adicionarPerfil(perfil(Perfil.PARTICIPANTE));
        return usuarioRepository.save(usuario);
    }

    /**
     * Login pelo Keycloak: se o email ainda não existe, cria a conta local como participante.
     * A senha local é aleatória (o usuário autentica no Keycloak), e os perfis continuam
     * sendo controlados pelo administrador do EventIF.
     */
    @Transactional
    public Usuario obterOuCriarUsuarioExterno(String email, String nome) {
        String emailNormalizado = normalizarEmail(email);
        return usuarioRepository.findByEmailIgnoreCase(emailNormalizado).orElseGet(() -> {
            String nomeUsuario = (nome == null || nome.isBlank()) ? emailNormalizado : nome.trim();
            Usuario novo = new Usuario(nomeUsuario, emailNormalizado,
                    passwordEncoder.encode(UUID.randomUUID().toString()));
            novo.adicionarPerfil(perfil(Perfil.PARTICIPANTE));
            return usuarioRepository.save(novo);
        });
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorEmail(String email) {
        return usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> procurarPorEmail(String email) {
        return usuarioRepository.findByEmailIgnoreCase(email);
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarTodos() {
        return usuarioRepository.findAllByOrderByNomeAsc();
    }

    /**
     * RF04: concede ou retira o perfil de organizador.
     * Pela matriz de acesso, organizador não se inscreve em atividades, então os
     * perfis de participante e organizador se alternam.
     */
    @Transactional
    public Usuario alternarOrganizador(Long usuarioId) {
        Usuario usuario = buscarPorId(usuarioId);
        if (usuario.temPerfil(Perfil.ADMIN)) {
            throw new RegraNegocioException("O perfil de um administrador não pode ser alterado.");
        }
        Perfil organizador = perfil(Perfil.ORGANIZADOR);
        Perfil participante = perfil(Perfil.PARTICIPANTE);
        if (usuario.temPerfil(Perfil.ORGANIZADOR)) {
            usuario.removerPerfil(organizador);
            usuario.adicionarPerfil(participante);
        } else {
            usuario.removerPerfil(participante);
            usuario.adicionarPerfil(organizador);
        }
        return usuario;
    }

    @Transactional
    public Usuario alternarAtivo(Long usuarioId, String emailAdmin) {
        Usuario usuario = buscarPorId(usuarioId);
        if (usuario.getEmail().equalsIgnoreCase(emailAdmin)) {
            throw new RegraNegocioException("Você não pode desativar a própria conta.");
        }
        usuario.setAtivo(!usuario.isAtivo());
        return usuario;
    }

    private Usuario buscarPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
    }

    private Perfil perfil(String nome) {
        return perfilRepository.findByNome(nome)
                .orElseThrow(() -> new IllegalStateException("Perfil " + nome + " não cadastrado."));
    }

    private static String normalizarEmail(String email) {
        return email.trim().toLowerCase();
    }
}
