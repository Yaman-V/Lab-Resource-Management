# Task lists

Hours are ranges (person-hours) from the project estimate; they include the React page for each task. Log your real hours on the board. Order matters inside each list. Task IDs: `P0` phase 0, `ID` identity, `RS` resources, `RV` reservations, `SE` search, `P2/P3` later phases.

## Everyone: Phase 0 (5-9 h each)
- P0-1 Install JDK 21, Maven, Node 20+, Docker, Git, IDE. Verified students: check the Copilot Student benefit.
- P0-2 Clone the repo, run the three start commands in README, log in as each seed account (blocked@ must fail).
- P0-3 Read `docs/CONTEXT.md` and `V1__schema.sql`. Post questions or objections in the status thread.
- P0-4 Post: your Spring and React level (0-3) and your exam/other deadline dates before Jan 2.
- **PM only:** P0-5 compile the Java skeleton, fix any errors, merge to `main` (it was written without a compile check). P0-6 create the board with all tasks below. P0-7 send the instructor email.
- **Phase 0 is done when** all four people can log in as the four roles and see the welcome page.

## PM: Resources & Maintenance (32-60 h)
~~1. RS-1 `Resource` entity with SINGLE_TABLE inheritance (4 subclasses) + repository. **Merge first (2-4 h)**, K and M need it.~~
~~2. RS-2 `ResourceFactory` (Factory Method) + the four resource types + unit tests (4-8 h).~~
~~3. RS-3 Resource CRUD for lab admin (department scope) with a form that changes per type (8-14 h).~~
~~4. RS-4 Public list and detail endpoints/pages (3-5 h). Merge early so `Reservation slice` can pick a resource.~~
~~5. RS-5 Statuses: activate/deactivate, mark unavailable (2-4 h).~~
6. RS-6 Image upload: type and size validation, stored on disk (3-6 h).
~~7. RS-7 Maintenance windows: create/delete, refuse if it overlaps an APPROVED reservation (5-9 h).~~
~~8. RS-8 Utilization stats and resource reservation history, read-only on reservations (5-9 h).~~

## K: Reservations (37-73 h), the longest chain
1. RV-1 `Reservation` entity + repository + status rules (PENDING_APPROVAL -> APPROVED/REJECTED/CANCELLED/COMPLETED) + history rows. **Merge first (4-7 h).**
2. RV-2 `AvailabilityService` with the agreed signature. **Merge early, even simple (2-3 h).**
3. RV-3 Submit request: validate rules, lock the resource row (`PESSIMISTIC_WRITE`) inside `@Transactional`, check availability and maintenance, save as PENDING_APPROVAL (8-16 h).
4. RV-4 Map the `no_overlap_approved` violation to a clean 409 (3-6 h).
5. RV-5 Admin approve/reject (reason required) with history (6-12 h).
6. RV-6 Cancel by user (before start) and by admin (2-4 h).
7. RV-7 My reservations list/detail pages (4-8 h).
8. RV-8 Complete: automatic after end time + manual (3-6 h).
9. RV-9 Admin view of reservations for managed resources (3-6 h).
10. RV-10 Reservation form UI (4-8 h).
- **Help rule:** post this list as sub-tasks on the board by the end of day 1 of Phase 1. Whoever is free (A, M) takes unstarted items.

## A + M: Identity & Admin (24-47 h), then Search (25-48 h). Split the tasks between yourselves; M reviews A's PRs.
Identity first:
- ID-1 Registration (validation, duplicate email/university ID, BCrypt, STUDENT/FACULTY only) + page (3-6 h)
- ID-2 Profile view/update (3-5 h)
- ID-3 User admin: list, block, unblock, soft delete (5-10 h)
- ID-4 Faculties/departments CRUD (5-10 h)
- ID-5 Role assignment by system admin (3-6 h)
- ID-6 Settings read/update (2-4 h)
- ID-7 Fixes after review (3-6 h)
Then help K with unstarted RV items. When Resources and `AvailabilityService` exist, start Search:
- SE-1 `SearchStrategy` interface + 8 strategies (name, type, faculty/department, location, availability, date/time, capacity, equipment specifications) (7-14 h). Six need only the `resources` table, so start them early.
- SE-2 Combine strategies (AND) + search endpoint (3-5 h)
- SE-3 Search page with filters (5-9 h)
- SE-4 Authorized-resources filter (3-6 h), waits for instructor answer A5
- SE-5 Availability and Date/Time strategies wired to `AvailabilityService` (4-8 h)
- SE-6 Resource detail page link into the reservation form (3-6 h)

## Phase 2: Integration (20-40 h, everyone)
- P2-1 Search -> real availability -> reservation flow works end to end.
- P2-2 RBAC sweep: try every endpoint as each role (and logged out); fix leaks. Owner: each slice for its own endpoints.
- P2-3 Validation sweep: bad input on every form and endpoint.

## Phase 3: Hardening and demo (25-50 h)
- P3-1 Concurrency test: N parallel requests for the same slot; exactly one can be approved (K writes, M reviews).
- P3-2 One demo script per scenario in the project document's testing list, with steps in the README (split by slice).
- P3-3 README: how to run, accounts, where Model/View/Controller live, design patterns, assumptions (A4-A7, B defaults).
- P3-4 Code freeze at least 2 days before the deadline; only bug fixes after that.

## If you fall behind (cut in this order)
Utilization stats polish, settings, image extras, auto-complete scheduler (keep manual), combined-filter UI (keep it in the API). Never cut: overlap prevention, RBAC, both patterns, the demo scenarios.
