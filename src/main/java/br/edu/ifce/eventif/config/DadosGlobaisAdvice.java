package br.edu.ifce.eventif.config;

import br.edu.ifce.eventif.domain.Usuario;
import br.edu.ifce.eventif.service.UsuarioService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Atributos disponíveis em todas as páginas (cabeçalho do layout). */
@ControllerAdvice
public class DadosGlobaisAdvice {

    private final UsuarioService usuarioService;
    private final boolean keycloakAtivo;

    public DadosGlobaisAdvice(UsuarioService usuarioService,
                              ObjectProvider<ClientRegistrationRepository> keycloak) {
        this.usuarioService = usuarioService;
        this.keycloakAtivo = keycloak.getIfAvailable() != null;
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

    @ModelAttribute("keycloakAtivo")
    public boolean keycloakAtivo() {
        return keycloakAtivo;
    }
}
