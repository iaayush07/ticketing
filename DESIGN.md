# Movie ticket booking: design

## Goals
1. A seat is never sold twice.
2. Every successful payment ends in a confirmed ticket or a refund.

## Decisions

| Topic | Decision | Why |
|---|---|---|
| Architecture | One Spring Boot app, split into modules | Booking and payment share a transaction; no need for distributed ones |
| Seat ownership | PostgreSQL row locks on `show_seats` | One source of truth. If Redis goes down, bookings stay correct |
| Redis | Refresh tokens, caching and rate limits | Bookings and payments never depend on it. If its data is lost, users log in again |
| Money | Paise in `BIGINT` / Java `long` | No rounding errors |
| Time | `TIMESTAMPTZ` / Java `Instant` | UTC everywhere; convert to IST in the UI |
| Events | Outbox table, then Kafka (Phase 5) | An event can't be lost if the app crashes after commit |
| Schema changes | Flyway, with Hibernate set to `ddl-auto=validate` | Hibernate never changes the database |

## Modules
Suggested packages under `com.<you>.ticketing`:

| Package | Owns |
|---|---|
| `auth` | users (refresh tokens are in Redis) |
| `catalog` | cities, movies, theatres, screens, seats, shows |
| `booking` | show_seats, holds, hold_seats, bookings |
| `payment` | payments, refunds, webhook_events |
| `common` | idempotency_keys, outbox_events, processed_events, errors, config |

## Main tables

```mermaid
erDiagram
    THEATRES ||--o{ SCREENS : has
    SCREENS ||--o{ SEATS : has
    SCREENS ||--o{ SHOWS : runs
    MOVIES ||--o{ SHOWS : plays_in
    SHOWS ||--o{ SHOW_SEATS : has
    SEATS ||--o{ SHOW_SEATS : priced_as
    USERS ||--o{ HOLDS : makes
    SHOWS ||--o{ HOLDS : for
    HOLDS ||--|{ HOLD_SEATS : snapshots
    HOLDS ||--o| BOOKINGS : becomes
    BOOKINGS ||--o{ SHOW_SEATS : owns
    BOOKINGS ||--o{ PAYMENTS : paid_by
    PAYMENTS ||--o| REFUNDS : refunded_by
```

## States

| Entity | Transitions |
|---|---|
| Seat | AVAILABLE -> HELD -> BOOKED. HELD or BOOKED -> AVAILABLE on release or cancel |
| Hold | ACTIVE -> CONVERTED, RELEASED or EXPIRED. EXPIRED -> CONVERTED on a successful late payment |
| Booking | PENDING_PAYMENT -> CONFIRMED or EXPIRED. EXPIRED -> CONFIRMED on a successful late payment. CONFIRMED -> CANCELLED |
| Payment | CREATED -> SUCCEEDED or FAILED |
| Refund | PENDING -> SUCCEEDED or FAILED. FAILED is retried |

## Locking rule
Always lock in this order, to avoid deadlocks:

**show (`FOR SHARE`, or `FOR UPDATE` to cancel it) -> booking -> show_seats, sorted by seat_id**

## Login tokens
- **Access token:** a JWT that lasts 15 minutes. It is not stored.
- **Refresh token:** a long random string that lasts 7 days. Redis stores only its hash.

| Action | Redis |
|---|---|
| Login | Save `refresh:<token hash>` = user ID, with a 7-day expiry |
| Refresh | Read and delete the old token in one step (`GETDEL`), then save a new one. If it isn't there, return `401` |
| Logout | Delete the token |

## Flow 1: hold seats
`POST /shows/{showId}/holds`, one transaction:

1. Lock the show `FOR SHARE`. Stop if it is cancelled or has started.
2. Lock the requested seats that are free:

   ```sql
   SELECT seat_id, price_paise FROM show_seats
   WHERE show_id = :showId AND seat_id IN (:seatIds)
     AND (status = 'AVAILABLE' OR (status = 'HELD' AND held_until < now()))
   ORDER BY seat_id
   FOR UPDATE;
   ```
3. Fewer rows than requested seats: roll back and return `409`.
4. Mark this customer's own out-of-date ACTIVE hold for the show as EXPIRED. Without this, the one-active-hold index blocks them.
5. Insert `holds` (expires in 8 minutes) and `hold_seats`, then set the seats to HELD.

An expired hold is free as soon as `held_until` passes. The cleanup job only tidies up, so correctness never depends on it.

## Flow 2: payment succeeds
`POST /payments/webhook`:

1. Check the signature. Insert into `webhook_events`; if the event already exists, return `200` and stop. Do this in the same transaction as the steps below.
2. Set the payment to SUCCEEDED.
3. Lock the show, then the booking, then the seats from `hold_seats`.
4. Choose the result:

| Situation | Result |
|---|---|
| Seats are still held by this hold, are free, or have an expired hold | Seats BOOKED, booking CONFIRMED, hold CONVERTED |
| Someone else has any of the seats | Booking EXPIRED, refund `SEATS_UNAVAILABLE` |
| Booking is already CONFIRMED | Refund this payment as `DUPLICATE_PAYMENT` |
| Show is cancelled | Refund `SHOW_CANCELLED` |
| Show has already started | Refund `SEATS_UNAVAILABLE` |

5. Write the outbox event in the same transaction.

Never call the payment gateway inside a database transaction. Save the refund as PENDING and let a background job call the gateway.

## Flow 3: cancel
- **Customer:** lock show, booking and seats; apply the refund rule; free the seats; insert the refund.
- **Partner cancels a show:** lock the show `FOR UPDATE`, set it to CANCELLED and return `202`. A background job refunds its bookings in batches.

| Time before show | Refund |
|---|---|
| 24 hours or more | 100% |
| 4 to under 24 hours | 50% |
| Under 4 hours | Not allowed |

## Background jobs

| Job | Runs | Phase |
|---|---|---|
| Expire old holds and unpaid bookings | Every 30 seconds | 3 |
| Send pending refunds, retry failed ones | Every minute | 4 |
| Ask the gateway about old CREATED payments (missed webhooks) | Every 5 minutes | 4 |
| Publish outbox events | Every second | 5 |
| Delete idempotency keys older than 24 hours | Daily | 4 |

## Error codes

| Status | When |
|---|---|
| 400 | Invalid input |
| 401 / 403 | Not logged in / wrong role |
| 404 | Not found, or belongs to another customer |
| 409 | Seats taken, active hold exists, or the same request is still running |
| 410 | Hold expired |
| 422 | Rule broken, such as cancelling too late or reusing an idempotency key with a different body |
| 429 | Too many requests |
