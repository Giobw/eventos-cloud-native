package cl.duoc.eventos.bff.client;

import cl.duoc.eventos.bff.exception.DownstreamException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Cliente HTTP hacia un microservicio interno (tickets o eventos). Reenvía el mismo token JWT del usuario, de modo que
 * cada servicio vuelve a validarlo y a aplicar sus roles (defensa en profundidad: nadie confía en el BFF a ciegas).
 */
public class DownstreamClient {

    private final RestClient client;

    public DownstreamClient(RestClient client) {
        this.client = client;
    }

    /** Llamada que espera un JSON y lo convierte al tipo indicado. Si el servicio responde con error, lo propaga. */
    public <T> T call(HttpMethod method, String pathTemplate, Object body, Class<T> type, Object... pathVars) {
        RestClient.RequestBodySpec spec = client.method(method)
                .uri(b -> b.path(pathTemplate).build(pathVars))
                .headers(this::addToken);
        if (body != null) {
            spec = spec.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        return spec.retrieve()
                .onStatus(HttpStatusCode::isError, this::raise)
                .body(type);
    }

    /** Reenvía la solicitud tal cual y devuelve la respuesta (estado, cabeceras de archivo y cuerpo) sin interpretarla. */
    public ResponseEntity<byte[]> forward(HttpMethod method, String pathTemplate, Object[] pathVars,
                                          MultiValueMap<String, String> query, byte[] body,
                                          MediaType contentType) {
        RestClient.RequestBodySpec spec = client.method(method)
                .uri(b -> b.path(pathTemplate).queryParams(query).build(pathVars))
                .headers(this::addToken);
        if (contentType != null) {
            spec = spec.contentType(contentType);
        }
        if (body != null && body.length > 0) {
            spec = spec.body(body);
        }
        return spec.exchange((request, response) -> {
            ResponseEntity.BodyBuilder builder = ResponseEntity.status(response.getStatusCode());
            MediaType type = response.getHeaders().getContentType();
            if (type != null) {
                builder.contentType(type);
            }
            String disposition = response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION);
            if (disposition != null) {
                builder.header(HttpHeaders.CONTENT_DISPOSITION, disposition);
            }
            return builder.body(response.getBody().readAllBytes());
        });
    }

    private void addToken(HttpHeaders headers) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwt) {
            headers.setBearerAuth(jwt.getToken().getTokenValue());
        }
    }

    private void raise(HttpRequest request, ClientHttpResponse response) throws IOException {
        String body = new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8);
        throw new DownstreamException(response.getStatusCode().value(), body);
    }
}
