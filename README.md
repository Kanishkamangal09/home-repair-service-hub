# Home Repair Service Hub

A Spring Boot REST API where homeowners create a customer profile and post repair requests
("listings") that local service providers can later browse and quote on.

This version covers **customer profiles** and **repair requests**: stored in MySQL, exposed through
DTO-based REST endpoints, with request validation, paginated collections and one consistent error format.

**Stack:** Java 17 · Spring Boot 4.1 · Spring Web MVC · Spring Data JPA (Hibernate) · Bean Validation · MySQL · H2 (tests only)

## Getting started

### Prerequisites

- JDK 17 or newer
- MySQL 8+ running locally (default port `3306`)
- Maven is optional; the bundled wrapper (`./mvnw`) downloads it for you

### Database setup

The app creates the database (`home_repair_service_hub`) on first start and Hibernate creates the
tables, so you only need to provide credentials.

```bash
cp .env.example .env
# edit .env and set DB_PASSWORD (and DB_USERNAME if you don't use root)
```

`.env` is git-ignored and is read automatically at startup. You can also export the variables in
your shell instead.

| Variable      | Default                   |
|---------------|---------------------------|
| `DB_HOST`     | `localhost`               |
| `DB_PORT`     | `3306`                    |
| `DB_NAME`     | `home_repair_service_hub` |
| `DB_USERNAME` | `root`                    |
| `DB_PASSWORD` | *(empty)*                 |

Tables created: `customer_profiles`, `customer_profile_tags`, `repair_requests`, `repair_request_tags`.
`spring.jpa.hibernate.ddl-auto=update` never drops data, so records survive a restart. It also never
widens an existing column: if your database was created by an earlier version of this app, drop it
once (`DROP DATABASE home_repair_service_hub;`) so the profile description column is recreated at
1000 characters.

### Run

```bash
./mvnw spring-boot:run        # API on http://localhost:8080
./mvnw test                   # 61 integration tests on in-memory H2, no MySQL needed
```

## Project structure

```
src/main/java/edu/sst/homerepairservicehub/
├── HomeRepairServiceHubApplication.java
├── controller/   CustomerProfileController, RepairRequestController
├── service/      CustomerProfileService, RepairRequestService, Paging
├── repository/   CustomerProfileRepository, RepairRequestRepository
├── entity/       CustomerProfile, RepairRequest
├── dto/          *CreateRequest, *ReplaceRequest, *PatchRequest, *Response, *PageResponse, ErrorResponse
├── exception/    GlobalExceptionHandler and the four custom exceptions
└── validation/   NoExplicitNulls (rejects "field": null in PATCH bodies)
```

## Data model

| Entity            | Fields                                                                 |
|-------------------|------------------------------------------------------------------------|
| `CustomerProfile` | `id` (generated), `name`, `email` (unique), `description`, `tags` (area tags) |
| `RepairRequest`   | `id` (generated), `title`, `description`, `tags` (category tags), `owner` → `CustomerProfile` |

One profile owns many repair requests. The relationship is a JPA `@ManyToOne` from
`RepairRequest.owner`, stored as the foreign key `repair_requests.customer_id`. A request can only
point at a profile that exists. Tags are stored with `@ElementCollection` in their own tables.

## API

### Customer profiles: `/api/profiles`

| Method | Path                                  | Java method   | Success | Returns |
|--------|---------------------------------------|---------------|---------|---------|
| POST   | `/api/profiles`                       | `create`      | 201     | profile |
| GET    | `/api/profiles?page=&size=`           | `findAll`     | 200     | page    |
| GET    | `/api/profiles/{id}`                  | `findById`    | 200     | profile |
| PUT    | `/api/profiles/{id}`                  | `replace`     | 200     | profile |
| PATCH  | `/api/profiles/{id}`                  | `patch`       | 200     | profile |
| GET    | `/api/profiles/search?tag=&page=&size=` | `searchByTag` | 200   | page    |

### Repair requests: `/api/listings`

| Method | Path                                            | Java method     | Success | Returns |
|--------|-------------------------------------------------|-----------------|---------|---------|
| POST   | `/api/listings`                                 | `create`        | 201     | listing |
| GET    | `/api/listings?page=&size=`                     | `findAll`       | 200     | page    |
| GET    | `/api/listings/{id}`                            | `findById`      | 200     | listing |
| PUT    | `/api/listings/{id}`                            | `replace`       | 200     | listing |
| PATCH  | `/api/listings/{id}`                            | `patch`         | 200     | listing |
| GET    | `/api/listings/search?tag=&page=&size=`         | `searchByTag`   | 200     | page    |
| GET    | `/api/listings/by-owner/{ownerId}?page=&size=`  | `findByOwnerId` | 200     | page    |

### Examples

```bash
# Create a profile -> 201
curl -X POST localhost:8080/api/profiles -H 'Content-Type: application/json' \
  -d '{"name":"Sam Patel","email":"sam@example.test","description":"Customer in North District","tags":["north-district"]}'
# {"id":1,"name":"Sam Patel","email":"sam@example.test","description":"Customer in North District","tags":["north-district"]}

# Create a listing owned by that profile -> 201
curl -X POST localhost:8080/api/listings -H 'Content-Type: application/json' \
  -d '{"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","tags":["plumbing"],"customerId":1}'

# Search by tag -> 200, one page
curl 'localhost:8080/api/listings/search?tag=plumbing'
# {"content":[{"id":1,"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","tags":["plumbing"],"customerId":1}],
#  "page":0,"size":10,"totalElements":1,"totalPages":1,"first":true,"last":true}

# Listings through their owner, 5 per page -> 200
curl 'localhost:8080/api/listings/by-owner/1?page=0&size=5'

# Replace (PUT: full editable state, including the owner) -> 200
curl -X PUT localhost:8080/api/listings/1 -H 'Content-Type: application/json' \
  -d '{"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base when turned on","tags":["plumbing","kitchen"],"customerId":1}'

# Patch (only the fields you send) -> 200
curl -X PATCH localhost:8080/api/profiles/1 -H 'Content-Type: application/json' \
  -d '{"description":"Customer in North District, near the park"}'
```

## Validation

Every request is validated before anything is stored; an invalid request returns 400 and changes nothing.
Text is trimmed first, so lengths are measured after trimming, and the trimmed value is what gets saved.

| Field | Rule |
|-------|------|
| `name` (profile), `title` (listing) | required, not blank, 2–100 characters |
| `email` | required, valid email format, at most 254 characters |
| `description` (both) | required, not blank, 5–1000 characters |
| `tags` (both) | array required, 0–10 tags, each not blank and 1–40 characters |
| `customerId` (listing) | required on create and replace, positive whole number (`1.5` and `"1"` are rejected) |
| `{id}`, `{ownerId}` | positive whole number |
| `tag` query parameter | required, not blank, 1–40 characters |
| `page` | default 0, at least 0 |
| `size` | default 10, between 1 and 100 |

**PUT** uses the same rules as create: it sends the full editable state.

**PATCH** rules:

- A field that is left out keeps its current value. `{}` is a valid no-op.
- A field that is sent must follow the create rules.
- Sending a field as `null` is rejected: `{"name": null}` returns 400 with `{"name": "must not be null"}`.
  Jackson only calls a DTO setter for fields that appear in the JSON, so each PATCH DTO records which
  fields arrived as `null`, and the class-level `@NoExplicitNulls` constraint reports them.
- `"tags": []` clears the tags.

## Pagination

Every collection endpoint returns the same page shape, sorted by ID ascending:

```json
{
  "content": [ ... ],
  "page": 0,
  "size": 10,
  "totalElements": 12,
  "totalPages": 2,
  "first": true,
  "last": false
}
```

- Paging happens in the database: each repository method takes a `Pageable` and returns a `Page`.
  The tag searches use `select distinct` with a matching `count(distinct ...)` query, so a profile
  tagged both `Pipes` and `pipes` is counted once.
- A page past the end returns 200 with empty `content` and the real totals.
- With no matches at all, `totalPages` is 0 and both `first` and `last` are true.

## Errors

All errors are handled in `GlobalExceptionHandler` (`@RestControllerAdvice`) and share one shape:

```json
{"status":400,"message":"Validation failed","path":"/api/profiles",
 "errors":{"email":"must be a well-formed email address","name":"size must be between 2 and 100"}}
```

`errors` maps each field or parameter to its message, and is `{}` when the error is not about a field.

| Handler | Exception | Status |
|---------|-----------|--------|
| `handleCustomerProfileNotFound` | `CustomerProfileNotFoundException` (profile or owner ID missing) | 404 |
| `handleRepairRequestNotFound` | `RepairRequestNotFoundException` | 404 |
| `handleDuplicateCustomerProfileEmail` | `DuplicateCustomerProfileEmailException` | 409 |
| `handleInvalidRequest` | `InvalidRequestException` (bad values that reach the service) | 400 |
| `handleBodyValidation` | `MethodArgumentNotValidException` | 400 |
| `handleParameterValidation` | `ConstraintViolationException`, `HandlerMethodValidationException` | 400 |
| `handleMalformedRequest` | unreadable JSON, wrong parameter type, missing required parameter | 400 |
| `handleFrameworkHttpError` | unknown URL, wrong method, unsupported media type | 404 / 405 / 415 (kept) |
| `catchAll` | anything else | 500, `"Internal server error"`, cause logged |

Email uniqueness is checked case-insensitively before saving and is also enforced by a database unique
constraint; if two requests race, the constraint violation is translated to the same 409. Every write
runs in a transaction, so a failed request leaves stored data unchanged.

## DTO decisions

Controllers accept request DTOs and return response DTOs; entities never leave the service layer.

| DTO | Fields |
|-----|--------|
| `CustomerProfileCreateRequest` / `ReplaceRequest` / `PatchRequest` | name, email, description, tags |
| `CustomerProfileResponse` | id, name, email, description, tags |
| `RepairRequestCreateRequest` / `ReplaceRequest` / `PatchRequest` | title, description, tags, customerId |
| `RepairRequestResponse` | id, title, description, tags, customerId |
| `CustomerProfilePageResponse` / `RepairRequestPageResponse` | content, page, size, totalElements, totalPages, first, last |
| `ErrorResponse` | status, message, path, errors |

- **IDs are never accepted in request bodies.** They come from the database and the URL, so PUT and
  PATCH cannot change a record's ID.
- **The owner can be changed** with PUT (required) or PATCH (optional), but only to a profile that
  exists; otherwise 404.
- **Create and replace DTOs are records** that trim their text in the constructor. **PATCH DTOs are
  classes** with setters, because they need to know which fields were actually sent.
- **Tags** are trimmed, duplicates are dropped, and they are returned sorted. Search compares whole
  tags case-insensitively, so `plumb` does not match `plumbing`.

## Verification results

`./mvnw test` runs 61 integration tests (all passing) over the real controllers, services and JPA:

| Test class | Covers |
|------------|--------|
| `HomeRepairServiceHubApiTests` | the sample walkthrough, CRUD on both modules, PUT/PATCH, search, owner lookups |
| `ValidationTests` | every field rule, trimming, owner ID, PATCH null / `[]` / `{}` |
| `ParameterValidationTests` | positive IDs, tag length after trimming |
| `PaginationTests` | all five paginated routes, defaults, ordering, empty and out-of-range pages, distinct counts, invalid paging |
| `ErrorHandlingTests` | the error body for 400 / 404 / 405 / 409 / 415, malformed JSON, wrong types, data unchanged after a failure |
| `UnexpectedErrorTests` | a simulated exception inside the service returns the safe 500 |

The same checks were also made against the running app with curl:

| Request | Result |
|---------|--------|
| `GET /api/listings/search?tag=plumbing` | 200, page with the Leaking kitchen tap |
| `GET /api/profiles?page=5&size=10` | 200, `content: []`, `totalElements: 1`, `first: false`, `last: true` |
| `GET /api/profiles/search?tag=nowhere` | 200, `totalPages: 0`, `first: true`, `last: true` |
| `POST /api/profiles` with `" S "`, a bad email, a short description and a blank tag | 400, errors for `name`, `email`, `description`, `tags[1]` |
| `PATCH /api/profiles/1` `{"name":null}` | 400, `{"name":"must not be null"}` |
| `PATCH /api/profiles/1` `{"tags":[]}`, then `{}` | 200, tags cleared, then nothing changed |
| `GET /api/profiles/0` | 400, `{"id":"must be greater than 0"}` |
| `GET /api/listings?page=-1&size=101` | 400, errors for `page` and `size` |
| `GET /api/profiles/abc` | 400, `{"id":"must be a whole number"}` |
| `GET /api/listings/search` (no tag) | 400, `{"tag":"is required"}` |
| `POST /api/profiles` with broken JSON | 400, `Malformed JSON request body`, `errors: {}` |
| `POST /api/listings` with `"customerId": 1.5` | 400, `{"customerId":"has a value of the wrong type"}` |
| `GET /api/listings/99`, `GET /api/listings/by-owner/99` | 404 |
| `POST /api/profiles` with `SAM@example.test` (already used) | 409 |
| `DELETE /api/profiles/1` | 405 with `Allow: PATCH, GET, PUT` |
| `POST /api/profiles` as `text/plain` | 415 |

To see `catchAll` on a running app, stop MySQL and call `GET /api/profiles`: the response is
`{"status":500,"message":"Internal server error","path":"/api/profiles","errors":{}}` and the cause
is in the server log.

## Postman

Import `postman/HomeRepairServiceHub.postman_collection.json` and run it against an empty database. It
has five folders (sample walkthrough, list/retrieve, updates, pagination, validation and errors). Each
request checks its expected status code; the first folder saves `profileId` and `listingId` for the rest.
