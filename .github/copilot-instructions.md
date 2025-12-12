# AI Agent Instructions for Intelligent Pharmacy ERP System

## Project Overview
A graduation project building a **modular pharmacy ERP system** with two core modules:
- **Inventory Management**: Product, batch, ingredient, location tracking
- **Supply Chain**: Procurement workflow (RFQ → PO → Goods Receipt → Returns management)

Target: Integration with **Odoo 19** via REST/JSON-RPC APIs. **Arabic-language UI** (RTL layout essential).

---

## Architecture & Key Components

### Backend Architecture (Spring Boot 3.2, Java 17)
**Structure**: `modules/backend/erp-backend/src/main/java/com/erp/`

**Monolithic with modular packages** (not microservices—yet):
- `auth/` — Authentication & JWT security (enabled via Spring Security)
- `inventory/` — Product, batch, ingredient, measurement units, locations, stock levels
- `purchases/` — Complete procurement workflow: RFQ, PO, supplier management
- `shared/` — Common entities, DTOs, utilities (in separate Maven module)

**Data Flow**:
1. Warehouse requests (demand signal) → RFQ creation
2. RFQ → Supplier evaluation → Purchase Order (PO)
3. PO → Goods Receipt (GR) → Stock addition
4. Returns/Rejects → Reverse logistics

**Key Technical Stack**:
- Spring Boot Data JPA + Hibernate (PostgreSQL dialect)
- JWT authentication via JJWT (0.12.3)
- PostgreSQL for persistence
- Entity composition over inheritance (avoid bloat)

**Critical Files**:
- `ErpApplication.java` — Single entry point, activates all modules
- `application.yml` — DB: `jdbc:postgresql://localhost:5432/pharmacy`, user: `postgres`
- `pom.xml` — Manages shared module + all Spring dependencies

### Frontend Architecture (Vite + React + TypeScript)
**Structure**: `modules/frontend/erp-web/src/`

**Two main dashboards**:
- `modules/inventory/` — Product/batch catalog, categories, stock levels, ingredients
- `modules/purchases/` — Warehouse requests, RFQ, PO, goods receipt, returns, supplier analysis

**Key Patterns**:
- Module-based organization matching backend structure
- **React Query** for server state management (see `lib/query/config.ts`)
- **Shadcn/Radix UI** components (pre-built in `components/ui/`)
- **Tailwind CSS** for styling; **RTL support** via `dir="rtl"` on root divs
- API client at `modules/*/lib/api/` with typed DTOs

**Critical Integration Points**:
- `App.tsx` — Routes landing page + inventory/purchases dashboards
- Landing page redirects to role-based modules (see `utils/roleRedirect.js`)
- Toast notifications via `sonner` library

**Build & Dev Server**:
```bash
npm install
npm run dev  # Vite dev server on :5173
npm run build  # Output to ./build
```

---

## Data Model & Database

**PostgreSQL with custom ENUMs** (see `database.sql`):
- `generic_status_t`: DRAFT, OPEN, APPROVED, REJECTED, CLOSED, CANCELLED
- `supplier_active_status_t`: ACTIVE, INACTIVE
- `supplierstatus`: ACTIVE, INACTIVE (casting conflict—clean up during refactoring)

**Key Entities** (via JPA/Hibernate):
- `Product`, `Batch`, `Ingredient`, `MeasurementUnit`, `Location`, `Shelf`
- `RFQ`, `RFQItem`, `PurchaseOrder`, `GoodsReceipt`, `WarehouseRequest`
- `Supplier` (status mapping challenge—see DataInitializer notes)

**Schema Management**: `spring.jpa.hibernate.ddl-auto: update` (auto-creates tables; use scripts for initial load in `modules/backend/erp-backend/` SQL files).

---

## Development Workflows

### Building the Backend
```bash
cd modules/backend/erp-backend
mvn clean package  # Full build (runs tests)
mvn spring-boot:run  # Direct run (bypasses JAR creation)
```
Output: `target/erp-backend-1.0.0.jar` (plain JAR, not executable by default).

**Note**: `DataInitializer.java` is **disabled** (`// @Component`) due to ENUM casting issues in custom types. Enable cautiously when DB schema stabilizes.

### Building the Frontend
```bash
cd modules/frontend/erp-web
npm install  # Lock in dependencies
npm run dev  # Watch mode + HMR on :5173
npm run build  # Optimize bundle to ./build
```

### Database Setup
1. Ensure PostgreSQL running on localhost:5432
2. Create DB: `CREATE DATABASE pharmacy;`
3. Load schema: `psql -U postgres pharmacy < modules/database.sql`
4. (Optional) Seed data: `psql -U postgres pharmacy < modules/backend/erp-backend/sample-data.sql`

### Local Testing Flow
1. Start PostgreSQL
2. `cd modules/backend && mvn spring-boot:run` (API on :8080)
3. In new terminal: `cd modules/frontend/erp-web && npm run dev` (UI on :5173)
4. Navigate to http://localhost:5173

---

## Project-Specific Patterns & Conventions

### Enum Status Management
**Problem**: Multiple ENUM definitions in schema + type casting ambiguity.
**Solution Pattern**:
- Use `generic_status_t` for cross-module statuses (RFQ, PO, GR)
- Supplier-specific statuses in `SupplierStatus` Java enum
- Always verify Hibernate dialect supports target ENUM during migration

### API Response Wrapping
**Frontend expectation** (from `modules/inventory/lib/api/types.ts`):
```typescript
interface PaginatedResponse<T> {
  content: T[];
  number: number;
  size: number;
  totalElements: number;
  totalPages: number;
  // Backward compat aliases:
  data?: T[];
  page?: number;
  pageSize?: number;
  total?: number;
}
```
**Backend**: Ensure all paginated endpoints return Spring Data's `Page<T>` (auto-serialized to above schema).

### RTL Layout Conventions
- Always apply `dir="rtl"` to root dashboard containers (see `PurchasesDashboard.tsx`, `InventoryDashboard`)
- Use `mr-*` for right margins in RTL (equivalent to `ml-*` in LTR)
- Test text directionality (numbers, dates, Arabic text alignment)

### Specification-Based Filtering
**Inventory module uses Spring Data Specifications** (see `BatchSpecifications.java`, `ProductSpecifications.java`):
- Create static factory methods (`byBatchNumber()`, `byExpiryBefore()`, etc.)
- Combine with `Specification.where()` for complex queries
- Apply in `*Service` layer, expose via controller

### DTO vs. Entity Boundaries
- **DTOs**: Request/response objects (`*CreateRequest`, `*DTO`) in `com.erp.*.dto.*`
- **Entities**: Database-mapped classes in `com.erp.*.entity.*`
- **Mapping**: Manual in service layer (no MapStruct/ModelMapper yet—keep lightweight)

### Purchase Workflow Lifecycle
**RFQ → PO → GR → Returns** (see `PurchaseOrderStatus` enum, frontend `components/PurchaseOrders.tsx` for flow visual):
1. **RFQ Creation**: Triggered by warehouse request shortfall
2. **RFQ Evaluation**: Compare supplier quotes, select winner
3. **PO Conversion**: Auto-create from approved RFQ
4. **Goods Receipt**: Verify goods match PO, add to batch
5. **Returns**: If quality/quantity mismatch, initiate return to supplier

---

## Integration Points & Dependencies

### Odoo Integration (Future)
- **Target**: Odoo 19 (JSON-RPC/REST API)
- **Data Flow**: Inventory ↔ POS module, Supply Chain ↔ Accounting
- **Current Status**: Not yet implemented; architecture prepared via modular design

### External Dependencies
- **PostgreSQL**: Latest compatible version (check `application.yml` dialect)
- **Maven Central**: All deps already declared in `pom.xml` (Java 17 compatible)
- **npm Packages**: Check `package.json`; uses TailwindCSS, Radix UI, React Query

### CORS & API Security
- **Spring Security** enabled; JWT required for non-public endpoints
- **CORS**: Configure in `@Configuration` class if frontend domain differs from backend
- **Current**: Dev assumes same origin (frontend :5173, backend :8080 on localhost)

---

## Common Tasks & Code Locations

| Task | Location(s) | Notes |
|------|------------|-------|
| Add new product field | `inventory/entity/Product.java` + `inventory/dto/ProductDTO.java` + migrate DB schema | Update controller + frontend types |
| Create supplier endpoint | `purchases/controller/SupplierController.java` + `purchases/service/SupplierService.java` + repository | Follow RFQ/PO pattern |
| Add purchase report | `purchases/service/ReportService.java` + `purchases/controller/ReportsController.java` | Frontend: `modules/purchases/components/SupplyChainReports.tsx` |
| Localize UI text | Search `modules/frontend/erp-web/src/` for hardcoded strings; externalize to JSON/i18n file | Currently all Arabic inline |
| Fix ENUM schema issue | Align `supplierstatus` + `supplier_active_status_t` in `database.sql` + Java `enum SupplierStatus` | Test with DataInitializer enabled |
| Debug API mismatch | Check controller response against `modules/inventory/lib/api/types.ts` and `modules/purchases/services/api.ts` | Use network tab + Redux DevTools |

---

## Testing & Validation

**Current State**: Unit tests in `pom.xml` (not yet extensive); integration tests not visible in structure.

**When Adding Features**:
1. Backend: Write `@SpringBootTest` for services (test DB interactions)
2. Frontend: Use `vitest` or `jest` (check package.json) for component testing
3. Manual: Always verify RFQ→PO→GR flow end-to-end after changes

**Known Issues**:
- `DataInitializer` disabled (ENUM schema conflicts)
- Backward-compat aliases in `PaginatedResponse` (cleanup candidate)

---

## AI Agent Guidelines

1. **Preserve Architecture**: Don't flatten module boundaries or merge `auth/inventory/purchases` without discussion
2. **Test Build**: Always validate `mvn clean package` on backend and `npm run build` on frontend
3. **RTL-First**: When touching UI, verify RTL layout and Arabic text rendering
4. **Database-Driven**: Schema-first approach; use Hibernate migrations or raw SQL scripts in `modules/` for non-trivial changes
5. **Consistent Naming**: Controllers use `@RequestMapping("/api/v1/...")`, services named `*Service`, repositories extend `JpaRepository`
6. **Async Requests**: Frontend uses React Query; don't bypass for direct fetch calls
7. **Arabic Content**: Assume all user-facing text is Arabic; comments/code can be English

---

## Quick Reference

- **Default DB**: `jdbc:postgresql://localhost:5432/pharmacy` (user: `postgres`, pwd: `Mo17112003`)
- **Backend URL**: `http://localhost:8080/api/v1/...`
- **Frontend URL**: `http://localhost:5173`
- **Java Version**: 17 (Spring Boot 3.2 compat)
- **Node Version**: Check `.nvmrc` or assume 18+ (Vite requirement)
- **Team Branch**: `yassin` (active development)
- **Main Branch**: Default; stable baseline

---

**Last Updated**: December 11, 2025 (Sprint 3 — Implementation Phase)
