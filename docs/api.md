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

| Endpoint | Purpose |
|---|---|
| `GET /actuator/health` | Liveness/readiness check |

More endpoints are added, and this table updated, as each module ships (see `docs/roadmap.md`).
