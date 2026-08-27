Boa! Parabéns por ter finalizado a gravação.

Aqui está a estrutura completa para o seu **`README.md`**. Ela cobre todos os pontos exigidos pelo edital, documenta suas decisões técnicas, inclui o comando exato do Docker e deixa o espaço pronto para o link do vídeo.

---

# International Order Service

Solution developed for the technical assessment, expanding the Order Service to handle resilient pricing integrations according to `CHANGE_REQUEST.md`.

## 📹 Video Presentation

* **Video Link:** `[COLE_SEU_LINK_AQUI]`

---

## 🛠️ Architecture & State Lifecycle

To handle temporary and permanent outages from the Pricing API without blocking store submissions, the order entity implements a state-driven lifecycle:

* **`PENDING_PRICING`**: Assigned when a temporary infrastructure issue occurs (HTTP 5xx, timeout, or connection failure).
* **`PRICING_FAILED`**: Assigned when a client/data error occurs (HTTP 4xx, e.g., product not found in the catalog).
* **`CONFIRMED`**: Assigned once a valid price is successfully fetched from the external provider.

---

## 📋 Architectural Decisions & Assumptions

* **Pure HTML / No JavaScript Policy:** Adhering strictly to the `CHANGE_REQUEST.md` acceptance notes, no frontend frameworks or JavaScript scripts were added. State recovery actions (Retry) use standard HTML forms following the Spring MVC **Post-Redirect-Get (PRG)** pattern.
* **Retry Business Logic:** Orders in both `PENDING_PRICING` and `PRICING_FAILED` states allow manual retry actions, assuming unpriced or invalid products may be registered in the pricing catalog later by business operations.
* **Error Abstraction:** Raw stack traces and internal exceptions are abstracted from the UI, exposing clean operational feedback and status indicators to support users.

---

## ⚖️ Trade-offs & Production Considerations

* **In-Memory Persistence:** The application currently relies on `InMemoryOrderRepository`. While suitable for lightweight testing, state is lost upon application restart and lacks database transactional locks. In production, this would be replaced with a relational database (e.g., PostgreSQL).
* **100x Traffic Scalability:** Under high throughput, synchronous REST calls would exhaust thread pools during pricing outages. A production-grade design would transition to an event-driven architecture using message brokers (e.g., Apache Kafka or RabbitMQ) and asynchronous background workers.

---

## 🚀 How to Run the Application

### 1. Start the Pricing API (External Dependency)

Run the Docker container for the mock Pricing API on port `8090`:

```bash
docker run --rm --name pricing-api -p 8090:8080 eduardosassegdcbrazil/tsystems-pricing-api:1.0

```

### 2. Run the Spring Boot Application

Execute the application using the Maven Wrapper pointing to the Pricing API port:

```powershell
.\mvnw spring-boot:run -Dspring-boot.run.arguments="--pricing.api.url=http://localhost:8090"

```

Access the dashboard in your browser at: `http://localhost:8080`

---

## 🧪 Running Tests

To execute all unit and integration tests (7/7 passing):

```powershell
.\mvnw test

```
