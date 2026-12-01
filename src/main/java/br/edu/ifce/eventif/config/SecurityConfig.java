package br.edu.ifce.eventif.config;

import br.edu.ifce.eventif.security.EventifLogoutSuccessHandler;
import br.edu.ifce.eventif.security.KeycloakOidcUserService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /** RS03 */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** RS01 + RS04 */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   EventifLogoutSuccessHandler logoutSuccessHandler,
                                                   KeycloakOidcUserService keycloakOidcUserService,
                                                   ObjectProvider<ClientRegistrationRepository> keycloak)
            throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // rotas públicas
                        .requestMatchers("/", "/eventos/**", "/cadastro", "/login",
                                "/css/**", "/js/**", "/img/**", "/favicon.ico", "/error").permitAll()
                        // rotas por perfil (a ordem importa: a primeira regra que casar vale)
                        .requestMatchers("/organizador/**").hasRole("ORGANIZADOR")
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/inscricoes/**", "/minhas-inscricoes", "/certificados/**")
                        .hasRole("PARTICIPANTE")
                        // o restante exige login
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")              // página de login própria
                        .usernameParameter("email")
                        .passwordParameter("senha")
                        .defaultSuccessUrl("/", false)
                        .failureUrl("/login?erro")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")             // POST com token CSRF
                        .logoutSuccessHandler(logoutSuccessHandler)
                        .permitAll());

        // Login com Keycloak só é ligado quando o cliente OIDC está configurado (perfil "keycloak").
        if (keycloak.getIfAvailable() != null) {
            http.oauth2Login(oauth -> oauth
                    .loginPage("/login")
                    .defaultSuccessUrl("/", false)
                    .failureUrl("/login?erroKeycloak")
                    .userInfoEndpoint(userInfo -> userInfo.oidcUserService(keycloakOidcUserService)));
        }
        return http.build();
    }
}
