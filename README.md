# MarketNode

Two systems over one product catalog and one database:

- **IMS** (Inventory Management System) — internal back-office for the product catalog, pricing and stock. System of record.
- **OMS** (Order Management System) — customer-facing storefront for browsing products and placing orders against the same inventory.

`PRODUCT.md` is the source of truth for behaviour; `TASKS.md` describes the exercise.

---

## Running it

**1. Database and API**

```bash
docker-compose up
```

That starts Postgres and the Spring Boot API on `http://localhost:8080`.

**2. Web app**

```bash
cd frontend && pnpm install && pnpm dev
```

The UI is served at `http://localhost:5173` and proxies `/api` to `localhost:8080`, so no CORS configuration is needed.

> The frontend is deliberately **not** a `docker-compose` service — the compose file is left exactly as it was provided. Both commands above are needed to see the full system.

If you have an older `takehome` database volume around, recreate the Postgres container first: the `category` column changed from free text to an enum-backed string.

Verified against a real stack, not just assumed: `docker-compose up --build` from a clean checkout, and again with `down` then `up` on cached images and an empty database, both start cleanly (backend up in 20-30s) and pass the full API check below. `depends_on: postgres` in the compose file has no healthcheck, so the backend can in principle start before Postgres is accepting connections — in practice Postgres is ready in ~2s against a ~20s Spring Boot startup, so the race has margin, but it is not a guarantee.

---

## Screens

| System | Screen | What it does |
| --- | --- | --- |
| IMS | Products | List the catalog with exact stock levels; add a product |
| IMS | Product Detail | View, edit, adjust stock, delete |
| OMS | Catalog | Browse products with an availability indicator |
| OMS | Product Detail | Full details, pick a quantity, place an order |
| OMS | My Orders | The current user's order history |
| OMS | Order Detail | Full order record; cancel while it is `CREATED` |

The sidebar switches between the two systems. The avatar menu in the top bar switches the current user — authentication is out of scope, so this stands in for a signed-in customer.

---

## API

**IMS** — `/api/products`

| Method | Endpoint | Notes |
| --- | --- | --- |
| `GET` | `/api/products` | Excludes deleted products |
| `GET` | `/api/products/{id}` | `404` if missing or deleted |
| `POST` | `/api/products` | `201`. Stock is forced to `0` |
| `PUT` | `/api/products/{id}` | Name, description, category, price only |
| `DELETE` | `/api/products/{id}` | `204`. Soft delete |
| `PATCH` | `/api/products/{id}/stock?amount=` | Positive or negative; `409` if it would go below zero |

**OMS** — `/api/store/products` and `/api/orders`

| Method | Endpoint | Notes |
| --- | --- | --- |
| `GET` | `/api/store/products` | No stock counts — `inStock` boolean only |
| `GET` | `/api/store/products/{id}` | `404` if missing or deleted |
| `POST` | `/api/orders` | `201`. `409` when stock is insufficient |
| `GET` | `/api/orders?userId=` | `userId` is an optional filter |
| `GET` | `/api/orders/{id}` | |
| `POST` | `/api/orders/{id}/cancel` | Restores stock; `409` unless status is `CREATED` |

Failures share one shape, so the UI can always show a real reason:

```json
{
  "timestamp": "2026-08-20T12:10:22",
  "status": 409,
  "error": "Conflict",
  "message": "Insufficient stock for Running Shoes: 3 available, 10 requested",
  "fieldErrors": { "quantity": "quantity must be at least 1" }
}
```

---

## Design decisions

**Products are soft deleted.** A `deleted_at` timestamp hides a product from both listings while leaving the row in place. Orders keep a valid foreign key, nothing is orphaned, and cancelling an order for a deleted product can still return its stock. The flag is `@JsonIgnore`, so it never reaches the API.

**Orders snapshot the product.** `product_name` and `unit_price` are written when the order is placed and marked `updatable = false`. Later edits to a product cannot rewrite history, which is what makes order records survive edits and deletion.

**Stock moves under a row lock.** Placing an order, cancelling one, and adjusting stock all read the product with `PESSIMISTIC_WRITE`. Without it, two customers ordering the last unit at the same time would both succeed.

**The storefront never sees stock counts.** `/api/store/products` maps to a response carrying only `inStock`. This is the one place a DTO was mandatory rather than stylistic — exposing the entity would leak inventory levels.

**User identity comes from the top-bar switcher.** Authentication is out of scope, so `userId` is sent in the order payload and used to filter order history.

**Money.** Order `unit_price` and `total_amount` are `BigDecimal(scale = 2)`. See the limitation below.

**Bean Validation does not shape the schema.** `spring.jpa.properties.hibernate.validator.apply_to_ddl=false`. Hibernate otherwise turns `@Digits` on the `Double` price into column precision/scale, which is illegal for a floating point column and stops the application from starting. Every column that must be `NOT NULL` says so explicitly on `@Column`, so nothing is lost.

---

## Tests

```bash
cd backend && mvn test
```

65 tests, no database required — the service tests mock the repositories and the controller
tests are `@WebMvcTest` slices.

| Suite | Covers |
| --- | --- |
| `ProductServiceTest` | Zero-stock-on-create, soft delete, the negative stock guard, the null-stock case, stock ceiling, and that editing never moves stock |
| `OrderServiceTest` | Stock deduction, the price/name snapshot, total arithmetic, insufficient stock leaving nothing written, cancel restoring stock, double cancel, and cancelling an order whose product was deleted |
| `ProductControllerTest` | Validation field errors, unknown category, and the 201/204/404/409 status codes |
| `OrderControllerTest` | Order placement, quantity bounds, the `userId` filter, and the 409 paths |
| `StoreControllerTest` | That the storefront response carries `inStock` and **never** a stock count |
| `CategoryTest` | Label/constant translation in both directions, including `Home & Garden` |

The suite was checked against deliberate regressions: removing the negative-stock guard fails
`ProductServiceTest.rejectsNegativeResult`, and leaking stock into the store response fails
`StoreControllerTest.hidesStockCounts`.

---

## Layout

```
backend/src/main/java/com/example/inventorymngt/
  Controllers/   ProductController (IMS), StoreController + OrderController (OMS)
  service/       ProductService, OrderService
  entity/        ProductEntitiy, OrderEntity, Category, OrderStatus, repositories
  dto/           PlaceOrderRequest, OrderResponse, StoreProductResponse
  exception/     NotFoundException, BusinessRuleException, GlobalExceptionHandler
backend/src/test/java/com/example/inventorymngt/
  service/       ProductServiceTest, OrderServiceTest
  Controllers/   ProductControllerTest, OrderControllerTest, StoreControllerTest
  entity/        CategoryTest
frontend/src/
  lib/           api.ts (typed fetch + error surfacing), types.ts
  components/    layout/, StatusMessage, CategorySelect
  features/
    products/    ProductListPage, ProductDetailPage, AddProductModal (IMS - pages)
    store/       CatalogPage (page), StoreProductModal (dialog)
    orders/      OrderHistoryPage (page), OrderModal (dialog)
  index.css      Tailwind + HeroUI, plus the --field-border override above
```

---

## Known limitations

- **`ProductEntitiy.price` is still a `Double`,** and the entity is still used directly as the IMS request/response body. Changing either is a structural change that was kept out of scope; new money fields on the order use `BigDecimal`. This is also what forces the `apply_to_ddl` setting above — moving price to `BigDecimal` would remove both the workaround and the float rounding. Worth revisiting.
- **The class name `ProductEntitiy` keeps its original typo** so the diff stays reviewable.
- **No integration or repository tests.** The suite mocks the persistence layer, so the derived queries (`findByDeletedAtIsNull`) and the pessimistic locking are exercised only by running the app, not by tests. A context-loading test would have caught the `@Digits` startup failure noted above.
- **No frontend tests.** The React app has no test runner configured; its behaviour was verified by running it against the real Docker stack rather than by an automated suite.
- **Schema comes from `ddl-auto=update`,** not versioned migrations.
- **The frontend is not in `docker-compose`,** so `docker-compose up` alone does not serve the browser app — `pnpm dev` is still a separate step.
- **`depends_on` on the `postgres` service has no healthcheck.** It has not lost the startup race in testing, but a `condition: service_healthy` would make that a guarantee instead of a margin. Left as-is since the compose file was kept unmodified from the original by choice.
