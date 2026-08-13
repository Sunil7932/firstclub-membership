# Requirement Specification

Extracted from *Membership Program* PDF. The PDF is the only functional contract.

## REQUIRED

- Membership plans: Monthly, Quarterly, Yearly, each with specific (configurable) pricing.
- Additional plans later without rewriting core membership logic (plans are data, not hardcoded branches).
- User actions:
  - Get membership plans and tiers before selecting.
  - Subscribe with plan + tier.
  - Upgrade membership tier.
  - Downgrade membership tier.
  - Cancel subscription.
  - Track current membership and expiry.
- Tiers such as Silver / Gold / Platinum; exact model configurable.
- Tier movement criteria:
  - Number of orders greater than X.
  - Total order value in a month.
  - User belonging to a particular cohort.
- Running, demo-able application with functional APIs.
- Evaluation: abstractions, entity design, extensibility, modularity, Java best practices.
- Bonus: concurrency.

## OPTIONAL (PDF)

- Membership benefits (marked Optional), including:
  - Free delivery on eligible orders.
  - Extra X% discount on selected items/categories.
  - Exclusive deals and early access to sales.
  - Priority support for premium members (optional within optional).
  - Tier-specific perks (higher discounts, faster delivery, exclusive coupons) — configurable.

Implemented as membership-side configuration only (no product, delivery, coupon, sales, support, or checkout systems).

## EVALUATION CRITERIA

- Abstractions (especially tier eligibility).
- Entity design (plan vs tier vs subscription vs benefits).
- Extensibility / modularity.
- Java best practices.
- Concurrency (bonus).

## NOT IN SCOPE

- Product, delivery, coupon, sales, support, or checkout management.
- Payment gateways, external auth, frontend.
- Automatic renewal.
- Microservices, Kafka, Redis, RabbitMQ, Kubernetes, Docker, GraphQL, WebSockets.
- Full user/order e-commerce domain (only a metrics snapshot for criteria A/B).
