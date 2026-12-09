# Capturas a tomar

1. `01-pruebas-verde.png`: terminal al final de `mvn clean verify` con `Tests run: ..., Failures: 0, Errors: 0` y `BUILD SUCCESS`.
2. `02-testcontainers.png`: parte del log donde Testcontainers levanta `postgres:16-alpine` y pasa `TransactionRepositoryPostgresTest`.
3. `03-pit-antes.png`: `target/pit-reports-antes/index.html` con los mutantes vivos.
4. `04-pit-antes-detalle.png`: vista de `CommissionService.java` en ese reporte, con las líneas en rojo.
5. `05-pit-despues.png`: `target/pit-reports/index.html` con 100 % de mutación.
6. `06-pact-json.png`: archivo `target/pacts/checkout-service-payments-provider.json`.
