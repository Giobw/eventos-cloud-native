package cl.duoc.eventos.bff.controller;

import cl.duoc.eventos.bff.client.DownstreamClient;
import cl.duoc.eventos.bff.dto.QueueDtos.QueueStatus;
import cl.duoc.eventos.bff.messaging.MensajeConsumerService;
import cl.duoc.eventos.bff.service.CompraOrchestrator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Autorización por rol del BFF (contexto completo con H2, sin RabbitMQ ni microservicios reales). */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:bffsec",
        "app.security.audience=api-client-id", "app.frontend.tenant-id=tenant-1", "app.frontend.client-id=spa-1"})
@AutoConfigureMockMvc
class EndpointSecurityTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    MensajeConsumerService consumer;

    @MockBean
    CompraOrchestrator orchestrator;

    @MockBean(name = "ticketsClient")
    DownstreamClient ticketsClient;

    @MockBean(name = "eventosClient")
    DownstreamClient eventosClient;

    private static RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void sinTokenLosEndpointsDelBffDevuelven401() throws Exception {
        mvc.perform(get("/bff/eventos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/bff/tickets/1/download")).andExpect(status().isUnauthorized());
        mvc.perform(get("/bff/queue/status")).andExpect(status().isUnauthorized());
    }

    @Test
    void elFrontendYSuConfiguracionSonPublicos() throws Exception {
        mvc.perform(get("/app/index.html")).andExpect(status().isOk());
        mvc.perform(get("/app/config")).andExpect(status().isOk())
                .andExpect(jsonPath("$.tenantId").value("tenant-1"))
                .andExpect(jsonPath("$.clientId").value("spa-1"))
                .andExpect(jsonPath("$.apiScope").value("api://api-client-id/access_as_user"));
    }

    @Test
    void rolDescargaSoloPuedeDescargarTickets() throws Exception {
        when(ticketsClient.forward(eq(HttpMethod.GET), any(), any(), any(), any(), any()))
                .thenReturn(ResponseEntity.ok(new byte[]{1}));
        mvc.perform(get("/bff/tickets/1/download").with(role("DESCARGA"))).andExpect(status().isOk());
        mvc.perform(get("/bff/tickets/user/U1/download").with(role("DESCARGA"))).andExpect(status().isOk());
        mvc.perform(get("/bff/tickets").with(role("DESCARGA"))).andExpect(status().isForbidden());
        mvc.perform(get("/bff/eventos").with(role("DESCARGA"))).andExpect(status().isForbidden());
        mvc.perform(get("/bff/queue/status").with(role("DESCARGA"))).andExpect(status().isForbidden());
    }

    @Test
    void rolGestorUsaTodoMenosLaDescarga() throws Exception {
        when(consumer.status()).thenReturn(new QueueStatus("q1", 0, "q2", 0));
        when(eventosClient.forward(eq(HttpMethod.GET), any(), any(), any(), any(), any()))
                .thenReturn(ResponseEntity.ok(new byte[]{'[', ']'}));
        mvc.perform(get("/bff/queue/status").with(role("GESTOR"))).andExpect(status().isOk());
        mvc.perform(get("/bff/eventos").with(role("GESTOR"))).andExpect(status().isOk());
        mvc.perform(get("/bff/tickets/1/download").with(role("GESTOR"))).andExpect(status().isForbidden());
        mvc.perform(get("/bff/tickets/event/E1/download").with(role("GESTOR"))).andExpect(status().isForbidden());
    }

    @Test
    void tokenSinRolEsRechazado() throws Exception {
        mvc.perform(get("/bff/eventos").with(jwt())).andExpect(status().isForbidden());
    }

    @Test
    void healthEsPublico() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
}
