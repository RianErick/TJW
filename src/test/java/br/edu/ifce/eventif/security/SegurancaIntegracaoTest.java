package br.edu.ifce.eventif.security;

import br.edu.ifce.eventif.domain.Evento;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Testes de integração (H2 + dados de exemplo do DataLoader) para RS01–RS06.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SegurancaIntegracaoTest {

    @Autowired MockMvc mvc;
    @Autowired EventoRepository eventoRepository;
    @Autowired UsuarioRepository usuarioRepository;

    private Long eventoDaMaria() {
        return eventoRepository.findAll().stream()
                .filter(e -> e.getTitulo().equals("Semana de Computação do IFCE"))
                .map(Evento::getId).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("RS04: página inicial e detalhes do evento são públicos")
    void rotasPublicas() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Semana de Computação do IFCE")));
        mvc.perform(get("/eventos/" + eventoDaMaria())).andExpect(status().isOk());
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/cadastro")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("RS04: rota protegida redireciona visitante para o login")
    void visitanteVaiParaLogin() throws Exception {
        mvc.perform(get("/minhas-inscricoes"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @DisplayName("RS02/RS03: login com senha BCrypt do banco")
    void loginPorFormulario() throws Exception {
        mvc.perform(formLogin("/login").userParameter("email").passwordParam("senha")
                        .user("participante@eventif.com").password("part123"))
                .andExpect(authenticated().withRoles("PARTICIPANTE"));
        mvc.perform(formLogin("/login").userParameter("email").passwordParam("senha")
                        .user("participante@eventif.com").password("errada"))
                .andExpect(redirectedUrl("/login?erro"))
                .andExpect(unauthenticated());
    }

    @Test
    @Transactional
    @DisplayName("Conta desativada não entra mesmo com a senha correta")
    void loginComContaInativa() throws Exception {
        var usuario = usuarioRepository.findByEmailIgnoreCase("participante2@eventif.com").orElseThrow();
        usuario.setAtivo(false);
        usuarioRepository.saveAndFlush(usuario);

        mvc.perform(formLogin("/login").userParameter("email").passwordParam("senha")
                        .user(usuario.getEmail()).password("part123"))
                .andExpect(redirectedUrl("/login?erro"))
                .andExpect(unauthenticated());
    }

    @Test
    @DisplayName("Logout via POST exige CSRF e encerra a sessão local")
    void logoutPorFormulario() throws Exception {
        var login = mvc.perform(formLogin("/login").userParameter("email").passwordParam("senha")
                        .user("participante@eventif.com").password("part123"))
                .andExpect(authenticated())
                .andReturn();
        var sessao = (MockHttpSession) login.getRequest().getSession(false);

        mvc.perform(post("/logout").session(sessao)).andExpect(status().isForbidden());
        mvc.perform(post("/logout").session(sessao).with(csrf()))
                .andExpect(redirectedUrl("/login?logout"))
                .andExpect(unauthenticated());
    }

    @Test
    @DisplayName("RS04: participante não acessa /admin nem /organizador")
    void participanteSemAcessoAdmin() throws Exception {
        var participante = user("participante@eventif.com").roles("PARTICIPANTE");
        mvc.perform(get("/admin/categorias").with(participante)).andExpect(status().isForbidden());
        mvc.perform(get("/organizador/eventos").with(participante)).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("RS04: organizador não acessa /admin")
    void organizadorSemAcessoAdmin() throws Exception {
        mvc.perform(get("/admin/usuarios").with(user("organizador@eventif.com").roles("ORGANIZADOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("RS05: organizador que troca o id na URL recebe 403")
    void organizadorNaoAlteraEventoDeOutro() throws Exception {
        var carlos = user("organizador2@eventif.com").roles("ORGANIZADOR");
        Long id = eventoDaMaria();
        mvc.perform(get("/organizador/eventos/" + id + "/editar").with(carlos))
                .andExpect(status().isForbidden());
        mvc.perform(post("/organizador/eventos/" + id + "/encerrar").with(carlos).with(csrf()))
                .andExpect(status().isForbidden());
        // o dono acessa normalmente
        mvc.perform(get("/organizador/eventos/" + id + "/editar")
                        .with(user("organizador@eventif.com").roles("ORGANIZADOR")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Formulários sem token CSRF são recusados")
    void exigeCsrf() throws Exception {
        mvc.perform(post("/organizador/eventos/" + eventoDaMaria() + "/encerrar")
                        .with(user("organizador@eventif.com").roles("ORGANIZADOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("RF14/RN07: participante com presença em evento encerrado vê o certificado e o PDF")
    void certificado() throws Exception {
        Long jornada = eventoRepository.findAll().stream()
                .filter(e -> e.getTitulo().equals("Jornada de Engenharia de Software"))
                .map(Evento::getId).findFirst().orElseThrow();
        var joao = user("participante@eventif.com").roles("PARTICIPANTE");
        mvc.perform(get("/certificados/evento/" + jornada).with(joao))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("João Participante")));
        mvc.perform(get("/certificados/evento/" + jornada + "/pdf").with(joao))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"));
        // Ana se inscreveu mas não teve presença → volta com mensagem de erro
        mvc.perform(get("/certificados/evento/" + jornada)
                        .with(user("participante2@eventif.com").roles("PARTICIPANTE")))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("erro"));
    }
}
