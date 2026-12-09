package ec.udla.pruebas.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.io.InputStream;

/**
 * Cliente del servicio de pagos externo. Consume POST /payments/authorize.
 * Un 2xx devuelve la autorizacion; un 4xx con cuerpo {code, message} se traduce a PaymentDeclinedException.
 */
public class PaymentClient {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final RestClient restClient;

    public PaymentClient(String baseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(new SimpleClientHttpRequestFactory())
                .build();
    }

    public AuthorizationResponse authorize(AuthorizationRequest request) {
        return restClient.post()
                .uri("/payments/authorize")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                    throw declined(res.getBody());
                })
                .body(AuthorizationResponse.class);
    }

    private static PaymentDeclinedException declined(InputStream body) throws IOException {
        PaymentError error = MAPPER.readValue(body, PaymentError.class);
        return new PaymentDeclinedException(error.code(), error.message());
    }
}
