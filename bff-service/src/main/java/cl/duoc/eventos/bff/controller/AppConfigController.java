package cl.duoc.eventos.bff.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Configuración PÚBLICA que necesita el frontend para iniciar sesión con Microsoft Entra ID (Azure AD).
 * Son identificadores públicos (tenant y client IDs), no secretos. Se leen de variables de entorno.
 */
@RestController
public class AppConfigController {

    public record FrontendConfig(String tenantId, String clientId, String apiClientId, String apiScope) {
    }

    private final String tenantId;
    private final String clientId;
    private final String apiClientId;

    public AppConfigController(@Value("${app.frontend.tenant-id:}") String tenantId,
                               @Value("${app.frontend.client-id:}") String clientId,
                               @Value("${app.security.audience:}") String audience) {
        this.tenantId = tenantId;
        this.clientId = clientId;
        // La audiencia del token es el Client ID de la API (si hubiera varias, se usa la primera)
        this.apiClientId = audience == null ? "" : audience.split(",")[0].trim();
    }

    @GetMapping("/app/config")
    public FrontendConfig config() {
        return new FrontendConfig(tenantId, clientId, apiClientId, "api://" + apiClientId + "/access_as_user");
    }
}
