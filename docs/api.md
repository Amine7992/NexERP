# API

The live, always-accurate contract is the generated OpenAPI document, served by the running backend:

- Swagger UI: `/docs`
- Raw spec: `/api-docs`

This file documents conventions that apply across all endpoints rather than duplicating an endpoint list that would immediately drift out of date.

## Conventions

- Base path: `/api/v1`.
- Standard verbs: `GET` (read), `POST` (create), `PUT`/`PATCH` (update), `DELETE` (remove/soft-delete).
- List endpoints support pagination (`page`, `size`), sorting (`sort`), and documented filter query params; none return an unbounded result set.
- Every error response uses the same shape:

```json
{
  "timestamp": "2026-01-01T00:00:00Z",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "Invalid request",
  "errors": ["field: reason"]
}
```

- Authenticated endpoints expect `Authorization: Bearer <access-token>`.
- Authorization is enforced server-side per endpoint; a `403` means the caller is authenticated but lacks the required permission, a `401` means the token is missing/invalid/expired.

## Current endpoints

| Endpoint | Purpose | Auth |
|---|---|---|
| `GET /actuator/health` | Liveness/readiness check | public |
| `POST /api/v1/auth/login` | Authenticate, issue access + refresh token | public |
| `POST /api/v1/auth/refresh` | Rotate a refresh token for a new pair | public |
| `POST /api/v1/auth/logout` | Revoke a refresh token | public |
| `GET /api/v1/auth/sessions` | List the caller's own active sessions | authenticated |
| `DELETE /api/v1/auth/sessions/{id}` | Revoke one of the caller's own sessions | authenticated |
| `GET/POST/PATCH /api/v1/users`, `.../{id}` | User management | `users.view/create/update` |
| `PUT /api/v1/users/{id}/roles` | Assign roles to a user | `users.update` |
| `POST /api/v1/users/{id}/deactivate` \| `/reactivate` | Deactivate/reactivate a user | `users.delete` / `users.update` |
| `GET/POST /api/v1/roles`, `.../{id}` | Role management | `roles.view` / `roles.manage` |
| `PUT /api/v1/roles/{id}/permissions` | Replace a role's permission set | `roles.manage` |
| `GET /api/v1/permissions` | List the permission catalog | `permissions.view` |
| `GET /api/v1/audit-logs` | Filterable, paginated audit trail | `audit.view` |
| `GET /api/v1/security-events` | Filterable, paginated security event feed | `security.view` |
| `GET/POST/PUT/DELETE /api/v1/categories`, `.../{id}` | Category management | `inventory.view/create/update/delete` |
| `GET/POST/PUT/DELETE /api/v1/products`, `.../{id}` | Product management (search/category/status filters) | `inventory.view/create/update/delete` |
| `GET/POST/PUT /api/v1/warehouses`, `.../{id}` | Warehouse management | `inventory.view/create/update` |
| `GET /api/v1/inventory` | Paginated stock levels (filter by product/warehouse) | `inventory.view` |
| `GET /api/v1/inventory/low-stock` | Stock at/below each product's reorder point | `inventory.view` |
| `GET /api/v1/inventory/movements` | Paginated stock movement ledger | `inventory.view` |
| `POST /api/v1/inventory/{stock-in,stock-out,transfer,adjust,reserve,release-reservation}` | Stock operations | `inventory.update` |
| `GET/POST/PUT/DELETE /api/v1/customers`, `.../{id}` | Customer management | `sales.view/create/update` |
| `GET/POST/PUT/DELETE /api/v1/suppliers`, `.../{id}` | Supplier management | `purchases.view/create/update` |
| `GET/POST/PUT /api/v1/sales-orders`, `.../{id}` | Sales order management (search/status/customer filters) | `sales.view/create/update` |
| `POST /api/v1/sales-orders/{id}/{confirm,process,ship,deliver,complete}` | Sales order lifecycle transitions | `sales.update` |
| `POST /api/v1/sales-orders/{id}/cancel` | Cancel a sales order (before shipment) | `sales.cancel` |
| `GET/POST/PUT /api/v1/purchase-orders`, `.../{id}` | Purchase order management (search/status/supplier filters) | `purchases.view/create/update` |
| `POST /api/v1/purchase-orders/{id}/{submit,mark-ordered,receive,complete,cancel}` | Purchase order lifecycle transitions | `purchases.update` |
| `POST /api/v1/purchase-orders/{id}/approve` | Approve a submitted purchase order | `purchases.approve` |
| `GET/POST /api/v1/invoices`, `.../{id}` | Invoice management (from scratch or generated from a sales order) | `finance.view/create` |
| `GET /api/v1/invoices/{id}/payments` | List payments recorded against an invoice | `finance.view` |
| `POST /api/v1/invoices/{id}/{issue,cancel,mark-overdue}` | Invoice lifecycle transitions | `finance.create` |
| `POST /api/v1/invoices/{id}/payments` | Record a payment (auto-marks the invoice PAID once fully paid) | `finance.create` |
| `GET/POST/PUT /api/v1/departments`, `.../{id}` | Department management | `hr.view/create/update` |
| `GET/POST/PUT /api/v1/positions`, `.../{id}` | Position management | `hr.view/create/update` |
| `GET/POST/PUT/DELETE /api/v1/employees`, `.../{id}` | Employee management (search/department/position/status filters) | `hr.view/create/update` |
| `POST /api/v1/employees/{id}/assign-user` | Link/unlink an employee to a login account for self-service | `hr.update` |
| `GET /api/v1/employees/me` | The caller's own employee profile | `hr.self.view` |
| `GET/POST /api/v1/hr/attendance` | Paginated attendance ledger / manual entry-correction | `hr.view` / `hr.update` |
| `GET /api/v1/hr/attendance/me` | The caller's own attendance history | `hr.self.view` |
| `POST /api/v1/hr/attendance/me/{check-in,check-out}` | Self-service clock in/out | `hr.self.checkin` |
| `GET/POST/PUT /api/v1/expenses`, `.../{id}` | Expense management (search/category/status filters) | `finance.view` / `finance.create` |
| `POST /api/v1/expenses/{id}/{submit,approve,reject,mark-paid,cancel}` | Expense approval lifecycle | `finance.create` |
| `GET /api/v1/finance/transactions` | Paginated transactions ledger (type/date filters) - system-populated only, no write endpoint | `finance.view` |
| `GET /api/v1/finance/transactions/summary` | Total income/expense/net for a date range | `finance.view` |
| `GET/POST/PUT /api/v1/production-orders`, `.../{id}` | Production order management (search/status/product filters) | `production.view/create/update` |
| `POST /api/v1/production-orders/{id}/{plan,start,complete,cancel}` | Production order lifecycle transitions | `production.update` |
| `GET/POST /api/v1/shipments`, `.../{id}` | Shipment tracking for a sales order (search/status/order filters) | `logistics.view/create` |
| `POST /api/v1/shipments/{id}/{dispatch,deliver,cancel}` | Shipment lifecycle transitions | `logistics.update` |
| `GET /api/v1/notifications` | The caller's own notifications (paginated, `unreadOnly` filter) | authenticated |
| `GET /api/v1/notifications/unread-count` | The caller's unread notification count | authenticated |
| `POST /api/v1/notifications/{id}/read` \| `/read-all` | Mark one/all of the caller's notifications read | authenticated |
| `WS /ws` (STOMP) | Live push - the caller's own notifications arrive on `/user/queue/notifications` | bearer token on the STOMP CONNECT frame |
| `GET /api/v1/search?q=` | Global search across every module the caller can view | authenticated (each result category individually checks its own `.view` permission) |

More endpoints are added, and this table updated, as each module ships (see `docs/roadmap.md`).
