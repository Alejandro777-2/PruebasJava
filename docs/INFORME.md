# Informe — Estrategia de Pruebas

**Curso:** ISWZ2202 Diseño y Arquitectura de Software — UDLA
**Estudiante:** Flavio Alejandro Ibujes Calle

> Los números marcados con ⚠️ son los esperados según el análisis del código. Reemplázalos con los de tu reporte real de PIT antes de entregar.

---

## Ejercicio A · Pruebas unitarias y mutation testing

### Reglas de `CommissionService`

| Tramo | Rango del monto | Tasa |
|---|---|---|
| 1 | 0.00 a 1000.00 | 1 % |
| 2 | 1000.01 a 5000.00 | 2 % |
| 3 | más de 5000.00 | 3 % |

- La tasa se aplica sobre el monto completo.
- El resultado se redondea a 2 decimales con `RoundingMode.HALF_UP`.
- Monto negativo o nulo: `IllegalArgumentException`, sin registrar auditoría.
- Cada cálculo válido se registra en `CommissionAuditLog`. Esta dependencia se reemplaza con un mock de Mockito.

### Diseño de las pruebas

Todas siguen la estructura preparar / ejecutar / verificar y el nombre describe el comportamiento esperado.

| Caso | Valores | Qué protege |
|---|---|---|
| Borde tramo 1 → 2 | 999.99 / 1000.00 / 1000.01 | Que 1000.00 siga en 1 % |
| Borde tramo 2 → 3 | 4999.99 / 5000.00 / 5000.01 | Que 5000.00 siga en 2 % |
| Cero | 0.00 | Que cero sea válido, no negativo |
| Redondeo HALF_UP | 1000.25 → 20.01 (20.005), 0.50 → 0.01 (0.005) | Que la mitad redondee hacia arriba |
| Redondeo hacia abajo | 1000.24 → 20.00, 0.49 → 0.00 | Que no se redondee siempre hacia arriba |
| Escala | `scale() == 2` | Que el resultado tenga 2 decimales |
| Negativo | -0.01 | Excepción y `verifyNoInteractions(auditLog)` |
| Nulo | `null` | Excepción con mensaje claro |
| Auditoría | 1000.25 | `verify(auditLog).record(...)` con monto, tasa y comisión |

### PIT: antes

Primera versión (`CommissionServiceInicialTest`): un valor por tramo (500, 3000, 10000) y un negativo.

Resultado ⚠️: **X mutantes generados, Y muertos, 5 vivos.**

| # | Línea | Mutante (PIT) | Por qué sobrevivió |
|---|---|---|---|
| 1 | `amount == null` | Condicional eliminado | No había prueba con `null`; el código fallaba igual, pero con `NullPointerException` |
| 2 | `amount.signum() < 0` | Límite cambiado a `<= 0` | Nadie probaba el monto cero |
| 3 | `compareTo(LIMITE_TRAMO_1) <= 0` | Límite cambiado a `< 0` | Nadie probaba exactamente 1000.00 |
| 4 | `compareTo(LIMITE_TRAMO_2) <= 0` | Límite cambiado a `< 0` | Nadie probaba exactamente 5000.00 |
| 5 | `auditLog.record(...)` | Llamada void eliminada | El mock no se verificaba |

### Pruebas que matan cada mutante

| Mutante | Prueba que lo mata |
|---|---|
| 1 | `deberiaRechazarMontoNuloConIllegalArgumentException` |
| 2 | `deberiaDevolverComisionCeroCuandoElMontoEsCero` y fila `0.00` de los bordes |
| 3 | Filas `1000.00` de `deberiaElegirLaTasaDelTramoCorrectoEnCadaBorde` y `deberiaCalcularLaComisionEnLosBordesDeCadaTramo` |
| 4 | Filas `5000.00` de las mismas pruebas parametrizadas |
| 5 | `deberiaRegistrarEnAuditoriaElMontoLaTasaYLaComision` |

### PIT: después

Resultado ⚠️: **100 % de mutantes muertos.** El build usa `mutationThreshold = 100`, así que si alguno sobrevive `mvn clean verify` falla.

### Limitación observada

PIT no muta el modo de redondeo (`HALF_UP` a `HALF_EVEN`, por ejemplo). Un 100 % de mutación no garantiza que el redondeo esté probado. Por eso hay casos explícitos de redondeo: con `HALF_EVEN`, 20.005 daría 20.00 y la prueba fallaría.

---

## Ejercicio B · Integración con base de datos

### Rango probado

Consulta: `findByCreatedAtBetweenOrderByCreatedAtAsc(desde, hasta)` con desde = 2026-12-01 00:00:00 y hasta = 2026-12-31 23:59:59.

| Registro | Fecha | ¿Entra? |
|---|---|---|
| un-segundo-antes | 2026-11-30 23:59:59 | No |
| borde-inicio | 2026-12-01 00:00:00 | Sí |
| dentro | 2026-12-15 12:00:00 | Sí |
| borde-fin | 2026-12-31 23:59:59 | Sí |
| un-segundo-despues | 2027-01-01 00:00:00 | No |

`Between` genera `BETWEEN ? AND ?` en SQL, que incluye ambos bordes. También hay una consulta semiabierta (`>= desde AND < hasta`), que es la forma recomendada para rangos de tiempo porque no depende de la precisión del último instante del día.

### Misma prueba en H2 y Postgres

Las pruebas viven en `AbstractTransactionRepositoryTest`. Dos subclases las ejecutan sin cambios:

- `TransactionRepositoryH2Test`: `@DataJpaTest` con H2 en memoria.
- `TransactionRepositoryPostgresTest`: `@DataJpaTest` + `@Testcontainers` + `@AutoConfigureTestDatabase(replace = NONE)` + `@ServiceConnection` sobre `postgres:16-alpine`.

### Diferencias H2 vs Postgres

| Aspecto | H2 | Postgres | Riesgo |
|---|---|---|---|
| Motor | Emulación en memoria; el "modo PostgreSQL" es parcial | Motor real de producción | Una consulta puede pasar en H2 y fallar en producción |
| Precisión de `timestamp` | Configurable; Hibernate la mapea según el dialecto | Microsegundos (6 dígitos) | `LocalDateTime` tiene nanosegundos; un borde con nanos puede quedar fuera del rango tras guardar |
| Zonas horarias | `timestamp` sin zona por defecto | `timestamp` vs `timestamptz` con conversión a la zona de la sesión | Los bordes pueden correrse horas si se mezclan tipos |
| Funciones SQL | Subconjunto propio (`DATEADD`, etc.) | `date_trunc`, `interval`, `jsonb`, ventanas | Las consultas nativas no son portables |
| Mayúsculas | Identificadores sin comillas en MAYÚSCULAS | En minúsculas | Falla con `@Query(nativeQuery = true)` mal escrita |
| Esquema | `ddl-auto` crea las tablas en cada prueba | Igual en la prueba, pero en producción se usaría Flyway/Liquibase | Restricciones o índices pueden diferir |
| Velocidad | Milisegundos | Segundos (levantar contenedor) | Por eso H2 queda para feedback rápido y Postgres para confianza |

**Conclusión:** H2 sirve para feedback rápido; la prueba con Testcontainers es la que da confianza de que la consulta funciona contra la misma base que usa producción.

---

## Ejercicio C · Contratos con Pact y WireMock

### Contrato del consumidor (`checkout-service` → `payments-provider`)

Endpoint: `POST /payments/authorize`

| Interacción | Estado del proveedor | Request | Response |
|---|---|---|---|
| Éxito | `el cliente tiene fondos suficientes` | `{orderId, amount, currency: "USD"}` | `200 {authorizationId: "AUTH-[0-9]+", status: "AUTHORIZED"}` |
| Error | `el cliente no tiene fondos suficientes` | `{orderId, amount, currency: "USD"}` | `402 {code: "INSUFFICIENT_FUNDS", message: <texto>}` |

Se usan matchers (`stringType`, `decimalType`, `stringMatcher`) para que el contrato fije la forma y los tipos, no valores exactos. La prueba genera `target/pacts/checkout-service-payments-provider.json`.

### Cómo lo verificaría el proveedor

1. El consumidor publica el contrato en un Pact Broker (o se comparte el JSON por carpeta).
2. El proveedor agrega `au.com.dius.pact.provider:junit5spring` y una prueba como esta:

```java
@Provider("payments-provider")
@PactBroker
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PaymentsProviderPactTest {

    @LocalServerPort
    int port;

    @MockBean
    AccountRepository accounts;

    @BeforeEach
    void setUp(PactVerificationContext context) {
        context.setTarget(new HttpTestTarget("localhost", port));
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verificarContrato(PactVerificationContext context) {
        context.verifyInteraction();
    }

    @State("el cliente tiene fondos suficientes")
    void conFondos() {
        when(accounts.availableBalance(any())).thenReturn(new BigDecimal("100000"));
    }

    @State("el cliente no tiene fondos suficientes")
    void sinFondos() {
        when(accounts.availableBalance(any())).thenReturn(BigDecimal.ZERO);
    }
}
```

3. Pact reproduce cada interacción contra la API real del proveedor, después de preparar el estado con el método `@State` correspondiente, y compara la respuesta con el contrato.
4. El resultado se publica en el Broker; con `can-i-deploy` se bloquea el despliegue si el proveedor rompe el contrato.

### WireMock

`PaymentClientWireMockTest` simula dos respuestas del mismo endpoint:

| Stub | Respuesta | Comportamiento verificado del cliente |
|---|---|---|
| `orderId = ORD-2001` | `200` con autorización | Devuelve `AuthorizationResponse`; además se verifica el JSON exacto que envió el cliente |
| `orderId = ORD-2002` | `402 INSUFFICIENT_FUNDS` | Lanza `PaymentDeclinedException` con código y mensaje |

**Pact vs WireMock:** WireMock prueba cómo reacciona mi cliente, pero las respuestas las inventa el consumidor y nadie garantiza que el proveedor responda igual. Pact convierte esas expectativas en un contrato que el proveedor verifica contra su código real.

---

## Declaración de uso de IA

- **Herramienta:** Claude (Anthropic).
- **Para qué:** interpretar la rúbrica, generar la estructura del proyecto Maven, un primer borrador del código y de las pruebas, y la base de este informe.
- **Qué cambié por criterio propio:** ⚠️ *completa esta parte con lo que realmente revisaste o modificaste (por ejemplo: valores de los tramos, nombres de pruebas, resultados reales de PIT, corrección de errores al ejecutar).*
