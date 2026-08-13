# FirstClub Membership Program

Spring Boot backend for FirstClub subscription memberships: configurable plans, tiers, benefits, and an extensible tier-eligibility rule set.

The PDF is the functional source of truth. This README describes the implementation, not extra product behavior.

## Assumptions (not PDF requirements)

1. **One active subscription per user.** Cancelled and expired rows are kept for history. A user may subscribe again after cancel/expiry.
2. **No automatic renewal.** Expiry is `startedAt + plan.durationMonths`. Status becomes `EXPIRED` on the next read/write after `expiresAt`. `GET .../current` returns the latest membership even after cancel or expiry so status and expiry stay visible.
3. **Subscribe does not check eligibility rules.** The PDF lets the user select plan + tier. Rules apply on `evaluate-tier`.
4. **Manual upgrade/downgrade** compare configured tier `rank` only.
5. **If no eligibility rule matches**, evaluate keeps the current tier. If several match, the highest-rank qualifying tier wins (OR within a tier).
6. **Order count / monthly value** are a snapshot (`user_order_metrics`), not an order-management system. `PUT /api/v1/users/{userId}/order-metrics` exists only so those PDF criteria can be exercised.
7. **Users are seeded**, not registered via API.
8. **H2 `local` profile** is for running without PostgreSQL. Default configuration is PostgreSQL + Flyway.
9. **Seed prices/currency** (`INR`, 299 / 799 / 2499) are example catalog values stored in the database so they can be changed without code changes.

## Architecture

```
controller  →  service (transactions)  →  repository / JPA
                      ↓
              TierEvaluationEngine
                      ↓
   OrderCountRuleEvaluator | MonthlyOrderValueRuleEvaluator | CohortRuleEvaluator
```

Adding a rule type: implement `TierEligibilityEvaluator`, persist a `tier_eligibility_rule` row. `MembershipService` does not contain `if (orderCount > …)` trees.

Plan and tier are independent: a subscription points at **one plan** (purchase / duration / price) and **one tier** (benefits / rank).

## Domain

| Entity | Role |
| --- | --- |
| `AppUser` | Identity + optional `cohortCode` |
| `MembershipPlan` | Code, name, duration months, price |
| `MembershipTier` | Code, name, unique `rank` |
| `MembershipBenefit` | Configurable perk |
| `tier_benefit` | Many-to-many tier ↔ benefit |
| `MembershipSubscription` | Plan, tier, status, start, expiry, `@Version` |
| `TierEligibilityRule` | Persisted thresholds targeting a tier |
| `UserOrderMetrics` | Order-count and monthly-value snapshot |

## Database

PostgreSQL schema: `src/main/resources/db/migration/V1__init_schema.sql`.

- Unique plan `code`, unique tier `code` and `rank`
- Partial unique index: one `ACTIVE` subscription per user
- Optimistic lock column `membership_subscription.version`
- Foreign keys for plan, tier, user, benefits, rules, metrics

## API contract

| Method | URL | Purpose | Success |
| --- | --- | --- | --- |
| GET | `/api/v1/catalog` | Plans + tiers + benefits | 200 |
| GET | `/api/v1/catalog/plans` | Plans only | 200 |
| GET | `/api/v1/catalog/tiers` | Tiers + benefits | 200 |
| POST | `/api/v1/users/{userId}/memberships/subscribe` | `{planCode, tierCode}` | 201 |
| POST | `/api/v1/users/{userId}/memberships/upgrade` | `{tierCode}` higher rank | 200 |
| POST | `/api/v1/users/{userId}/memberships/downgrade` | `{tierCode}` lower rank | 200 |
| POST | `/api/v1/users/{userId}/memberships/cancel` | Cancel active membership | 200 |
| GET | `/api/v1/users/{userId}/memberships/current` | Latest membership, including CANCELLED/EXPIRED and `expiresAt` | 200 |
| POST | `/api/v1/users/{userId}/memberships/evaluate-tier` | Apply eligibility rules | 200 |
| PUT | `/api/v1/users/{userId}/order-metrics` | Snapshot for criteria A/B | 200 |

Error body:

```json
{
  "timestamp": "2026-08-13T15:50:00Z",
  "status": 400,
  "error": "Bad Request",
  "code": "INVALID_TIER_TRANSITION",
  "message": "...",
  "path": "/api/v1/users/1/memberships/upgrade"
}
```

| Case | Status | Code |
| --- | --- | --- |
| Unknown user/plan/tier | 404 | `USER_NOT_FOUND` / `PLAN_NOT_FOUND` / `TIER_NOT_FOUND` |
| Duplicate subscribe / inactive membership | 409 | `INVALID_SUBSCRIPTION` |
| Upgrade/downgrade rank invalid | 400 | `INVALID_TIER_TRANSITION` |
| Cancel with no active membership | 409 | `INVALID_CANCELLATION` |
| Concurrent state change | 409 | `CONFLICT` |
| Bean validation | 400 | `VALIDATION_ERROR` |

Seeded users: `1` alice@firstclub.test, `2` bob@firstclub.test (`PREMIUM` cohort), `3` cara@firstclub.test.

## Concurrency

Race: two requests change the same active subscription (upgrade vs downgrade, double subscribe, subscribe vs cancel).

Prevention:

1. Pessimistic lock on the user row for subscribe / upgrade / downgrade / cancel / evaluate so concurrent writes for the same user are serialized.
2. `@Version` on `MembershipSubscription` — overlapping writes still fail with HTTP 409.
3. PostgreSQL partial unique index on active `user_id` — a second ACTIVE row cannot be inserted.
4. Transactions around subscribe / upgrade / downgrade / cancel / evaluate.

Distributed locks are not used.

## Setup

Requires JDK 17+. Maven Wrapper is included (`mvnw` / `mvnw.cmd`).

### Demo without PostgreSQL (H2)

```bash
cd firstclub-membership
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

### PostgreSQL

```sql
CREATE DATABASE firstclub;
```

Default connection: `jdbc:postgresql://localhost:5432/firstclub`, user/password `postgres` / `postgres`. Override with `DB_URL`, `DB_USER`, `DB_PASSWORD`.

```bash
.\mvnw.cmd spring-boot:run
```

Flyway applies `V1__init_schema.sql`. Catalog seed runs when the plan table is empty.

## API demo

```bash
# 1. Plans + tiers
curl -s http://localhost:8080/api/v1/catalog

# 2. Subscribe
curl -s -X POST http://localhost:8080/api/v1/users/1/memberships/subscribe \
  -H "Content-Type: application/json" \
  -d "{\"planCode\":\"MONTHLY\",\"tierCode\":\"SILVER\"}"

# 3. Current membership
curl -s http://localhost:8080/api/v1/users/1/memberships/current

# 4. Order snapshot + evaluate tier (Gold via order count >= 10)
curl -s -X PUT http://localhost:8080/api/v1/users/1/order-metrics \
  -H "Content-Type: application/json" \
  -d "{\"lifetimeOrderCount\":12,\"monthlyOrderValue\":0}"
curl -s -X POST http://localhost:8080/api/v1/users/1/memberships/evaluate-tier

# 5. Upgrade
curl -s -X POST http://localhost:8080/api/v1/users/1/memberships/upgrade \
  -H "Content-Type: application/json" \
  -d "{\"tierCode\":\"PLATINUM\"}"

# 6. Downgrade
curl -s -X POST http://localhost:8080/api/v1/users/1/memberships/downgrade \
  -H "Content-Type: application/json" \
  -d "{\"tierCode\":\"GOLD\"}"

# 7. Cancel
curl -s -X POST http://localhost:8080/api/v1/users/1/memberships/cancel

# 8. Verify
curl -s http://localhost:8080/api/v1/users/1/memberships/current
```

Bob (`userId=2`) is in cohort `PREMIUM`. After subscribe, `evaluate-tier` moves him to Platinum via the cohort rule.

PowerShell:

```powershell
Invoke-RestMethod http://localhost:8080/api/v1/catalog
Invoke-RestMethod -Method Post http://localhost:8080/api/v1/users/1/memberships/subscribe `
  -ContentType application/json -Body '{"planCode":"MONTHLY","tierCode":"SILVER"}'
```

## Tests

```bash
.\mvnw.cmd test
```

Covers catalog/pricing, subscribe (valid/invalid), current membership and expiry, order-count / monthly-value / cohort rules, upgrade/downgrade, cancel, benefits, and concurrent tier changes.

## Project structure

```
controller/   REST endpoints required by the assignment
service/      Membership, catalog, metrics, mapping
repository/   Spring Data JPA
entity/       Persistence model
dto/          Request/response records
rule/         Extensible tier eligibility
exception/    Centralized API errors
config/       Clock + catalog seed
```
