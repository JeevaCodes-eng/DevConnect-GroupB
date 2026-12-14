# DevConnect — Spring Boot Lab 01 (Group B)

Based on the [Group B starter](https://github.com/ayushsharmasst/DevConnectGroupB). Both Developer and Project modules use the starter's JPA entities, repositories, service interfaces/implementations and REST controllers. Request/response DTOs keep persistence entities out of the HTTP API.

## Setup

Requires JDK 17 or a compatible newer JDK, and internet access for Maven's first dependency download. The Maven wrapper is included. On Windows, from the project directory:

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

On Linux/macOS use `./mvnw`. The server runs at `http://localhost:8080`. `GET /health` checks that it is running.

### Local database

The default is an embedded, **file-backed H2 SQL database**, at `devconnect-data/devconnectB.mv.db`. It needs no separate database installation and uses Hibernate/JPA persistence; `ddl-auto=update` preserves records on restart. Database files are excluded from Git.

The original PostgreSQL database is also supported through the `postgres` profile. Create a PostgreSQL database named `devconnectB` and a local user with privileges on it. Then set your own credentials in the terminal (never commit them):

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/devconnectB'
$env:DB_USER = 'your_database_user'
$env:DB_PASSWORD = Read-Host 'Database password'
$env:SPRING_PROFILES_ACTIVE = 'postgres'
.\mvnw.cmd spring-boot:run
```

## Endpoints

All API paths below are relative to `http://localhost:8080/api/v1`.

| Method | Path | Success | Description |
|---|---|---|---|
| POST | /developers | 201 | Create developer |
| GET | /developers | 200 | List developers |
| GET | /developers/{id} | 200 | Get developer |
| PUT | /developers/{id} | 200 | Replace writable fields |
| PATCH | /developers/{id} | 200 | Update supplied fields |
| GET | /developers/search?skill=Java | 200 | Search developer skills |
| POST | /projects | 201 | Create project |
| GET | /projects | 200 | List projects |
| GET | /projects/{id} | 200 | Get project |
| PUT | /projects/{id} | 200 | Replace writable fields |
| PATCH | /projects/{id} | 200 | Update supplied fields |
| GET | /projects/search?skill=Java | 200 | Search owner/member skills |
| GET | /projects/developer/{id} | 200 | Projects owned by or including developer |

`/projects/by-developer/{id}` is an alias. List and search responses are arrays (empty results are `[]`). Unknown record or related record IDs return 404; invalid input returns 400; duplicate unique developer fields or duplicate/invalid owner membership conflicts return 409.

## Developer DTO contract

Example create or full update:

```json
{
  "name": "Demo Developer",
  "email": "demo@example.com",
  "phoneNumber": "9876543210",
  "bio": "Backend developer",
  "city": "Bengaluru",
  "yearsOfExperience": 2,
  "gitHubUrl": "demo-github",
  "linkedInUrl": "https://www.linkedin.com/in/demo",
  "skills": ["Java", "Spring Boot"]
}
```

Required: `name`, `email`, `phoneNumber`, `bio`, `yearsOfExperience` (0–60). `city`, `gitHubUrl`, `linkedInUrl` and skills are optional. `skills` is a list of names: existing skill names are looked up case-insensitively, and new names are saved as `Skill` entities with category `General`. Alternatively supply `skillIds` (array of existing numeric IDs), not both fields. Unknown skill IDs return 404. IDs are resolved by the repository and repeated skills are deduplicated. Email and phone, and non-null GitHub/LinkedIn values, must be unique. Email is normalized to lowercase.

Response: `id`, `name`, `email`, `phoneNumber`, `bio`, `city`, `yearsOfExperience`, `githubUrl`, `linkedinUrl`, `skills` (sorted names), `skillIds` (matching IDs), `createdAt`, `updatedAt`. URL capitalization preserves the starter's request/response conventions. No nested entity graph.

## Project DTO contract

```json
{
  "title": "DevConnect API",
  "description": "Backend project",
  "status": "OPEN",
  "ownerId": 1,
  "members": [{"developerId": 2, "role": "CONTRIBUTOR"}]
}
```

`title`, `description` and `ownerId` are required for create and PUT. Create defaults status to `OPEN`; PUT requires status. Valid statuses: `OPEN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`. `members` is optional; each member references an existing developer and may have role `ADMIN`, `MENTOR` or `CONTRIBUTOR` (default). The owner is represented separately by `ownerId`, cannot also appear in the member list and cannot be assigned again as `OWNER`. Repeated members return 409. Membership updates preserve existing membership records where possible and remove omitted members when replacing the list.

Response: `id`, `title`, `description`, `status`, `ownerId`, `members` (each `developerId`, `role`, `joinedAt`), `createdAt`, `updatedAt`. IDs and timestamps are server-controlled. The Group B Project entity has no direct skill collection, so skill search joins the owner and enrolled members to their `Skill` records. JPQL uses `distinct` and bound parameters to prevent duplicate results.

## PUT versus PATCH

PUT replaces all writable fields, requires mandatory values, clears omitted optional fields, and replaces omitted skill/member lists with empty lists. PATCH updates only non-null values. Explicit JSON null is deliberately treated like omission; use an empty list to clear skills/members or an empty string to clear optional text fields. Changing the owner to an existing member requires supplying a revised member list. IDs and creation timestamps are preserved; update timestamps are maintained by the service/entity lifecycle.

## Verification

Import `DevConnect-GroupB.postman_collection.json` into Postman and run its requests in order. The collection saves generated IDs in collection variables. Alternatively, with the server running, open a second PowerShell terminal and run:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\verify-api.ps1
```

The script checks both modules' create/list/get/PUT/PATCH endpoints, matching and nonmatching skill searches, owner/member project lookups, missing IDs, duplicate conflicts, membership removal, DTO fields and preserved fields. It uses unique test data on each execution. Stop the server with Ctrl+C and start it again, then verify persistence:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\verify-api.ps1 -CheckPersistence
```

**Verification status:** Successfully compiled and executed locally on Windows using Java 26 and the Maven wrapper. All 48 API checks and 4 restart persistence checks passed. All 13 required endpoints were verified using the file-backed H2 database. The optional PostgreSQL profile was not runtime-tested. No known incomplete required API operations.
