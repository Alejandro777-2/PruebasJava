package ec.udla.pruebas.payment;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "payments-provider")
class PaymentPactConsumerTest {

    private static final Map<String, String> JSON = Map.of("Content-Type", "application/json");

    @Pact(consumer = "checkout-service")
    V4Pact autorizacionExitosa(PactDslWithProvider builder) {
        return builder
                .given("el cliente tiene fondos suficientes")
                .uponReceiving("una solicitud de autorizacion con fondos suficientes")
                .path("/payments/authorize")
                .method("POST")
                .headers(JSON)
                .body(new PactDslJsonBody()
                        .stringType("orderId", "ORD-1001")
                        .decimalType("amount", new BigDecimal("150.75"))
                        .stringValue("currency", "USD"))
                .willRespondWith()
                .status(200)
                .headers(JSON)
                .body(new PactDslJsonBody()
                        .stringMatcher("authorizationId", "AUTH-[0-9]+", "AUTH-123456")
                        .stringValue("status", "AUTHORIZED"))
                .toPact(V4Pact.class);
    }

    @Pact(consumer = "checkout-service")
    V4Pact autorizacionRechazadaPorFondos(PactDslWithProvider builder) {
        return builder
                .given("el cliente no tiene fondos suficientes")
                .uponReceiving("una solicitud de autorizacion sin fondos suficientes")
                .path("/payments/authorize")
                .method("POST")
                .headers(JSON)
                .body(new PactDslJsonBody()
                        .stringType("orderId", "ORD-1002")
                        .decimalType("amount", new BigDecimal("9999.99"))
                        .stringValue("currency", "USD"))
                .willRespondWith()
                .status(402)
                .headers(JSON)
                .body(new PactDslJsonBody()
                        .stringValue("code", "INSUFFICIENT_FUNDS")
                        .stringType("message", "Fondos insuficientes"))
                .toPact(V4Pact.class);
    }

    @Test
    @PactTestFor(pactMethod = "autorizacionExitosa")
    void deberiaObtenerAutorizacionCuandoHayFondosSuficientes(MockServer mockServer) {
        PaymentClient client = new PaymentClient(mockServer.getUrl());

        AuthorizationResponse respuesta = client.authorize(
                new AuthorizationRequest("ORD-1001", new BigDecimal("150.75"), "USD"));

        assertThat(respuesta.status()).isEqualTo("AUTHORIZED");
        assertThat(respuesta.authorizationId()).matches("AUTH-[0-9]+");
    }

    @Test
    @PactTestFor(pactMethod = "autorizacionRechazadaPorFondos")
    void deberiaLanzarPagoRechazadoCuandoNoHayFondos(MockServer mockServer) {
        PaymentClient client = new PaymentClient(mockServer.getUrl());

        assertThatThrownBy(() -> client.authorize(
                new AuthorizationRequest("ORD-1002", new BigDecimal("9999.99"), "USD")))
                .isInstanceOf(PaymentDeclinedException.class)
                .extracting("code")
                .isEqualTo("INSUFFICIENT_FUNDS");
    }
}
