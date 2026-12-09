# Estrategia de Pruebas — ISWZ2202

Proyecto Maven (Spring Boot 3.3, Java 17) con los tres ejercicios de la tarea:

| Ejercicio | Código | Pruebas |
|---|---|---|
| A · Unitarias + Mockito + PIT | `commission/CommissionService` | `CommissionServiceTest`, `CommissionServiceInicialTest` |
| B · Integración con BD | `transaction/TransactionRepository` | `TransactionRepositoryH2Test`, `TransactionRepositoryPostgresTest` |
| C · Contratos + WireMock | `payment/PaymentClient` | `PaymentPactConsumerTest`, `PaymentClientWireMockTest` |

## Requisitos

- Java 17 o superior
- Maven 3.9 o superior
- Docker en ejecución (lo usa Testcontainers para levantar Postgres 16)

## Un solo comando

```bash
mvn clean verify
```

Ese comando:

1. Compila y ejecuta todas las pruebas (H2, Postgres con Testcontainers, Pact y WireMock).
2. Genera el contrato Pact en `target/pacts/checkout-service-payments-provider.json`.
3. Ejecuta PIT sobre `CommissionService` y falla si la cobertura de mutación baja de 100 %.

Reportes:

- Pruebas: `target/surefire-reports/`
- PIT (final): `target/pit-reports/index.html`

## Reproducir el "antes" de PIT

`CommissionServiceInicialTest` es la primera versión de las pruebas, sin bordes ni verificación de Mockito. Para ver los mutantes que dejaba vivos:

```bash
mvn -P pit-antes test-compile org.pitest:pitest-maven:mutationCoverage
```

Reporte: `target/pit-reports-antes/index.html`

## Documentación

- `docs/INFORME.md`: análisis de PIT, diferencias H2 vs Postgres, verificación del proveedor y declaración de uso de IA.
- `docs/capturas/`: capturas de pruebas en verde y de los reportes de PIT.
