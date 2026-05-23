# Bet Settlement Service

Spring Boot service that simulates sports event outcome handling and bet settlement.
The API publishes event outcomes to Kafka topic `event-outcomes`; a Kafka consumer
matches open in-memory bets and sends settlement messages to a mocked RocketMQ
destination named `bet-settlements`.

## Prerequisites

- Java 21
- Maven wrapper from this repository (`./mvnw`)
- Docker and Docker Compose

## Run

Start Kafka:

```bash
docker compose up -d
```

Run the application:

```bash
./mvnw spring-boot:run
```

The app listens on `http://localhost:8080`.

## Use

Inspect the seeded bets:

```bash
curl http://localhost:8080/api/v1/bets
```

Publish an event outcome to Kafka:

```bash
curl -i -X POST http://localhost:8080/api/v1/event-outcomes \
  -H 'Content-Type: application/json' \
  -d '{
    "eventId": "event-1",
    "eventName": "Team A vs Team B",
    "eventWinnerId": "team-a"
  }'
```

If Kafka is unavailable, the endpoint returns `503 Service Unavailable`.

After Kafka delivers the message, the app sends settlement messages to the mocked
RocketMQ queue and the mock consumer settles matching bets. Inspect the result:

```bash
curl http://localhost:8080/api/v1/bets/bet-1001
curl http://localhost:8080/api/v1/bets/bet-1002
```

`bet-1001` is settled as `WON`; `bet-1002` is settled as `LOST`.

Create an additional open bet:

```bash
curl -i -X POST http://localhost:8080/api/v1/bets \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: create-bet-event-3-user-4' \
  -d '{
    "userId": "user-4",
    "eventId": "event-3",
    "eventMarketId": "winner",
    "eventWinnerId": "team-x",
    "betAmountMinorUnits": 1000
  }'
```

`POST /api/v1/bets` is idempotent by `Idempotency-Key`: retrying the same payload
with the same key returns the same server-generated `betId`; reusing the key for a
different payload returns `409 Conflict`.

## Messaging

- Kafka topic: `event-outcomes`
- Mock RocketMQ destination: `bet-settlements`

RocketMQ is intentionally mocked with an in-memory queue and logging, because the
assignment allows using mocks when RocketMQ setup is too complex.

Consumers are implemented with at-least-once delivery in mind:

- duplicate Kafka outcomes for the same `eventId` and winner are ignored;
- conflicting Kafka outcomes for the same `eventId` are rejected;
- duplicate settlement messages for an already settled bet are ignored;
- conflicting settlement messages for an already settled bet are rejected.

## Tests

```bash
./mvnw test
```
