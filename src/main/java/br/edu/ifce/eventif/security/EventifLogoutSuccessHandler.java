package br.edu.ifce.eventif.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

/**
 * Depois do logout local:
 * - login por formulário → volta para /login?logout;
 * - login pelo Keycloak → encerra também a sessão no Keycloak (RP-Initiated Logout)
 *   e o Keycloak devolve o usuário para /login?logout.
 */
@Component
public class EventifLogoutSuccessHandler implements LogoutSuccessHandler {

    private final String keycloakLogoutUri;

    public EventifLogoutSuccessHandler(@Value("${eventif.keycloak.logout-uri:}") String keycloakLogoutUri) {
        this.keycloakLogoutUri = keycloakLogoutUri;
    }

    @Override
    public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response,
                                Authentication authentication) throws IOException {
        String destino = UriComponentsBuilder.fromUriString(request.getRequestURL().toString())
                .replacePath(request.getContextPath() + "/login")
                .replaceQuery("logout")
                .toUriString();

        if (authentication != null && authentication.getPrincipal() instanceof OidcUser oidcUser
                && !keycloakLogoutUri.isBlank()) {
            String url = UriComponentsBuilder.fromUriString(keycloakLogoutUri)
                    .queryParam("id_token_hint", oidcUser.getIdToken().getTokenValue())
                    .queryParam("post_logout_redirect_uri", destino)
                    .encode()
                    .toUriString();
            response.sendRedirect(url);
            return;
        }
        response.sendRedirect(destino);
    }
}
