# Lab Reservation System (SE432)

Spring Boot 3.5.7 (Java 21) + PostgreSQL 18, with JSP pages served by the backend. Read `docs/CONTEXT.md` and this README before starting.

## Team tools and versions

| Tool              | Version / use                                                   |
| ----------------- | --------------------------------------------------------------- |
| IntelliJ IDEA     | Open and run the backend; use its Maven integration             |
| JDK               | 21                                                              |
| Spring Boot       | 3.5.7 (set in `backend/pom.xml`)                                |
| PostgreSQL        | 18, running as a local Windows service                          |
| DBeaver           | Optional GUI for connecting to PostgreSQL and running setup SQL |

Docker is not required for this setup. Use the same PostgreSQL version and local database settings as the rest of the team.

## First-time setup

### 1. Create the local PostgreSQL role and database

Start the PostgreSQL 18 Windows service. In DBeaver, connect to the local server using:

| Setting  | Value                                          |
| -------- | ---------------------------------------------- |
| Host     | `localhost`                                    |
| Port     | `5432`                                         |
| Database | `postgres`                                     |
| User     | `postgres`                                     |
| Password | The password set when PostgreSQL was installed |

Open a SQL editor for that connection and run each statement separately:

```sql
CREATE ROLE labres WITH LOGIN PASSWORD 'labres';
```

```sql
CREATE DATABASE labres OWNER labres;
```

These are local development credentials and must match `backend/src/main/resources/application.yml`. Do not use the PostgreSQL administrator password as the app password. Flyway applies `V1` and `V2` automatically when the backend starts, including the `btree_gist` extension, schema, and demo data. Do not run the migration files manually.

### 2. Run the backend

1. Open the `backend` folder in IntelliJ.
2. Set the project SDK to JDK 21 and allow IntelliJ to import the Maven project from `pom.xml`.
3. Open `src/main/java/com/lab/LabReservationApplication.java` and run its `main()` method.
4. Wait for `Started LabReservationApplication` in the Run window, then open `http://localhost:8080`. The pages and the API are both served from there.

If the pages answer 404 while the API works, set the run configuration's working directory to the `backend` folder (the JSP files are found relative to it).

## Run it again later

Start the PostgreSQL Windows service, then run `LabReservationApplication` in IntelliJ.

## Log in and out

1. Open `http://localhost:8080`; you are sent to the login page.
2. Log in as `student1@univ.edu` (password `Password123!`). The home page opens with your email and a **Log out** button in the top bar.
3. As that student, open `http://localhost:8080/admin/users`: the page answers **403 Forbidden**.
4. Click **Log out**; you are back on the login page, and opening `/` sends you there again.

## Browse the resource catalog

1. Start the backend as described above.
2. Open `/resources` in the browser; after signing in, the server renders the catalog without browser JavaScript; logged-out visitors are redirected to `/login`. Students see only their own department's resources.
3. Open a resource to view its details, type-specific fields, status, and image when one is set. Soft-deleted and `INACTIVE` resources are hidden; `UNAVAILABLE` and `UNDER_MAINTENANCE` resources remain visible with their status.

## Manage resources

1. Sign in as `labadmin@univ.edu` (password: `Password123!`) and open **Manage resources** from the top bar.
2. Use **Create resource**, choose its type, optionally choose a JPG or PNG image up to 5 MB, and submit the form. Edit forms keep the original resource type fixed; leaving the image field empty keeps its current image, choosing a new one replaces it, and **Remove current image** clears it.
3. Use the forms to edit, soft-delete, activate/deactivate, or mark a resource unavailable/available. Status changes cannot override `UNDER_MAINTENANCE`.
4. The lab admin can manage only their department. A system admin can manage resources across departments and must provide a department ID when creating one.
5. Open **Manage maintenance** for a resource to list, schedule, or delete maintenance windows. A window overlapping an approved reservation is rejected; while a window is active, the resource displays `UNDER_MAINTENANCE` and returns to its saved status when the window ends.
6. Click **History** on a managed resource to see all its reservations, newest first. Click **Utilization** to see how much of its schedulable time was booked in a date range (default: last 30 days), with reservation counts by status.
7. Resource pages submit to Spring MVC controllers, which call the resource services and render JSP. The resource JSON endpoints were removed with the React resource UI; search remains available through `/api/search/resources`.

## Register an account

1. Open `http://localhost:8080/register` (or **Register** on the login page). Fill in the form; departments are listed under their faculty, so choosing one sets both.
2. Submit: the account is created, you are logged in automatically and the home page opens with your email in the top bar. Registering the same email again shows "This email is already registered"; a password under 8 characters is refused.

The same through the API:

1. `GET http://localhost:8080/api/auth/register` lists the faculties with their departments.
2. Register as a student or faculty member:
   ```bash
   curl -i -H "Content-Type: application/json" http://localhost:8080/api/auth/register -d '{"fullName":"Lina Haddad","email":"lina@univ.edu","password":"Secret123!","universityId":"S1001","facultyId":1,"departmentId":1,"role":"STUDENT"}'
   ```
   Expect `201` with the new account. Sending it again returns `409` (`EMAIL_TAKEN`; the email is case-insensitive), a used university ID returns `409` (`UNIVERSITY_ID_TAKEN`), a department outside the chosen faculty returns `400` (`INVALID_DEPARTMENT`), and `LAB_ADMIN`/`SYSTEM_ADMIN` returns `400`.
3. The API does not log you in: log in with the new email and password; the email may be typed in any case.

## View and update your profile

1. Log in and click **Profile** in the top bar: your account details are shown with your faculty and department.
2. Change your name and click **Save**; "Your profile was saved" appears.
3. To change your password, fill in **Current password** and **New password**. Filling only one of them is refused. A wrong current password shows "The current password is incorrect" and changes nothing. Leave both empty to keep your password.

The same through the API:

1. Log in and keep the session cookie:
   ```bash
   curl -c cookies.txt --data-urlencode "email=student1@univ.edu" --data-urlencode "password=Password123!" http://localhost:8080/api/auth/login
   ```
2. `curl -b cookies.txt http://localhost:8080/api/profile` shows your account with faculty and department names.
3. Change your name: `curl -b cookies.txt -X PUT -H "Content-Type: application/json" http://localhost:8080/api/profile -d '{"fullName":"Student Renamed"}'`.
4. Change your password by adding `"currentPassword":"Password123!","newPassword":"NewSecret1!"` to the same body. A wrong or missing current password returns `400` (`WRONG_CURRENT_PASSWORD`) and changes nothing.
5. Email, role, faculty, department and university ID cannot be changed here; extra fields are ignored.

## Manage users (system admin)

1. Log in as `admin@univ.edu` and click **Users** in the top bar (only system admins see it; other roles get "403 Forbidden" on `/admin/users`).
2. Click **Block** next to a user: their status turns Blocked and their next page load sends them to the login page. **Unblock** reverses it.
3. Pick another role in the user's **Role** list and click **Save**; the user has to log in again.
4. Click **Delete**, then **Confirm**: the user disappears from the list (soft delete) and their session ends. Your own row says "Your account" and has no buttons because you cannot change your own account.
5. Blocking or deleting a user also cancels their pending and approved reservations that have not ended, so the time is free again. Log in as `student1@univ.edu` and book a resource, then block them as the admin: **Lab reservations** shows the booking as cancelled, and the `reservation_history` table keeps who cancelled it and why. Finished reservations stay as they were, and **Unblock** does not bring cancelled ones back.

The same through the API:

1. Log in as `admin@univ.edu` and keep the cookie (`curl -c admin.txt ...` as in the profile steps).
2. `curl -b admin.txt http://localhost:8080/api/admin/users` lists every user that is not deleted.
3. Log in as `student2@univ.edu` in a second cookie file, then block them: `curl -b admin.txt -X POST http://localhost:8080/api/admin/users/5/block`. Their next API request returns `401` (`SESSION_ENDED`), their next page load goes to the login page, and they cannot log in again.
4. `POST .../users/5/unblock` lets them log in again; `curl -b admin.txt -X DELETE http://localhost:8080/api/admin/users/5` soft-deletes them (`204`) and ends their session the same way.
5. Change a role: `curl -b admin.txt -X PUT -H "Content-Type: application/json" http://localhost:8080/api/admin/users/3/role -d '{"role":"LAB_ADMIN"}'`. The user's open session ends at once; after logging in again they manage their own department's resources.
6. Admins cannot block, unblock, delete or change the role of their own account (`400`, `OWN_ACCOUNT`); an unknown or deleted user returns `404`. Other roles get `403`.

## Manage faculties and departments (system admin)

1. Log in as `admin@univ.edu` and click **Faculties** in the top bar: each faculty is listed with its departments.
2. Type a name under **New faculty** and click **Add faculty**; inside a faculty, **Add department** adds a department to it. A name already taken shows an error.
3. **Rename** opens a box for the new name; **Delete** opens a **Confirm** button. A department still used by users or resources, or a faculty that still has departments or users, cannot be deleted and the page says why.

The same through the API:

1. With the admin cookie from above, `curl -b admin.txt http://localhost:8080/api/admin/faculties` lists the faculties with their departments.
2. Create a faculty: `curl -b admin.txt -H "Content-Type: application/json" http://localhost:8080/api/admin/faculties -d '{"name":"Medicine"}'` (`201`; a name already taken returns `409`).
3. Add a department to it: `POST /api/admin/faculties/{id}/departments` with `{"name":"Nursing"}`. Rename with `PUT /api/admin/faculties/{id}` or `PUT /api/admin/departments/{id}` and the same body.
4. `DELETE /api/admin/departments/{id}` and `DELETE /api/admin/faculties/{id}` only work while nothing uses them: a department with users or resources, or a faculty with departments or users, returns `409`. Soft-deleted users and resources still count, since they keep their history.

## Booking settings (system admin)

1. Log in as `admin@univ.edu` and click **Settings** in the top bar (other roles get "403 Forbidden" on `/admin/settings`): the form shows the current slot length, longest booking and same-day rule.
2. Change them and click **Save**; "The settings were saved" appears and the values stay after a reload.

The same through the API:

1. `curl -b admin.txt http://localhost:8080/api/admin/settings` returns `{"slotMinutes":30,"maxBookingHours":4,"sameDayOnly":true}`.
2. Update all three at once: `curl -b admin.txt -X PUT -H "Content-Type: application/json" http://localhost:8080/api/admin/settings -d '{"slotMinutes":15,"maxBookingHours":2,"sameDayOnly":false}'`.
3. Invalid values return `400`: `slotMinutes` must be 5, 10, 15, 20, 30 or 60, and `maxBookingHours` must be 1-24.

## Search resources

1. Log in as `faculty@univ.edu` and click **Search** in the top bar. All visible resources are listed.
2. Fill in any filters (name, type, faculty, department, location, minimum capacity, specifications such as `ubuntu`) and click **Search**; only resources matching all of them remain. An invalid filter typed into the address bar shows an error. The filters stay in the address bar, so refresh and Back keep the search; **Reset** clears them all and lists everything again.
3. To find what is free at a certain time, fill in **Free on**, **From** and **To** together. The seed data is dated from the day the database was created: on the day after that, 10:00-11:00 leaves out SE Lab 1 (approved reservation) and 13:00-14:00 leaves out the oscilloscope (maintenance). A missing field, an end before the start, or a past time shows an error.
4. Tick **Available now** for resources that are free at this moment; outside operating hours the list is empty.
5. Students only see the resources they are authorized for, which we take to be those of their own department (assumption A5). The project document requires this ("Students must only see resources they are authorized to access"), and the catalog and booking follow the same rule. Search without filters as `student1`: only the three Software Engineering resources appear. As `student2`: only the oscilloscope.
6. Click a resource's name to open its details.

The same through the API:

1. Log in as `faculty@univ.edu` (cookie in `faculty.txt`); a student gets only the resources of their own department.
2. `curl -b faculty.txt "http://localhost:8080/api/search/resources?type=SCIENTIFIC_EQUIPMENT"` returns the oscilloscope and the spectrometer.
3. Combine filters (all optional, joined with AND): `name`, `type`, `facultyId`, `departmentId`, `location`, `minCapacity`, `specs` (free text over the description, supported activities, computer specs/software/OS, equipment model and room facilities), `date` + `from` + `to` (free for that whole period, e.g. `date=2027-01-05&from=10:00&to=11:00`), and `availableNow=true`, e.g. `?departmentId=1&minCapacity=12` or `?specs=ubuntu`.
4. Inactive and deleted resources never appear; a resource inside a maintenance window shows `UNDER_MAINTENANCE`. Invalid values (e.g. `type=SPACESHIP`, `minCapacity=0`) return `400`.

## Book and approve a reservation

1. Log in as `student1@univ.edu` and click **Book** in the top bar. Choose a resource (its opening hours are next to its name), a date, **From**, **To** and a purpose, then click **Request booking**. The times on offer follow the slot length in **Settings**.
2. **My reservations** opens with the request as "pending approval". Click the resource's name to see its history; **Cancel** works until the start time.
3. Log in as `labadmin@univ.edu` and open **Lab reservations**: **Approve** the request, or **Reject** it with a reason. Once an approved reservation has started, **Complete** closes it early; otherwise it is completed automatically within about a minute of its end. Admins can also cancel.
4. Pending requests for the same time may overlap. Approve one of two overlapping requests, then try the other: the page says the resource is no longer available.
5. Overnight bookings: as `admin@univ.edu`, open **Settings** and untick **A booking must start and end on the same day**. The booking form now also has an **End date**. The whole booking must be inside the opening hours, so a stay past midnight only fits a resource that is open around the clock: set its hours to 00:00 and 23:59 under **Manage resources** (closing at 23:59 counts as open until midnight). The longest booking in **Settings** still applies.
6. Tick the setting again: new overnight requests are refused, and so is approving one that was still pending. Overnight reservations that were already approved stay approved.

The same through the API (cookies as in the profile steps; use a future date):

1. Book: `curl -b cookies.txt -H "Content-Type: application/json" http://localhost:8080/api/reservations -d '{"resourceId":1,"startTime":"2027-03-01T10:00:00","endTime":"2027-03-01T11:00:00","purpose":"Project work"}'` returns `201`. Times that break the booking settings return `400`; a resource that is not available then returns `409`.
2. `GET /api/reservations` lists your own reservations, `GET /api/reservations/{id}` adds the history, and `POST /api/reservations/{id}/cancel` cancels.
3. As a lab admin: `GET /api/lab/reservations`, then `POST /api/lab/reservations/{id}/approve`, `/reject` (body `{"reason":"..."}`), `/complete` or `/cancel`.

## How reservation concurrency works

- **One lock per resource.** Booking, approving, rejecting, cancelling and completing a reservation, and deleting a resource, each run in a database transaction that locks the resource's row (`PESSIMISTIC_WRITE`) before it checks availability or changes a status. Two of these on the same resource run one after the other; different resources do not wait for each other.
- **Check after locking.** Booking and approval check availability (status, opening hours, maintenance, approved reservations) only once they hold the lock. Actions on an existing reservation also re-read it after locking, so a decision is never based on a status that changed while waiting.
- **Only approved reservations block a time.** Overlapping pending requests are allowed. When two are approved at once, the second waits, then finds the time taken and gets `409`.
- **The database is the last guard.** The constraint `no_overlap_approved` in `V1__schema.sql` refuses two approved reservations of one resource that overlap, even if the code above had a bug. Times are `[start, end)`, so back-to-back bookings are fine.
- **Jobs that touch several resources** (automatic completion, and cancelling the reservations of a blocked or deleted user) lock them in order of resource ID, to avoid deadlocks between them.
- **Not covered:** scheduling maintenance checks for approved reservations but does not take the lock, so a window saved at the same moment as an approval can overlap it.

## Run the tests

In IntelliJ, right-click `backend/src/test/java` and choose **Run 'All Tests'**, or run **Lifecycle > test** in the Maven tool window. With Maven installed, run `mvn test` in `backend`. These tests need no database.

`ResourceDeletionDatabaseTest` checks the locks on a real PostgreSQL and is skipped unless it is given a separate database. It adds data, so never point it at `labres`:

1. Create the database once, as `postgres`: `CREATE DATABASE labres_test OWNER labres;`
2. Set these environment variables (in IntelliJ: in the run configuration) and run the tests again. Flyway creates the schema.
   ```
   LAB_TEST_DB_URL=jdbc:postgresql://localhost:5432/labres_test
   LAB_TEST_DB_USER=labres
   LAB_TEST_DB_PASSWORD=labres
   ```

`SmokeTest.java` calls a running app on port 8080, including two approvals at the same moment. It adds users and reservations, so start the app on a disposable database by setting `SPRING_DATASOURCE_URL` (for example to the URL above), then run `java SmokeTest.java` in the repository root.

## Seed accounts (password for all: `Password123!`)

| Email                                | Role              | Notes                            |
| ------------------------------------ | ----------------- | -------------------------------- |
| admin@univ.edu                       | SYSTEM_ADMIN      |                                  |
| labadmin@univ.edu                    | LAB_ADMIN         | department: Software Engineering |
| faculty@univ.edu                     | FACULTY           |                                  |
| student1@univ.edu, student2@univ.edu | STUDENT           |                                  |
| blocked@univ.edu                     | STUDENT (BLOCKED) | login must fail                  |

## Structure

```
docs/CONTEXT.md        conventions, contracts, assumptions (paste into AI chats when you wha to use LLM)
backend/               Spring Boot (package com.lab)
  config/ common/      shared, Yaman-approved changes only
  identity/            slice: Ayham + Mohammed
  resources/           slice: Yaman
  reservations/        slice: Khalid
  search/              slice: (built last)
  src/main/resources/db/migration/   V1 schema, V2 seed, then slice blocks (see CONTEXT)
backend/src/main/webapp/
  WEB-INF/views/       JSP pages: common/ (prelude, header, footer), home.jsp, error.jsp; slices add folders: identity/ resources/ reservations/ search/
  css/app.css          shared styles
  js/api.js            shared fetch helper for the reservations JSP pages, which use the JSON API
```
