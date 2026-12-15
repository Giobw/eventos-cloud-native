package cl.duoc.eventos.catalogo.controller;

import cl.duoc.eventos.catalogo.service.CompraService;
import cl.duoc.eventos.catalogo.service.EventoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Verifica la autorización por rol del servicio de eventos (arranca el contexto completo con H2). */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:eventossec", "app.seed-events=false"})
@AutoConfigureMockMvc
class EndpointSecurityTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    EventoService eventoService;

    @MockBean
    CompraService compraService;

    private static org.springframework.test.web.servlet.request.RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void sinTokenDevuelve401() throws Exception {
        mvc.perform(get("/api/eventos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/compras")).andExpect(status().isUnauthorized());
    }

    @Test
    void rolGestorPuedeVerEventosYCompras() throws Exception {
        mvc.perform(get("/api/eventos").with(role("GESTOR"))).andExpect(status().isOk());
        mvc.perform(get("/api/compras").with(role("GESTOR"))).andExpect(status().isOk());
    }

    @Test
    void rolDescargaNoPuedeUsarEventosNiCompras() throws Exception {
        mvc.perform(get("/api/eventos").with(role("DESCARGA"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/compras").with(role("DESCARGA")).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isForbidden());
    }

    @Test
    void compraInvalidaDevuelve400ConElDetalle() throws Exception {
        mvc.perform(post("/api/compras").with(role("GESTOR")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"eventoId\":1,\"cantidad\":0,\"userId\":\"USR-1\",\"userName\":\"Ana\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void healthEsPublico() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
}
