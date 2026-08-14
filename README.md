# FirstClub Membership Program

A small Java backend for **FirstClub** memberships.

Think of it like a club card for shopping:

- You pick **how long** you pay for (Monthly, Quarterly, or Yearly).
- You sit on a **tier** (Silver, Gold, or Platinum).
- Each tier unlocks different **benefits**.
- Your tier can move up or down based on orders, spend, or which customer group you belong to.

There is **no website** in this project. It is APIs only. You run the server, then call URLs.

```mermaid
flowchart LR
    A[You / Recruiter] --> B[REST APIs]
    B --> C[Membership Service]
    C --> D[(Database)]
    C --> E[Tier rules]
    E --> F[Order count]
    E --> G[Monthly spend]
    E --> H[Customer cohort]
```

---

## What you can do

| Action | In simple words |
| --- | --- |
| See plans and tiers | Look at prices and benefits before joining |
| Subscribe | Buy a plan and pick a starting tier |
| Upgrade / downgrade | Move to a better or lower tier |
| Cancel | Stop the membership |
| Current membership | See if it is active, when it ends, and which benefits you have |
| Evaluate tier | Recalculate tier from order count, monthly spend, or cohort |

Plans and tiers are **separate on purpose**:

- **Plan** = how long you paid for, and how much it costs.
- **Tier** = your club level and perks.

```mermaid
flowchart TB
    User[User] --> Sub[Membership]
    Sub --> Plan[Plan<br/>Monthly / Quarterly / Yearly]
    Sub --> Tier[Tier<br/>Silver / Gold / Platinum]
    Tier --> Benefits[Benefits<br/>discount, free delivery, early access...]
```

---

## How tiers move

When someone joins, they choose a tier themselves. Later, `evaluate-tier` looks at rules stored in the database (not hardcoded if-else in the main service).

A person qualifies for a tier if **any** rule for that tier matches. If more than one tier matches, they get the **highest** one.

```mermaid
flowchart TD
    Start[Evaluate tier] --> R1{10+ orders?}
    Start --> R2{Monthly spend high enough?}
    Start --> R3{In PREMIUM cohort?}
    R1 -->|yes| Gold[Can be Gold]
    R2 -->|yes| Gold
    R1 -->|25+ orders| Plat[Can be Platinum]
    R2 -->|higher spend| Plat
    R3 -->|yes| Plat
    Gold --> Pick[Pick the highest matching tier]
    Plat --> Pick
    Pick --> Done[Update membership]
```

Sample seed data (you can change this in the database, not in Java):

| Tier | Example way to reach it |
| --- | --- |
| Silver | Starting level |
| Gold | 10 or more orders, **or** ₹5,000 spend this month |
| Platinum | 25 or more orders, **or** ₹15,000 this month, **or** cohort `PREMIUM` |

---

## Run it on your machine

You need **Java 17 or newer**. Maven is already in the repo (`mvnw` / `mvnw.cmd`).

You do **not** need PostgreSQL to try it. It starts with an in-memory database.

### Windows (PowerShell)

```powershell
cd path\to\firstclub-membership
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Wait until you see:

`Started MembershipApplication`  
and `Tomcat started on port 8080`

If Java is not on PATH:

```powershell
$env:JAVA_HOME = "C:\Users\Lenovo\.jdks\openjdk-26.0.2"
.\mvnw.cmd spring-boot:run
```

### IntelliJ

Open the project, run `MembershipApplication`. It should start on port **8080**.

### Optional: real PostgreSQL

```sql
CREATE DATABASE firstclub;
```

Then start with profile `postgres` (default user/password: `postgres` / `postgres`):

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=postgres"
```

---

## Demo users (already in the database)

| ID | Who | Notes |
| --- | --- | --- |
| 1 | Alice | Regular member |
| 2 | Bob | Cohort `PREMIUM` (rules can jump him to Platinum) |
| 3 | Cara | Regular member |

There is no signup API. These three users are created when the app starts.

---

## Try the APIs (PowerShell)

Use **PowerShell**, not Command Prompt. Paste **one full line** at a time. Do not paste the `C:\...>` prompt.

Keep the server running in the other window.

**1. See plans and tiers**

```powershell
Invoke-RestMethod http://localhost:8080/api/v1/catalog
```

**2. Subscribe Cara (user 3) to Monthly Silver**

```powershell
Invoke-RestMethod -Method Post http://localhost:8080/api/v1/users/3/memberships/subscribe -ContentType "application/json" -Body '{"planCode":"MONTHLY","tierCode":"SILVER"}'
```

You should see `status: ACTIVE` and an `expiresAt` about one month later.

**3. Check current membership**

```powershell
Invoke-RestMethod http://localhost:8080/api/v1/users/3/memberships/current
```

**4. Pretend she placed 12 orders, then recalculate tier (should become Gold)**

```powershell
Invoke-RestMethod -Method Put http://localhost:8080/api/v1/users/3/order-metrics -ContentType "application/json" -Body '{"lifetimeOrderCount":12,"monthlyOrderValue":0}'
```

```powershell
Invoke-RestMethod -Method Post http://localhost:8080/api/v1/users/3/memberships/evaluate-tier
```

**5. Upgrade to Platinum, then drop back to Gold**

```powershell
Invoke-RestMethod -Method Post http://localhost:8080/api/v1/users/3/memberships/upgrade -ContentType "application/json" -Body '{"tierCode":"PLATINUM"}'
```

```powershell
Invoke-RestMethod -Method Post http://localhost:8080/api/v1/users/3/memberships/downgrade -ContentType "application/json" -Body '{"tierCode":"GOLD"}'
```

**6. Cancel, then confirm it still shows as cancelled**

```powershell
Invoke-RestMethod -Method Post http://localhost:8080/api/v1/users/3/memberships/cancel
```

```powershell
Invoke-RestMethod http://localhost:8080/api/v1/users/3/memberships/current
```

Bob (user 2) is in the PREMIUM group. Subscribe him, then evaluate — he should land on Platinum without extra orders.

```mermaid
sequenceDiagram
    participant You
    participant API
    participant DB
    You->>API: GET /catalog
    API-->>You: Plans and tiers
    You->>API: POST /subscribe plan + tier
    API->>DB: Save ACTIVE membership
    API-->>You: Membership + expiry
    You->>API: PUT order metrics
    You->>API: POST /evaluate-tier
    API->>API: Run order / spend / cohort rules
    API->>DB: Update tier if needed
    You->>API: POST upgrade or downgrade
    You->>API: POST cancel
    API-->>You: Status CANCELLED
```

---

## API list

Base URL: `http://localhost:8080`

| Method | URL | What it does |
| --- | --- | --- |
| GET | `/api/v1/catalog` | Plans + tiers + benefits |
| GET | `/api/v1/catalog/plans` | Plans only |
| GET | `/api/v1/catalog/tiers` | Tiers + benefits |
| POST | `/api/v1/users/{id}/memberships/subscribe` | Join (`planCode`, `tierCode`) |
| POST | `/api/v1/users/{id}/memberships/upgrade` | Move to a higher tier |
| POST | `/api/v1/users/{id}/memberships/downgrade` | Move to a lower tier |
| POST | `/api/v1/users/{id}/memberships/cancel` | Cancel |
| GET | `/api/v1/users/{id}/memberships/current` | Latest membership and expiry |
| POST | `/api/v1/users/{id}/memberships/evaluate-tier` | Apply tier rules |
| PUT | `/api/v1/users/{id}/order-metrics` | Save order count / monthly spend (not a full order system) |

If something is wrong, the API returns a simple JSON error, for example `PLAN_NOT_FOUND` or `INVALID_TIER_TRANSITION`. It does not dump stack traces.

---

## How the code is split

```mermaid
flowchart TB
    subgraph http [HTTP]
        Ctrl[Controllers]
    end
    subgraph app [Business]
        Svc[MembershipService]
        Eng[TierEvaluationEngine]
        Rules[OrderCount / MonthlySpend / Cohort]
    end
    subgraph data [Data]
        Repo[Repositories]
        DB[(H2 or PostgreSQL)]
    end
    Ctrl --> Svc
    Svc --> Eng
    Eng --> Rules
    Svc --> Repo
    Repo --> DB
```

| Folder | Job |
| --- | --- |
| `controller` | HTTP endpoints |
| `service` | Subscribe, upgrade, cancel, expiry |
| `rule` | Plug-in tier rules (add a new rule without rewriting the core) |
| `entity` | Database tables |
| `repository` | Queries |
| `dto` | Request / response JSON |
| `exception` | One place for error responses |
| `config` | Clock + sample catalog data |

---

## Design notes (for reviewers)

- **One active membership per user.** After cancel or expiry, they can subscribe again. History is kept.
- **No auto-renewal.** End date is start date plus the plan’s months.
- **Subscribe does not run eligibility rules.** The user picks plan + tier. Rules run on evaluate.
- **Manual upgrade/downgrade** only checks tier rank (Gold is above Silver, and so on).
- **Order metrics** are a small snapshot so we can test the PDF rules. This is not an order-management product.
- **Prices and thresholds live in the database**, so you can add a new plan or change Gold’s order count without rewriting membership logic.
- **Concurrency:** we lock the user row during writes, use `@Version` on the subscription, and (on PostgreSQL) a unique index so two ACTIVE memberships cannot be created for the same person.

---

## Tests

```powershell
.\mvnw.cmd test
```

These cover plans and prices, subscribe (good and bad cases), current membership, expiry, all three tier rules, upgrade/downgrade, cancel, benefits, and concurrent updates.

---

## Tech

Java 17, Spring Boot, Spring Web, Spring Data JPA, Hibernate, Maven. PostgreSQL + Flyway for a real database. H2 for local demo and tests.
