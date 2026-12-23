# Home Repair Service Hub

A Spring Boot REST API where homeowners create a customer profile and post repair requests
("listings") that local service providers can later browse and quote on.

This version covers the foundation: **customer profiles** and **repair requests**, stored in MySQL
and exposed through DTO-based REST endpoints.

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
`spring.jpa.hibernate.ddl-auto=update` never drops data, so records survive a restart.

### Run

```bash
./mvnw spring-boot:run        # API on http://localhost:8080
./mvnw test                   # 20 integration tests on in-memory H2, no MySQL needed
```

## Project structure

```
src/main/java/edu/sst/homerepairservicehub/
├── HomeRepairServiceHubApplication.java
├── controller/   CustomerProfileController, RepairRequestController
├── service/      CustomerProfileService, RepairRequestService
├── repository/   CustomerProfileRepository, RepairRequestRepository
├── entity/       CustomerProfile, RepairRequest
└── dto/          *CreateRequest, *ReplaceRequest, *PatchRequest, *Response (for both resources)
```

## Data model

| Entity            | Fields                                                                 |
|-------------------|------------------------------------------------------------------------|
| `CustomerProfile` | `id` (generated), `name`, `email` (unique), `description`, `tags` (area tags) |
| `RepairRequest`   | `id` (generated), `title`, `description`, `tags` (category tags), `owner` → `CustomerProfile` |

One profile owns many repair requests. The relationship is a JPA `@ManyToOne` from
`RepairRequest.owner`, stored as the foreign key `repair_requests.customer_id`. A request can only be
created for a profile that exists. Tags are stored with `@ElementCollection` in their own tables.

## API

### Customer profiles: `/api/profiles`

| Method | Path                          | Java method   | Success |
|--------|-------------------------------|---------------|---------|
| POST   | `/api/profiles`               | `create`      | 201     |
| GET    | `/api/profiles`               | `findAll`     | 200     |
| GET    | `/api/profiles/{id}`          | `findById`    | 200     |
| PUT    | `/api/profiles/{id}`          | `replace`     | 200     |
| PATCH  | `/api/profiles/{id}`          | `patch`       | 200     |
| GET    | `/api/profiles/search?tag=`   | `searchByTag` | 200     |

### Repair requests: `/api/listings`

| Method | Path                               | Java method     | Success |
|--------|------------------------------------|-----------------|---------|
| POST   | `/api/listings`                    | `create`        | 201     |
| GET    | `/api/listings`                    | `findAll`       | 200     |
| GET    | `/api/listings/{id}`               | `findById`      | 200     |
| PUT    | `/api/listings/{id}`               | `replace`       | 200     |
| PATCH  | `/api/listings/{id}`               | `patch`         | 200     |
| GET    | `/api/listings/search?tag=`        | `searchByTag`   | 200     |
| GET    | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | 200     |

### Errors

| Status | When |
|--------|------|
| 400 | Failed validation, malformed JSON, non-numeric ID, missing or blank `tag` |
| 404 | Profile or listing ID does not exist; `customerId` / `ownerId` refers to a missing profile |
| 409 | Contact email already used by another profile (case-insensitive) |

Errors use Spring Boot's standard error body, with the reason in `message`:

```json
{"timestamp":"…","status":404,"error":"Not Found","message":"Customer profile 999 not found","path":"/api/profiles/999"}
```

### Examples

```bash
# Create a profile -> 201
curl -X POST localhost:8080/api/profiles -H 'Content-Type: application/json' \
  -d '{"name":"Sam Patel","email":"sam@example.test","description":"Customer in North District","tags":["north-district"]}'
# {"id":1,"name":"Sam Patel","email":"sam@example.test","description":"Customer in North District","tags":["north-district"]}

# Create a listing owned by that profile -> 201
curl -X POST localhost:8080/api/listings -H 'Content-Type: application/json' \
  -d '{"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","tags":["plumbing"],"customerId":1}'
# {"id":1,"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","tags":["plumbing"],"customerId":1}

# Search by tag (whole tag, any case) -> 200
curl 'localhost:8080/api/profiles/search?tag=North-District'
curl 'localhost:8080/api/listings/search?tag=plumbing'

# Listings through their owner -> 200
curl localhost:8080/api/listings/by-owner/1

# Replace (PUT: full editable state) -> 200
curl -X PUT localhost:8080/api/listings/1 -H 'Content-Type: application/json' \
  -d '{"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base when turned on","tags":["plumbing","kitchen"]}'

# Patch (only the fields you send) -> 200
curl -X PATCH localhost:8080/api/profiles/1 -H 'Content-Type: application/json' \
  -d '{"description":"Customer in North District, near the park"}'
```

## DTO decisions

Controllers accept request DTOs and return response DTOs; entities never leave the service layer.
All DTOs are Java records in `edu.sst.homerepairservicehub.dto`.

| DTO | Fields | Rules |
|-----|--------|-------|
| `CustomerProfileCreateRequest`  | name, email, description, tags | all required; email must be well-formed |
| `CustomerProfileReplaceRequest` | name, email, description, tags | all required (PUT sends the full editable state) |
| `CustomerProfilePatchRequest`   | name, email, description, tags | all optional |
| `CustomerProfileResponse`       | id, name, email, description, tags | |
| `RepairRequestCreateRequest`    | title, description, tags, customerId | all required; customerId must exist |
| `RepairRequestReplaceRequest`   | title, description, tags | all required |
| `RepairRequestPatchRequest`     | title, description, tags | all optional |
| `RepairRequestResponse`         | id, title, description, tags, customerId | |

- **IDs are never accepted in request bodies.** They come from the database and from the URL, so a
  PUT or PATCH cannot change a record's ID.
- **The owner is set once, at creation.** A repair request always stays with the customer who posted
  it, so `customerId` is only in the create DTO. The response exposes it as `customerId` instead of
  the whole owner entity.
- **Explicit `null` in PATCH means "leave unchanged".** A field that is missing and a field sent as
  `null` are treated the same way. Every field is required on the entity, so `null` can never clear a
  value. A field that *is* sent must still be valid: `{"name": "  "}` is a 400.
- **Tags** are a list of non-blank strings (max 50 chars each). They are trimmed, duplicates are
  dropped, and they are returned sorted. An empty list is allowed. Search compares whole tags
  case-insensitively, so `plumb` does not match `plumbing`.
- **Email uniqueness** is checked case-insensitively (`findByEmailIgnoreCase`) before saving, and a
  database unique constraint covers two requests that race past the check. Both return 409. A profile
  may re-send its own email in a PUT.

## Repository queries

| Repository | Method | How |
|------------|--------|-----|
| `CustomerProfileRepository` | `findByEmailIgnoreCase` | derived query |
| `CustomerProfileRepository` | `findDistinctByTag`     | JPQL: `join p.tags t where lower(t) = lower(:tag)` with `distinct` |
| `RepairRequestRepository`   | `findDistinctByTag`     | JPQL: same pattern on `r.tags` |
| `RepairRequestRepository`   | `findByOwner_Id`        | derived query on the `owner` relationship |

The custom queries use bound parameters (`:tag`). Owner lookups check that the profile exists first,
so an unknown owner is a 404 while a known owner with no listings is `[]`.

## Verification results

Checked by running the API and calling every endpoint (results below). The same checks are automated in
`HomeRepairServiceHubApiTests` (`./mvnw test`: 20 tests, all passing).

| Check | Request | Result |
|-------|---------|--------|
| Create profile | `POST /api/profiles` Sam Patel | 201, `id: 1` |
| Create listing under profile | `POST /api/listings` Leaking kitchen tap, `customerId: 1` | 201, `customerId: 1` |
| List | `GET /api/profiles`, `GET /api/listings` | 200, arrays of DTOs |
| Retrieve | `GET /api/profiles/1`, `GET /api/listings/1` | 200, DTO fields only |
| Find by tag | `?tag=north-district`, `?tag=plumbing` | 200, one match each |
| Listing through owner | `GET /api/listings/by-owner/1` | 200, Leaking kitchen tap |
| Mixed-case search | `?tag=NORTH-District`, `?tag=Plumbing` | 200, one match each |
| No results | `GET /api/listings/search?tag=roofing` | 200, `[]` |
| Replace | `PUT /api/listings/1` | 200, all fields replaced, same ID and owner |
| Patch one field | `PATCH /api/profiles/1` `{"description": …}` | 200, name/email/tags unchanged |
| Patch explicit null | `PATCH /api/profiles/1` `{"name": null}` | 200, name unchanged |
| Invalid input | `POST /api/profiles` blank name + bad email | 400, field errors listed |
| Missing record | `GET /api/profiles/999`, `GET /api/listings/999` | 404 |
| Duplicate email | `POST /api/profiles` `SAM@example.test` | 409 |
| Existing owner, no listings | `GET /api/listings/by-owner/2` | 200, `[]` |
| Unknown owner | `GET /api/listings/by-owner/999` | 404 |
| Listing for unknown owner | `POST /api/listings` `customerId: 999` | 404 |
| Survives restart | stop app, start again, `GET /api/profiles` | both profiles and the patched listing still returned |

## Postman

Import `postman/HomeRepairServiceHub.postman_collection.json` and run it against an empty database. It
has 24 requests in four folders (sample walkthrough, list/retrieve, updates, lookups and errors). Each
request checks its expected status code, and the first folder saves `profileId` and `listingId` for the
rest.
