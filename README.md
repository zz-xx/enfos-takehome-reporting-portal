# Enfos Take-Home Reporting Portal

An internal reporting portal to browse the available reports, open one, and explore its data in a table.

**Stack**: Java 21 · Spring Boot 4.1 · React 19 · TypeScript · Vite 8 · Tailwind 4 · nginx · Docker Compose

## Quick start

The only prerequisite is **Docker Desktop**.

```bash
git clone https://github.com/zz-xx/enfos-takehome-reporting-portal
cd enfos-takehome-reporting-portal
docker compose up --build
```

Then open **<http://localhost:3000>**.

| | |
|---|---|
| **Portal** | <http://localhost:3000> |
| API | <http://localhost:8080/api/reports> |
| **Interactive API console** | <http://localhost:8080/swagger-ui.html> |
| Health | <http://localhost:8080/actuator/health> |

The first build pulls base images, resolves Maven and npm dependencies and runs the test suite. Takes around 90 seconds on a 16-core machine, longer on slower hardware. Subsequent starts take about 15
seconds. `docker compose down` stops and removes everything.

See [Local development](#Local-development) for how to run without Docker.

## Project layout

```
enfos-reporting-portal/
├── docker-compose.yml          the single command
├── backend/                    Spring Boot · Java 21 · Maven wrapper
│   ├── Dockerfile              multi-stage: JDK build (runs tests) → JRE runtime, 
│   └── src/main/java/com/enfos/takehome/reporting/
└── frontend/                   React 19 · TypeScript · Vite · Tailwind
    ├── Dockerfile              multi-stage: node build → nginx
    ├── nginx.conf              SPA fallback, backend proxy, gzip, cache headers
    └── src/
```

## Architecture

```
                    ┌──────────────── docker compose ────────────────┐
   Browser          │                                                 │
      │             │   frontend                       backend        │
      │  :3000      │   nginx:alpine                   temurin-jre    │
      └────────────►│   ├─ serves the React bundle     Spring Boot    │
                    │   └─ proxies /api, /actuator ───► :8080         │
                    │                /v3/api-docs                     │
                    │                /swagger-ui                      │
                    └─────────────────────────────────────────────────┘
```

**The proxy is why this project contains no CORS configuration at all.** `http://backend:8080`
resolves between containers, but the browser runs on the host and cannot reach it. So the browser
fetches relative paths from the origin it already has and nginx forwards them to same-origin. Therefore, no`@CrossOrigin` is required anywhere in the Java. Vite's dev-server proxy does the identical job during development, so both environments behave the same way.

Check the [backend README](./backend/README.md) and [frontend README](./frontend/README.md), respectively, for concrete implementation details.

## API

| Method | Endpoint | Returns |
|---|---|---|
| GET | `/api/reports` | Metadata for the three reports |
| GET | `/api/reports/users` | Users rows |
| GET | `/api/reports/departments` | Departments rows |
| GET | `/api/reports/projects` | Projects rows |

Row endpoints accept `page` (≥ 0, default 0), `size` (1–200, default 50) and `q` (case-insensitive
substring). Full interactive reference at **`/swagger-ui.html`**.

Every list endpoint returns the same envelope and never a bare array since it would become a breaking change the moment pagination metadata was needed:

```jsonc
GET /api/reports/users?q=alice&page=0&size=50

{
  "data": [ /* rows */ ],
  "meta": { "total": 3, "page": 0, "size": 50, "totalPages": 1, "hasNext": false }
}
```

`q` is applied **before** pagination, so `meta.total` is the size of the filtered result set.
`hasNext` is supplied by the server so the client never derives it. That arithmetic is where infinite scroll usually acquires an off-by-one on exact page boundaries.

Errors are RFC 7807 `application/problem+json`, and a 404 tells you how to fix the request:

```jsonc
GET /api/reports/nope   →   404

{
  "title": "Report not found",
  "status": 404,
  "detail": "No report registered with id 'nope'",
  "requestedReport": "nope",
  "availableReports": ["users", "departments", "projects"]
}
```
---

## Data

Generated in memory at startup from a fixed RNG seed. Sizes are configurable (`app.data.*`) rather than hardcoded.

The three datasets are **not independent**. They are modelled as a relational schema and generated to reference each other, with a real join table for the many-to-many:

```
department 1──< app_user            (home department)
department 1──< project             (lead department)
app_user   1──< project             (owner)
app_user   >──< project             via project_member  ← the true M:N
```

Derived fields such as employee count, manager name, team size, departments spanned are computed at request time rather than stored, so they cannot drift from the data they describe. `department.
manager_id` and `app_user.department_id` form a circular foreign key, so users are generated first and managers back-filled.

The generator validates ten invariants at startup and refuses to boot if any fails, including `SUM(employeeCount) == 750`.

Department sizes are weighted rather than uniform (Engineering 143, Facilities 11), and the
department assignments are shuffled before ids are issued because the first page of Users would
be 50 rows of a single department. However, in actual application it is beneficial to have users sorted by department by default. Shuffle was done here solely for presentation and to show variation of data on frontend on first load.

---

## Core Assumptions

* **System is built to handle roughly 10,000 rows per report comfortably, and strained by 50,000.** The system doesn't necessarily breaks even beyond 50,000. Memory and frontend are fine at 50,000 users which is about 15 MB and offset pagination does not decay in memory, since slicing a list is O(1). What breaks is **search**: filtering builds and lowercases a searchable string for every row on every request, so at 50,000 rows a single filter costs 25–40ms and allocates around 20 MB. This work belongs in a proper optimized database at this limit, handled at repository layer. There is no upper limit to row count but only assumption that dataset has to fit in one JVM and be rebuildable at each startup.

* **Deliberately modelled as an internal production tool to prevent scope creep.** What that makes
secondary is defence against hostile traffic. There is no rate limiting, no request throttling, and no authentication. The assumption is that access control sits at the network edge, and that anyone who can reach the API is entitled to see everything in it. It also makes error responses deliberately generous. A 404 for an unknown report returns the list of valid report ids, which is helpful internally and would be an enumeration weakness on a public API.

* **The three datasets are assumed to describe one organisation, and are relational.** Users, departments and projects arrive as three flat column lists with nothing stating that they connect. They are nonetheless modelled relationally - people belong to a department, projects are owned by a person and led by a department, and people are staffed onto many projects through a join table. Every derived value such as employee count, team size, departments spanned is computed from this model at request time rather than stored. So the three reports cannot contradict one another.

* **Each person has exactly one home department.** The alternative makes the sum of every
department's employee count a multiple of headcount, which reads as a bug on the Departments
report.

* **The backend is treated as registry to scale for N reports.** The backend is designed as a registry rather than three individual endpoints for `Users`, `Departments` or `Projects` and the frontend renders any report from a column definition. Adding a
more reports is one backend class and one frontend config.

* **The data is assumed to be clean, and without any errors.** Generation guarantees referential integrity. Every foreign key resolves, every department has a manager drawn from its own members, every project owner is on the project's team. Ten invariants are checked at startup and the application refuses to boot if any fails. 

* **`lastUpdated` is the moment the dataset was generated.** We do have a field for when a report was last updated, but with data built at startup there is no real refresh time. So itt stands in for what would be the last time data was loaded.

## Tradeoffs

* **In-memory data, no database.** The biggest tradeoff is that all data resets when the application restarts. The `@Repository` classes already implemented so that that swap will be seamless, so replacing the in-memory implementation with persistent storage would be a simple change.

* **Registry over three parallel controllers.** Using a registry means adding a new report requires one new class rather than duplicating a controller/service pair, while shared concerns such as pagination are implemented only once. The cost might seem overdesigning for just three reports, but the alternative would result in roughly 70% duplicated code.

* **Offset pagination.** Offset pagination addresses a real payload-size concern with 750 rows and is inexpensive to implement over an in-memory list. At substantially larger scale, this would likely be replaced with keyset or cursor pagination to avoid the performance degradation associated with deep offsets.

* **Server-side row filtering.** Filtering must happen on the server because client-side filtering is incompatible with server-side pagination and can silently miss matches that exist on pages the client has not loaded. At larger scale, the same behavior would move into a SQL `WHERE` clause or, for ranked matching, a dedicated search index.

* **Derived fields are not stored.** Derived values are calculated rather than stored because maintaining two independent copies of the same fact creates an opportunity for them to diverge. With no more than roughly 930 rows and pre-built indexes, these calculations complete in sub-millisecond time. At larger scale, the same derivations would naturally move into database `GROUP BY` and `JOIN` operations.

* **No caching.** There is currently nothing expensive enough to justify caching, so introducing one would create invalidation complexity without a measurable performance benefit. If the application later sits behind a real database or performs expensive aggregations, caching could be introduced at the service layer.

* **No CORS configuration.** The proxy keeps requests same-origin in both environments, so there is no cross-origin behavior to configure and therefore no CORS configuration to maintain incorrectly. If the frontend and backend were genuinely hosted on separate origins, the appropriate solution would be a centralized `CorsConfigurationSource`

* **No auth.** Authentication and authorization are excluded because they are outside the scope as explained in assumptions. However, even for internal tool, role-based access control would be necessary because otherwise anyone capable of reaching the API could access all exposed data.

* **Only designed for single instance.** Multi-instance deployment is outside the current scope, but the API is intentionally stateless. There are no sessions and no per-request state retained on the server. As a result, multiple replicas would not require coordination as long as each instance exposes the same read-only data.

* **Tests run inside the Docker build adds to startup time.** Running tests as part of the Docker build means that an image cannot be produced from code that fails the test suite, effectively making the resulting image self-certifying. In a mature CI pipeline, tests would typically run once against the verified commit and the image would then be built from that commit rather than repeating the tests for every image build.

* **Hand-written API types on the frontend instead of generating client types.** With only four endpoints and six record types, manually defining the frontend API types is simpler than introducing an additional generation step and dependency for relatively little benefit. If the API surface became significantly larger, generating client types from `/v3/api-docs` would become worthwhile.

## Local development

**Prerequisites:** JDK 21 and Node 22+. Maven is not needed since the repository
includes the wrapper.

```bash
# terminal 1
cd backend && ./mvnw spring-boot:run        # :8080

# terminal 2
cd frontend && npm install && npm run dev   # :5173
```

Open <http://localhost:5173>. Vite proxies `/api`, `/actuator`, `/v3/api-docs` and `/swagger-ui` to
the backend — the same four paths nginx proxies in the container, so development and production
behave identically.

Other useful commands:

```bash
cd backend  && ./mvnw javadoc:javadoc   # → target/reports/apidocs/index.html
cd frontend && npm run build            # type-check + production bundle
```

## Testing

```bash
cd backend && ./mvnw test          # 47 tests, ~12s
```

Tests also run **inside the Docker build**, so the backend image cannot be produced from code that
fails them. `docker compose up --build` doubles as a verification run.

| Suite | Covers |
|---|---|
| `MockDataGeneratorTest` (14) | Every invariant, recomputed from the output rather than trusting the generator's own validation; determinism; weighted headcount |
| `ReportServiceTest` (14) | Pagination boundaries against ten known rows, including a page past the end and an overflow guard; **filter-before-paginate** |
| `ReportControllerTest` (9) | Routing, parameter defaults, boundary values, 400s, the 404 body, and that a 500 leaks nothing |
| `ReportIntegrationTest` (6) | Derived columns end to end against the real dataset |
| `ReportingApplicationTests` (1) | Context loads — the wiring smoke test |

Coverage (JaCoCo, `target/site/jacoco/index.html`): **95.1% instruction, 78.9% branch**, excluding
records, enums and configuration, which are largely compiler-generated.
