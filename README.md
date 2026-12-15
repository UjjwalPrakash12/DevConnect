# DevConnect API (Lab 01)

- **Group:** Group B (Batch B)
- **Starter Repository:** `ayushsharmasst/DevConnectGroupB`
- **Stack:** Java 17, Spring Boot 4.1.2, Spring Web MVC, Spring Data JPA, PostgreSQL

## Database & Local Setup

1. Create a PostgreSQL database and user locally (do not commit credentials):
   ```sql
   CREATE DATABASE devconnectB;
   CREATE USER devconnect_b WITH PASSWORD 'your_local_password';
   GRANT ALL PRIVILEGES ON DATABASE devconnectB TO devconnect_b;
   ```
2. Export environment variables (or create a gitignored `src/main/resources/application-local.properties`):
   ```bash
   export DB_URL=jdbc:postgresql://localhost:5432/devconnectB
   export DB_USERNAME=devconnect_b
   export DB_PASSWORD=your_local_password
   ```
3. Run the application:
   ```bash
   ./mvnw spring-boot:run
   ```
   On an empty database, `SkillDataSeeder` seeds initial skills (`Java`, `Spring Boot`, `PostgreSQL`, `React`, `Python`, `Docker`) with IDs `1` through `6`.

## Endpoints

### Developer Endpoints (`/api/v1/developers`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/developers` | Create a new developer | `201`, `400`, `404` (unknown skillId), `409` (duplicate) |
| `GET` | `/api/v1/developers` | List all developers | `200`, `204` (empty) |
| `GET` | `/api/v1/developers/{id}` | Get developer by ID | `200`, `404` |
| `PUT` | `/api/v1/developers/{id}` | Full update of developer | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of developer | `200`, `400`, `404`, `409` |
| `GET` | `/api/v1/developers/search?skill=...` | Search developers by skill name (case-insensitive) | `200`, `204` (no match), `400` |
| `GET` | `/api/v1/developers/{id}/projects` | List projects owned by or including a developer | `200`, `204` (none), `404` (unknown developer) |

### Project Endpoints (`/api/v1/projects`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/projects` | Create a new project | `201`, `400`, `404` (unknown owner/member/skill), `409` (duplicate) |
| `GET` | `/api/v1/projects` | List all projects | `200`, `204` (empty) |
| `GET` | `/api/v1/projects/{id}` | Get project by ID | `200`, `404` |
| `PUT` | `/api/v1/projects/{id}` | Full update of project | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/projects/{id}` | Partial update of project | `200`, `400`, `404`, `409` |
| `GET` | `/api/v1/projects/search?skill=...` | Search projects by skill name (case-insensitive) | `200`, `204` (no match), `400` |
| `GET` | `/api/v1/projects/developer/{developerId}` | List projects associated with a developer (owner or member) | `200`, `204` (none), `404` (unknown developer) |

## DTO Contracts & Update Semantics

### Developer DTOs
- **`CreateDeveloperRequestDTO` / `UpdateDeveloperRequestDTO`:** `name`, `email`, `phoneNumber`, `bio`, `yearsOfExperience` (required); `city`, `gitHubUrl`, `linkedInUrl`, `skillIds` (`List<Long>`, optional). On `PUT`, omitting or passing `null` for optional fields (`city`, `gitHubUrl`, `linkedInUrl`, `skillIds`) clears them.
- **`PatchDeveloperRequestDTO`:** All fields are optional. Omitted fields and explicit `null` values are ignored so existing values stay unchanged. Passing a non-null list for `skillIds` replaces the skill list (and `[]` clears it).
- **`DeveloperResponseDTO`:** `id`, `name`, `email`, `bio`, `city`, `yearsOfExperience`, `githubUrl`, `linkedinUrl`, `skills` (`List<String>`), `createdAt`, `updatedAt`. `id` and `createdAt` are server-managed and preserved across updates.

### Project DTOs
- **`CreateProjectRequestDTO`:** `title`, `description`, `ownerId` (required); `status` (optional, defaults to `OPEN`), `skillIds` (`List<Long>`), `members` (`List<{ developerId, role }>` where `role` defaults to `CONTRIBUTOR`).
- **`UpdateProjectRequestDTO`:** `title`, `description`, `status`, `ownerId` (required); `skillIds`, `members` (replaces existing relationships; `null` or `[]` clears them).
- **`PatchProjectRequestDTO`:** All fields optional. Omitted fields and explicit `null` values stay unchanged; non-null `skillIds` or `members` replaces that relationship (`[]` clears it).
- **`ProjectResponseDTO`:** `id`, `title`, `description`, `status`, `owner` (`DeveloperSummaryDTO`: `id`, `name`, `email`, `githubUrl`), `skills` (`List<String>`), `members` (`List<ProjectMemberSummaryDTO>`: `developerId`, `developerName`, `role`, `joinedAt`), `createdAt`, `updatedAt`.

## Verification

- Verified end-to-end flows with `./mvnw test` (`DevConnectApiTests` via Spring `MockMvc` + JPA):
  - Developer create, retrieve by ID, list, `PUT` full replacement, `PATCH` partial update (untouched fields and explicit `null` values remain unchanged), case-insensitive skill search (matching and non-matching), unknown ID (`404`), unknown `skillId` (`404`), and duplicate email/phone (`409`).
  - Project create with owner, skills, and members; retrieve by ID; list; `PUT` and `PATCH` updates; skill search (matching and non-matching); projects by developer ID (both owned and member projects without duplicates); unknown owner/developer ID (`404`); and duplicate project title / duplicate member (`409`).
- A Postman collection is included in `DevConnect.postman_collection.json` covering all endpoints and error cases.
