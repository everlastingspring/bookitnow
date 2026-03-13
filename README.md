# BookItNow

Microservices-based ticket booking platform built with Spring Boot, Spring Cloud Gateway, Eureka, Kafka, PostgreSQL, Redis, Razorpay, and React.

## Overview

BookItNow is a direct-ticketing platform for a single artist, band, or touring brand. The current product direction is an official direct-to-fan booking experience, not a multi-tenant marketplace.

Core user flow:

- browse tour dates
- view event details
- reserve seats
- complete payment
- receive notifications
- manage bookings in "My Tickets"

## Architecture

### Backend Services

| Service | Port | Responsibility |
| --- | ---: | --- |
| `eureka-server` | `8761` | Service discovery |
| `api-gateway` | `8080` | Edge routing, JWT validation, identity propagation |
| `user-service` | `8081` | Registration, login, profile, current-user APIs |
| `booking-service` | `8082` | Seat reservation, booking lifecycle, expiry, cancellation |
| `payment-service` | `8083` | Razorpay order creation, verification, webhooks, payment events |
| `notification-service` | `8084` | Booking/payment event consumers, email/SMS notification history |
| `frontend` | `5173` | React-based customer web app |

### Supporting Infrastructure

| Component | Port | Usage |
| --- | ---: | --- |
| PostgreSQL | `5432` | Per-service persistence |
| Redis | `6379` | Seat lock coordination |
| Kafka | `9092` | Event-driven communication |
| Zookeeper | `2181` | Kafka dependency for local stack |

## Tech Stack

### Backend

- Java 17
- Spring Boot
- Spring Cloud Gateway
- Netflix Eureka
- Spring Data JPA
- Apache Kafka
- PostgreSQL
- Redis
- Razorpay

### Frontend

- React
- TypeScript
- Vite

### Local Development

- Docker Compose
- Maven
- npm

## Current Capabilities

- JWT-based authentication through the gateway
- user registration, login, and profile APIs
- authenticated booking creation and lookup
- canonical seat reservation persistence with Redis-assisted locking
- booking confirmation through payment success events
- Razorpay-backed order creation and payment verification
- transactional outbox pattern in `payment-service`
- notification persistence with email and SMS delivery support
- React frontend for landing page, event browsing, booking, checkout, and "My Tickets"

## Event Contracts

### `booking-events`

```json
{
  "bookingId": "string",
  "userId": "string",
  "eventId": "string",
  "seatNumber": "string",
  "status": "PENDING|CONFIRMED|CANCELLED|EXPIRED"
}
```

### `payment-events`

```json
{
  "paymentId": "uuid-string",
  "bookingId": "uuid-string",
  "userId": "uuid-string",
  "amount": 1500.00,
  "status": "SUCCESS|FAILED"
}
```

## Quick Start

### Prerequisites

- Java 17
- Maven
- Node.js and npm
- Docker and Docker Compose

### 1. Start local infrastructure

```bash
docker-compose up -d
```

### 2. Configure environment variables

Create a local env file from the example:

```bash
cp .env.example .env
```

Then load it into your shell before starting services:

```bash
set -a
source .env
set +a
```

Replace placeholder values in `.env` for:

- `APP_JWT_SECRET`
- `RAZORPAY_KEY_ID`
- `RAZORPAY_KEY_SECRET`
- `RAZORPAY_WEBHOOK_SECRET`
- `MAIL_PASSWORD`
- `TWILIO_ACCOUNT_SID`
- `TWILIO_AUTH_TOKEN`

`.env` is ignored by Git. Keep real credentials there or in your shell/IDE run configuration.

### 3. Start backend services

Run each service in a separate terminal:

```bash
cd eureka-server && mvn spring-boot:run
cd api-gateway && mvn spring-boot:run
cd user-service && mvn spring-boot:run
cd booking-service && mvn spring-boot:run
cd payment-service && mvn spring-boot:run
cd notification-service && mvn spring-boot:run
```

Recommended startup order:

1. `eureka-server`
2. `api-gateway`
3. `user-service`
4. `booking-service`
5. `payment-service`
6. `notification-service`

### 4. Start the frontend

```bash
cd frontend
npm install
npm run dev
```

### 5. Access local apps

- Frontend: `http://localhost:5173`
- API Gateway: `http://localhost:8080`
- Eureka Dashboard: `http://localhost:8761`

## Repository Structure

```text
bookitnow/
├── api-gateway/
├── booking-service/
├── eureka-server/
├── frontend/
├── init-db/
├── notification-service/
├── payment-service/
└── user-service/
```

## Current Limitations

- frontend event catalog is still seeded locally
- no refresh-token flow yet
- no refund flow yet
- no admin replay tooling for payment outbox operations
- no notification inbox UI yet
- no Flyway migrations yet
- gateway hardening is still incomplete
- observability and production operations documentation are not added yet

## Roadmap Areas

- richer checkout and booking state UX
- refresh-token or token rotation strategy
- Flyway migrations for existing schemas
- refund workflows
- notification inbox and delivery visibility
- gateway hardening
- observability, monitoring, and operational readiness

## Notes

This README reflects the current local development state of the project and will evolve as the platform adds stronger reliability, observability, and production-grade operational controls.
