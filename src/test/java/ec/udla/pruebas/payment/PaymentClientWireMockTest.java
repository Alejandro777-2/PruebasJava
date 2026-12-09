package ec.udla.pruebas.payment;

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@WireMockTest
class PaymentClientWireMockTest {

    private PaymentClient client;

    @BeforeEach
    void setUp(WireMockRuntimeInfo wireMock) {
        client = new PaymentClient(wireMock.getHttpBaseUrl());
    }

    @Test
    void deberiaDevolverLaAutorizacionCuandoElProveedorRespondeOk() {
        stubFor(post(urlEqualTo("/payments/authorize"))
                .withHeader("Content-Type", containing("application/json"))
                .withRequestBody(matchingJsonPath("$.orderId", equalTo("ORD-2001")))
                .willReturn(okJson("{\"authorizationId\":\"AUTH-777\",\"status\":\"AUTHORIZED\"}")));

        AuthorizationResponse respuesta = client.authorize(
                new AuthorizationRequest("ORD-2001", new BigDecimal("99.95"), "USD"));

        assertThat(respuesta).isEqualTo(new AuthorizationResponse("AUTH-777", "AUTHORIZED"));
        verify(postRequestedFor(urlEqualTo("/payments/authorize"))
                .withRequestBody(equalToJson("{\"orderId\":\"ORD-2001\",\"amount\":99.95,\"currency\":\"USD\"}")));
    }

    @Test
    void deberiaLanzarPagoRechazadoCuandoElProveedorResponde402() {
        stubFor(post(urlEqualTo("/payments/authorize"))
                .withRequestBody(matchingJsonPath("$.orderId", equalTo("ORD-2002")))
                .willReturn(aResponse()
                        .withStatus(402)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"code\":\"INSUFFICIENT_FUNDS\",\"message\":\"Fondos insuficientes\"}")));

        assertThatThrownBy(() -> client.authorize(
                new AuthorizationRequest("ORD-2002", new BigDecimal("5000.00"), "USD")))
                .isInstanceOf(PaymentDeclinedException.class)
                .hasMessage("Fondos insuficientes")
                .extracting("code")
                .isEqualTo("INSUFFICIENT_FUNDS");
    }
}
