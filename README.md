# 🎟️ TicketFlow

**A ticket booking platform built with Spring Boot and Spring Cloud microservices.**

TicketFlow addresses problems that call for distributed-systems patterns: limited seat inventory, concurrent bookings, unreliable payment providers and asynchronous notifications.

**Stack:** Java 21 · Spring Boot 4 · Spring Cloud 2025.1 · OpenFeign · Resilience4J · Apache Kafka · PostgreSQL · Keycloak · Docker Compose

## Table of contents

- [Features](#features)
- [Architecture](#architecture)
- [Project structure](#project-structure)
- [Inside each service](#inside-each-service)
- [Key design choices](#key-design-choices)
- [Services](#services)
- [Booking and payment flow](#booking-and-payment-flow)
- [Communication with OpenFeign](#communication-with-openfeign)
- [Resilience with Resilience4J](#resilience-with-resilience4j)
- [Email notifications with Kafka](#email-notifications-with-kafka)
- [Security](#security)
- [Running the project](#running-the-project)
- [Useful commands](#useful-commands)
- [Testing](#testing)
- [Troubleshooting](#troubleshooting)
- [Roadmap](#roadmap)
- [Team](#team)

## Features

- Customer registration and profile management
- Event catalogue and event administration
- Seat booking with a seat inventory
- Simulated payment provider
- Booking confirmation by email, sent asynchronously
- Service discovery, API gateway and centralized configuration
- Authentication and authorization with Keycloak

## Architecture

```mermaid
flowchart LR
    Client --> GW[API Gateway]
    GW --> CS[customer-service]
    GW --> ES[event-service]
    GW --> BS[booking-service]
    GW --> PS[payment-service]
    BS -- OpenFeign + Resilience4J --> ES
    PS -- OpenFeign --> BS
    PS -- booking confirmed --> K[(Kafka)]
    K --> NS[notification-service]
    NS --> Mail([Email])
```

The services register with **Eureka** (`discovery-server`). Centralized configuration is provided by `config-server`.

## Services

| Service | Responsibility |
|---|---|
| `discovery-server` | Eureka service registry |
| `config-server` | Centralized configuration |
| `api-gateway` | Single entry point and routing |
| `customer-service` | Customer registration and profiles |
| `event-service` | Event catalogue and administration |
| `booking-service` | Bookings and seat inventory |
| `payment-service` | Payments through a simulated provider |
| `notification-service` | Consumes Kafka events and sends emails |

## Project structure

```text
ticketflow/
├── .github/workflows/ci.yml   # Continuous integration
├── docker/                    # Compose file, Keycloak realm, PostgreSQL init
├── infra/                     # Additional Compose configuration
├── services/                  # One folder per microservice
├── customer-service.http      # Sample customer requests
├── event-service-catalog.http # Sample catalogue requests
└── pom.xml                    # Root Maven file
```

## Inside each service

The business services follow a layered structure: **controller → service → repository → database**, with DTOs for API data and dedicated exception classes.

| Service | Main classes | Role of these classes |
|---|---|---|
| `customer-service` | `CustomerController`, `CustomerService`, `CustomerRepo` | Registration and profiles; `DuplicateEmailException` covers an email already in use |
| `event-service` | `EventController`, `AdminEventController` | Separate catalogue and administration endpoints |
| `event-service` | `AvailabilityClient`, `SeatCounts` | Seat availability information |
| `booking-service` | `BookingService`, `SeatInventory`, `SeatInventoryInitializer` | Booking rules and seat inventory |
| `payment-service` | `PaymentService`, `PaymentProvider`, `SimulatedPaymentProvider` | Payment processing behind a replaceable provider interface |
| `notification-service` | `BookingConfirmationConsumer`, `EmailService` | Kafka consumption and email sending |

## Key design choices

- **Microservices:** each business area is a separate application that can be started and changed on its own.
- **DTOs:** API contracts are kept separate from database entities.
- **Provider interface:** the simulated provider can be replaced by a real one without rewriting the controller.
- **Centralized error handling:** exception handlers turn errors into consistent API responses.
- **Synchronous or asynchronous:** OpenFeign is used when the caller needs an answer immediately; Kafka is used when the work, such as sending an email, can happen later.

## Booking and payment flow

```mermaid
sequenceDiagram
    actor U as User
    participant B as booking-service
    participant E as event-service
    participant P as payment-service
    participant K as Kafka
    participant N as notification-service

    U->>B: Create booking
    B->>E: Get event (OpenFeign)
    E-->>B: Event details
    B-->>U: Booking created
    U->>P: Pay for booking
    P->>B: Get booking (OpenFeign)
    B-->>P: Booking details
    P->>P: Charge simulated provider
    P-->>U: Payment result
    P->>K: Publish BookingConfirmedEvent
    K->>N: Consume event
    N-->>U: Confirmation email
```

All requests from the user go through the API gateway, omitted here for readability.

## Communication with OpenFeign

OpenFeign lets one service call another through a Java interface, so no HTTP client code has to be written by hand.

| Caller | Client | Target | Purpose |
|---|---|---|---|
| `booking-service` | `EventClient` | `event-service` | Read the event being booked |
| `payment-service` | `BookingClient` | `booking-service` | Read the booking being paid |

`payment-service` configures its client in `BookingFeignConfig`.

## Resilience with Resilience4J

A remote service can be slow or unavailable. Resilience4J stops that failure from spreading to the caller.

| Pattern | What it does |
|---|---|
| Circuit breaker | Stops calling a service that keeps failing, then tests it again later |
| Retry | Repeats a call after a temporary failure |
| Timeout | Stops waiting for a slow response |
| Bulkhead | Limits concurrent calls so one dependency cannot use all resources |
| Fallback | Returns a controlled response when a call fails |

In `booking-service`, the settings for calls to `event-service` are in `ResilienceConfig` and `EventServiceResilienceProperties`. `UpstreamUnavailableException` represents an unavailable dependency.

`payment-service` uses `SimulatedPaymentProvider` to reproduce an external provider, and `ProviderUnavailableException` when it cannot be reached.

## Email notifications with Kafka

Sending an email can be slow, so it is decoupled from the payment request.

1. After a successful payment, `BookingConfirmationProducer` (in `payment-service`) publishes a `BookingConfirmedEvent`.
2. Kafka stores the event.
3. `BookingConfirmationConsumer` (in `notification-service`) receives it.
4. `EmailService` sends the confirmation email.

If `notification-service` is stopped, the event waits in Kafka and can be processed after a restart, within Kafka's retention period and depending on the consumer's offset settings.

## Security

Keycloak is the identity provider. The realm definition is in `docker/keycloak/realm-export.json`. Security rules are defined in each service's `SecurityConfig` (`AdminSecurityConfig` for `event-service`).

## Running the project

### 1. Prerequisites

- JDK 21
- Docker Desktop (running)
- Git
- An SMTP account for sending emails

Maven is not required because the wrapper is included.

### 2. Clone

```bash
git clone https://github.com/kahaidous/ticketflow.git
cd ticketflow
```

### 3. Start the infrastructure

```bash
docker compose -f docker/docker-compose.yml up -d
docker compose -f docker/docker-compose.yml ps
```

Wait until the containers are up. PostgreSQL databases are created by `docker/postgres/init/01-create-databases.sql`.

### 4. Configure email

Set the SMTP settings in the terminal that will run `notification-service`.

Windows PowerShell:

```powershell
$env:SPRING_MAIL_HOST="smtp.example.com"
$env:SPRING_MAIL_PORT="587"
$env:SPRING_MAIL_USERNAME="you@example.com"
$env:SPRING_MAIL_PASSWORD="your-app-password"
```

Linux / macOS:

```bash
export SPRING_MAIL_HOST=smtp.example.com
export SPRING_MAIL_PORT=587
export SPRING_MAIL_USERNAME=you@example.com
export SPRING_MAIL_PASSWORD=your-app-password
```

Never commit real passwords.

### 5. Start the services

Open one terminal per service, from the project root, and start them **in this order**. Wait for each one to finish starting.

```powershell
.\mvnw.cmd -f services/config-server/pom.xml spring-boot:run
.\mvnw.cmd -f services/discovery-server/pom.xml spring-boot:run
.\mvnw.cmd -f services/customer-service/pom.xml spring-boot:run
.\mvnw.cmd -f services/event-service/pom.xml spring-boot:run
.\mvnw.cmd -f services/booking-service/pom.xml spring-boot:run
.\mvnw.cmd -f services/payment-service/pom.xml spring-boot:run
.\mvnw.cmd -f services/notification-service/pom.xml spring-boot:run
.\mvnw.cmd -f services/api-gateway/pom.xml spring-boot:run
```

On Linux or macOS, replace `.\mvnw.cmd` with `./mvnw`.

### 6. Check that everything is running

Open the Eureka dashboard and check that the services are listed as `UP`. Each service's port is set in its `application.yaml` or `application.properties`, or in the configuration served by `config-server`.

### 7. Try the full scenario

1. Register a customer.
2. Obtain an access token from Keycloak.
3. Create and publish an event as an administrator.
4. Book a seat.
5. Pay for the booking.
6. Check the email inbox.

### Stop

Press `Ctrl+C` in each service terminal, then:

```bash
docker compose -f docker/docker-compose.yml down
```

## Useful commands

Build one service:

```powershell
.\mvnw.cmd -f services/booking-service/pom.xml clean package
```

Follow the infrastructure logs:

```bash
docker compose -f docker/docker-compose.yml logs -f
```

Find the configured ports (PowerShell):

```powershell
Get-ChildItem services -Recurse -Include application.yaml,application.properties |
  Where-Object FullName -notmatch 'target' |
  Select-String 'port'
```

## Testing

```powershell
.\mvnw.cmd clean verify
```

Ready-made requests are in `customer-service.http` and `event-service-catalog.http`. The event API is documented in [CATALOGUE_API.md](services/event-service/CATALOGUE_API.md) and [ADMIN_API.md](services/event-service/ADMIN_API.md).

## Troubleshooting

| Problem | What to check |
|---|---|
| A service cannot connect to the database | The PostgreSQL container is running and its port is free |
| A service is missing from Eureka | `discovery-server` is running; wait about 30 seconds |
| `401` or `403` response | The token is valid and the user has the required role |
| `503` response | The target service is running; the circuit breaker may still be open |
| No email received | Kafka is running, SMTP settings are correct, `notification-service` logs |

## Roadmap

- [ ] Saga and Outbox patterns
- [ ] Distributed tracing and metrics
- [ ] Dockerfiles for all services (currently `customer-service`)
- [ ] AI assistant with Spring AI

## Team

**Author:** AHAIDOUS Khadija · [GitHub](https://github.com/kahaidous) · [LinkedIn](https://www.linkedin.com/in/khadijaahaidous)

**Contributors:**

- Mochaffaa Mohssine
- Fatima Benritounia
- Aya Tika
- Mouaddab Mehdi
- Ayoub Daldal

## License

To be defined (MIT is recommended for an educational project).