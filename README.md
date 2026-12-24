
# Intelligent Pharmacy ERP System

A modular, multi-tenant ERP system designed for pharmacy operations, integrating inventory management, procurement, warehouse operations, point of sale, accounting, and intelligent demand forecasting.

**Graduation Project | Benha University | 2025–2026**

## Key Engineering Highlights

- Modular Monolith Architecture
- Multi-Tenancy & Branch-Level Data Isolation
- Transactional Inventory Management
- FEFO-Based Stock Deduction
- Concurrency Control
- Local-First POS Architecture
- UUID-Based Entity Identification
- Odoo ERP Integration
- Asynchronous Business Workflows

## System Architecture

The system follows a modular monolith architecture, with clearly defined business modules within a unified Spring Boot application.

```text
            React / POS Clients
                     |
                 REST API
                     |
         Tenant & Branch Context
                     |
    +----------------+----------------+
    |         Spring Boot             |
    |         Modular Monolith        |
    |                                 |
    |  Inventory     Procurement     |
    |  Warehouse     Point of Sale   |
    |  Finance                       |
    +----------------+----------------+
                     |
                PostgreSQL
```

The modular approach supports maintainability, separation of concerns, and centralized transaction management without introducing unnecessary distributed system complexity.

## Multi-Tenancy & Data Isolation

The system implements branch-level data isolation through:

- JWT location claims.
- ThreadLocal context management.
- Spring AOP.
- Hibernate Filters.

```text
Incoming Request
       |
JWT Location Claim
       |
Branch Context
       |
Spring AOP
       |
Hibernate Filters
       |
Branch-Scoped Data Access
```

This approach centralizes application-level data scoping and reduces repetitive filtering logic across business services.

Entity identifiers and relationships use UUIDs to support globally unique identification across branches.

## Core Business Modules

| Module | Responsibilities |
| --- | --- |
| Inventory | Stock management, batch tracking, expiration-aware deduction |
| Procurement | Purchase orders, suppliers, purchase receipts |
| Warehouse | Warehouse operations and stock transfers |
| Point of Sale | Sales transactions and stock deduction |
| Finance | Accounting integration and vendor bills |
| Demand Forecasting | AI-assisted supply chain forecasting workstream |

## Transactional Inventory Management

### FEFO Stock Deduction

The system implements the First Expired, First Out (FEFO) strategy to prioritize eligible inventory batches according to their expiration dates.

```text
POS Transaction
       |
Available Batches
       |
Sort by Expiration Date
       |
Transactional Stock Deduction
       |
Commit Transaction
```

### Concurrency Control

Transactional operations and concurrency control are used to prevent conflicting stock updates during simultaneous POS transactions.

The design aims to:

- Maintain consistent inventory quantities.
- Prevent conflicting stock updates.
- Support concurrent sales operations.
- Reduce inventory losses caused by expired products.

## Local-First POS Architecture

The POS architecture adopts a local-first approach to support branch operations during network outages and reduce dependence on continuous connectivity.

## Odoo Integration

The system integrates with Odoo POS and accounting through XML-RPC.

Integration workflows include:

- Supplier mapping.
- Purchase order integration.
- Asynchronous vendor-bill creation.
- Coordination between local ERP operations and Odoo accounting.

```text
Local Purchase Order
         |
   Supplier Mapping
         |
 Asynchronous Processing
         |
    Odoo Vendor Bill
```

## Intelligent Demand Forecasting

The project includes an AI demand forecasting workstream supporting data-driven inventory planning, procurement decisions, and supply chain management.

## Technology Stack

| Category | Technologies |
| --- | --- |
| Backend | Java 21, Spring Boot |
| Persistence | Spring Data JPA, Hibernate |
| Database | PostgreSQL |
| Authentication Context | JWT |
| Cross-Cutting Concerns | Spring AOP |
| Frontend | React |
| AI / ML | Python, TensorFlow, scikit-learn, pandas |
| ERP Integration | Odoo, XML-RPC |
| Communication | REST APIs |
| Version Control | Git, GitHub |

## Engineering Concepts

- Modular Monolith Architecture
- Multi-Tenant Systems
- Database Design
- Transaction Management
- Concurrency Control
- Aspect-Oriented Programming
- REST API Development
- Context Propagation
- Asynchronous Processing
- Enterprise System Integration
- Local-First Architecture

## Documentation

Additional technical documentation is available in the [docs](./docs) directory.

## Development Team

- Ali Hossam El-Nagar
- Mahmoud Atef Mahmoud Abd-AlAziz
- Mahmoud Atef Mahmoud Mohammad
- Shams Hesham El-Sayed
- Mohammad Toukhy Mohammad
- Yassin Ahmad Nasr

## Academic Supervision

**Supervisor:** Dr. Manal Mansour

**Faculty of Engineering, Benha University**

**Academic Year:** 2025–2026
