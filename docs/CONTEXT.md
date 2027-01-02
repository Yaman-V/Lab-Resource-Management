# Project context (paste this file at the start of every AI chat)

## Project
University lab/equipment/facility reservation web app (course SE432). Roles: STUDENT, FACULTY, LAB_ADMIN, SYSTEM_ADMIN.
Backend logic is the focus. Required: Factory Method (resource creation), Strategy (search), concurrency-safe reservations, RBAC, sessions, BCrypt, validation, prepared statements, image upload <= 5 MB.
Deadline: Sat 2027-01-02 23:59. Instructor confirmed: any Java framework is allowed, frontend is free, team of 4 is OK.

## Stack
Java 21, Spring Boot 3.5 (Web, Data JPA, Security with HttpSession, Validation), Flyway, PostgreSQL 18, JSP + JSTL pages served by Spring Boot (war packaging). Identity, search and resource pages are server-rendered with standard forms and no browser JavaScript; other slices may use `js/api.js` to call their JSON APIs.

## Ownership (one owner per package and per page folder)
| Slice | Package / page folders (under `backend/src/main/webapp`) | Owner |
|---|---|---|
| Identity & Admin | `identity`, `WEB-INF/views/identity` | A + M |
| Resources & Maintenance | `resources`, `WEB-INF/views/resources` | Y |
| Reservations | `reservations`, `WEB-INF/views/reservations`, `js/reservations` | K |
| Search (last) | `search`, `WEB-INF/views/search` | A + M |
| Shared: `config`, `common`, `WEB-INF/views/common`, `home.jsp`, `error.jsp`, `css/app.css`, `js/api.js`, `V1/V2` migrations | PM approves every change |   |

## Data contract (shared database)
A slice WRITES only its own tables and may READ others through repositories/entities.
| Table | Owner |
|---|---|
| users, faculties, departments, settings | Identity |
| resources, resource_categories, maintenance_windows | Resources |
| reservations, reservation_history | Reservations |
The schema is `V1__schema.sql` plus later migrations (`V210` adds categories). `ddl-auto: validate` means any entity that does not match the schema fails at startup. Fix the entity or add a migration, never "auto-update".

## The only cross-slice code call
Package `reservations`, written by K:
```java
public interface AvailabilityService {
    /** true if the resource is AVAILABLE, inside operating hours, has no approved reservation and no maintenance overlapping [start, end) */
    boolean isAvailable(Long resourceId, LocalDateTime start, LocalDateTime end);
}
```
K merges this signature early (even with a simple body). Search calls it for the Availability and Date/Time strategies. Everything else is shared through tables, except that the search page lists departments through Identity's `FacultyManagementService` and its page beans, and Identity calls `ReservationCancelService.cancelActiveOf(userId, adminId, note)` when a user is blocked or deleted, so Reservations still writes its own tables.
Early merges that unblock others: PM merges the `Resource` entity + repository first; K merges `Reservation` entity + `AvailabilityService` first.

## Conventions
- **API:** JSON under `/api/<slice>/...`. Admin-only: `/api/admin/**`. Lab admin or system admin: `/api/lab/**` (enforced in SecurityConfig).
- **Pages:** a `@Controller` in the slice returns a view name (`"identity/login"` renders `WEB-INF/views/identity/login.jsp`). Page URLs have no `/api` and follow the API's role paths (`/admin/**`, `/lab/**`); logged-out visitors are redirected to `/login`. A page starts with the prelude, sets `title`, and includes `common/header.jspf` ... `common/footer.jspf`. Identity, search and resources pages use normal GET/POST forms; their controllers call the existing service layer and render the result directly, and the pages set `noJavaScript` so the header leaves `api.js` out. Identity and search controllers put beans in the `Model` (public classes with getters: JSP cannot read a record as `${user.name}`) and handle their own exceptions, otherwise the visitor sees the API's JSON error. Other JSP pages may use `api(method, path, body)` in `js/api.js` to call the JSON APIs. Page access is guarded by the URL rules in SecurityConfig (`/admin/**`, `/lab/**`), not `@PreAuthorize`, so a denied visitor sees `error.jsp`. Keep `.jsp` files ASCII (write `&middot;`, not `·`): JSP reads its source as ISO-8859-1. Data shown on the page may contain any characters. Print user data with `<c:out>`.
- **Status codes:** 200/201 ok, 400 validation, 401 not logged in, 403 not allowed, 404 not found, 409 conflict (overlap, duplicate email).
- **Errors:** always `{code, message, details}` via `GlobalExceptionHandler`.
- **Layers:** Controller (HTTP only) -> Service (rules, `@Transactional`) -> Repository. Entities are never returned directly; use DTO records.
- **Authorization:** `@PreAuthorize` on controllers AND ownership/scope checks in services (a student must never read another student's reservation; a LAB_ADMIN only manages resources of their own department).
- **Validation:** Bean Validation (`@NotBlank`, `@Email`, ...) on every request DTO. Never trust the client or the browser form.
- **SQL:** JPA/Spring Data or named parameters only. Never concatenate strings into queries.
- **Migrations:** only through Flyway. Version blocks to avoid clashes: Identity `V1xx`, Resources `V2xx`, Reservations `V3xx`, Search `V4xx` (e.g. `V210__add_resource_index.sql`). Never edit a merged migration.
- **Passwords:** BCrypt via the `PasswordEncoder` bean. Never log passwords.
- **Time:** `LocalDateTime`, no time zones. Intervals are `[start, end)`: 10:00-11:00 and 11:00-12:00 do not overlap.
- **Maintenance status:** `resources.status` retains the resource's normal status. The resource catalog and search show `UNDER_MAINTENANCE` only while the current time falls inside a maintenance window, then show the saved status again. Maintenance windows cannot overlap an `APPROVED` reservation; the reservation availability check must also reject bookings overlapping any maintenance window.
- **Deletes:** soft delete (`deleted = true`), history stays.
- **Naming:** Java classes `PascalCase`, tables/columns `snake_case`, endpoints plural nouns, JSP pages and their scripts lowercase (`mine.jsp` + `js/reservations/mine.js`).
- **Git:** `main` always builds. Branch `<slice>/<short-name>`, small PRs, one reviewer from another slice, squash merge. Commit messages: `slice: what`.
- **Definition of done (per task):** code + validation + role check + one test + demo steps added to README + PR reviewed.

## API plan (endpoints are suggestions; the owner may refine, and must update this list in the same PR)
- Identity: `GET/POST /api/auth/register` (GET returns the faculties with their departments for the form), `GET /api/auth/me` (exists), `GET/PUT /api/profile`, `GET /api/admin/users`, `POST /api/admin/users/{id}/block|unblock`, `DELETE /api/admin/users/{id}`, `PUT /api/admin/users/{id}/role`, `GET/POST /api/admin/faculties`, `PUT/DELETE /api/admin/faculties/{id}`, `POST /api/admin/faculties/{id}/departments`, `PUT/DELETE /api/admin/departments/{id}` (delete only while nothing uses it, else 409), `GET/PUT /api/admin/settings`
- Resources pages (server-rendered, no JS): `GET /resources`, `GET /resources/{id}`, `GET /lab/resources`, `GET /lab/resources/new`, `GET /lab/resources/{id}/edit`, `GET /lab/resources/{id}/history`, `GET /lab/resources/{id}/utilization`; create/update/delete/status/maintenance actions use POST forms under `/lab/resources`. Categories (system admin): `GET/POST /admin/categories`, `POST /admin/categories/{id}/rename|delete`. The page controllers call the existing services directly. Resource JSON endpoints were removed with the React resource UI; `/api/search/resources` remains owned by Search.
- Reservations: `POST /api/reservations`, `GET /api/reservations/mine`, `POST /api/reservations/{id}/cancel`, `GET /api/lab/reservations`, `POST /api/lab/reservations/{id}/approve|reject|complete|cancel`, `GET /api/reservations/{id}/history`
- Search: `GET /api/search/resources?name=&type=&facultyId=&departmentId=&location=&minCapacity=&specs=&date=&from=&to=&availableNow=` (logged-in users; all optional, combined with AND; `specs` matches the description, supported activities, computer specs/software/OS, equipment model and room facilities). `date`, `from` and `to` go together and keep the resources free for that whole period; `availableNow=true` keeps those free at this moment. Both ask `AvailabilityService`. Students only get resources of their own department (A5).

## Assumptions until the instructor answers (change = one policy class or migration, tell the PM)
- A4: only APPROVED reservations are blocked from overlapping (DB constraint). Pending may overlap; approving a conflicting one returns 409.
- A5: students are authorized only for the resources of their own department; other roles see all departments. The project document requires it ("Students must only see resources they are authorized to access"). Search, the resource catalog and booking all enforce it, so a student never finds or books another department's resource. The catalog requires login and hides deleted and `INACTIVE` resources. `UNAVAILABLE` and `UNDER_MAINTENANCE` resources remain visible with their status.
- A6: self-registration creates STUDENT or FACULTY only; LAB_ADMIN/SYSTEM_ADMIN are set by a system admin.
- A7: "Laboratory" is a resource type; a LAB_ADMIN manages the resources of their own department.
- B defaults: 30-minute slots, same-day bookings only, inside operating hours, no past times, max length from `settings.max_booking_hours`, exclusive booking, faculty uses the same approval flow, auto-complete after end time + admin can mark completed, maintenance cannot be scheduled over approved reservations, images on disk (JPG/PNG).

## Known simplifications
- CSRF protection is disabled; the session cookie is `HttpOnly` + `SameSite=Lax` and the pages and API are same-origin. Enable CSRF later only if time remains.
- No email notifications, no deployment beyond running locally.

## AI usage rules
Paste this file, then only the interfaces/entities your task needs. Ask for one task at a time. You must understand and be able to explain every line of the locking logic and both patterns. Never paste secrets.
