package br.edu.ifce.eventif.config;

import br.edu.ifce.eventif.domain.Usuario;
import br.edu.ifce.eventif.service.UsuarioService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Atributos disponíveis em todas as páginas (cabeçalho do layout). */
@ControllerAdvice
public class DadosGlobaisAdvice {

    private final UsuarioService usuarioService;
    public DadosGlobaisAdvice(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @ModelAttribute("nomeUsuario")
    public String nomeUsuario(Authentication authentication) {
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return usuarioService.procurarPorEmail(authentication.getName())
                .map(Usuario::getNome)
                .orElse(authentication.getName());
    }
}
