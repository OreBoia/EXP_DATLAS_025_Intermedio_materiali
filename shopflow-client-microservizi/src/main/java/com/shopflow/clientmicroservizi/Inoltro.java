package com.shopflow.clientmicroservizi;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

// Inoltra la chiamata al microservizio e restituisce a chi ha chiamato la stessa risposta:
// stato, tipo e corpo. Così i codici 409, 404, 400 dei servizi arrivano invariati.
final class Inoltro {

    private Inoltro() {}

    static ResponseEntity<?> inoltra(RestClient.RequestHeadersSpec<?> richiesta) {
        try {
            return richiesta.exchange((req, res) -> {          // exchange non lancia su 4xx e 5xx
                var builder = ResponseEntity.status(res.getStatusCode());
                var tipo = res.getHeaders().getContentType();
                if (tipo != null) builder.contentType(tipo);
                return builder.body(res.bodyTo(String.class));
            });
        } catch (ResourceAccessException | IllegalStateException e) {
            // Rete, timeout, oppure nessuna istanza registrata su Eureka: il servizio non risponde
            var p = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                    "servizio non raggiungibile, riprovare più tardi");
            p.setTitle("Servizio non disponibile");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                    .body(p);
        }
    }
}
