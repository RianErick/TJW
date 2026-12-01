package br.edu.ifce.eventif.security;

import br.edu.ifce.eventif.domain.Perfil;
import br.edu.ifce.eventif.domain.Usuario;
import br.edu.ifce.eventif.service.UsuarioService;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

/**
 * Login pelo Keycloak (OpenID Connect).
 *
 * O Keycloak confirma QUEM é o usuário; O QUE ele pode fazer continua vindo do banco
 * do EventIF. Assim o administrador segue concedendo o perfil de organizador (RF04)
 * e as mesmas regras de URL valem para os dois tipos de login.
 */
@Service
public class KeycloakOidcUserService extends OidcUserService {

    private final UsuarioService usuarioService;

    public KeycloakOidcUserService(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        OidcUser oidcUser = super.loadUser(userRequest);
        String email = oidcUser.getEmail();
        if (email == null || email.isBlank()) {
            throw new OAuth2AuthenticationException(new OAuth2Error("email_ausente",
                    "A conta do Keycloak precisa ter um email.", null));
        }

        Usuario usuario = usuarioService.obterOuCriarUsuarioExterno(email, oidcUser.getFullName());
        if (!usuario.isAtivo()) {
            throw new OAuth2AuthenticationException(new OAuth2Error("conta_inativa",
                    "Sua conta está desativada.", null));
        }

        var authorities = usuario.getPerfis().stream()
                .map(Perfil::getNome)
                .map(SimpleGrantedAuthority::new)
                .toList();
        // "email" como nome do principal: authentication.getName() devolve o email,
        // igual ao login por formulário, e os controllers não precisam distinguir os dois.
        return new DefaultOidcUser(authorities, oidcUser.getIdToken(), oidcUser.getUserInfo(), "email");
    }
}
