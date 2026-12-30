# QuizMaster (multi-organization edition)

A quiz platform where many colleges, schools, companies or institutes each run their own private quiz space.

- **Backend:** Java 21, Spring Boot, Spring Security with JWT + refresh tokens, JPA, PostgreSQL (`quizapp/`)
- **Frontend:** React 19, Vite, React Router (`frontend/`)

## Who can do what

Five roles. A person has **one role** (it belongs to the account) but can be a **member of several organizations or groups** and switches between them in the sidebar ("Working in").

| Role | Is | Can |
|---|---|---|
| `SUPER_ADMIN` | the platform | approve/reject organization registrations, download their documents, suspend / activate / deactivate organizations and groups, manage owners and tutors, see platform activity |
| `ADMIN` = **Organization owner** | owner / principal of a college, school, company or coaching institute (verified by the Super Admin) | edit the organization, add or **remove** teachers and students, review **join requests** (with the teacher's profile and certificates) and notifications, run **recruitment** (job postings), create courses, grant teacher permissions, create/edit/delete any quiz, see all results and the activity log |
| `TEACHER` | a person who teaches | keep a **profile with certificates**; join existing organizations (request by Organization ID, or apply to a job posting); inside an organization only what the owner granted. **Teachers can never create an organization.** |
| `TUTOR` = **Private tutor** | a person teaching on their own | creates **learning groups** at once, without verification. Students join with the group's invite code. Does everything inside the group (students, courses, questions, quizzes, results). Groups are not official organizations and are never listed publicly. |
| `STUDENT` | a learner | join organizations / groups (code), take quizzes of their courses, see own results |

Teacher permissions (set by the owner **per organization**):

| Permission | Allows |
|---|---|
| `CREATE_QUIZ` | create quizzes (for own courses) and edit own / own-course quizzes |
| `MANAGE_QUESTIONS` | open the question bank, add questions, edit or delete **own** questions |
| `DELETE_QUIZ` | delete own / own-course quizzes |
| `VIEW_RESULTS` | see results of quizzes they created or that belong to their courses |

Every rule is enforced in the backend (`@PreAuthorize` and workspace-scoped queries). Hiding a menu item in the frontend is only for convenience. Data of one organization is never returned to another: a lookup of another organization's id answers "not found". Students never receive the correct answers.

### How the workspace model works

- `memberships (user_id, organization_id, active)` says who belongs where; teacher permissions live in `membership_permissions`.
- The login token carries **one active workspace**. `POST /Auth/switch-workspace` issues a new token for another one. All existing data rules ("everything is filtered by the organization id of the token") are unchanged.
- A teacher/student with no workspace yet (or removed from the last one) can still log in: they see their profile, jobs and requests, but no quizzes.
- Removing a member deletes only the membership and the course links. The person's account, their quizzes and results stay. Deactivating a member is also per organization.
- An owner may reset a password / edit the name of an account only if **that owner created it**. People who registered themselves keep control of their own account.

## Join requests, notifications and recruitment

1. **Teacher joins** - the teacher fills in the profile and uploads at least one certificate (PDF/PNG/JPG, up to 5 MB, max 10 files), then sends a request with the Organization ID. Limits: one waiting request per organization, at most 10 waiting at once, 14 days wait after a rejection.
2. The owner gets a **notification** (bell/badge) and opens **Requests**: profile, message, certificates (downloaded, never shown inline; every opening is logged). **Accept** makes the teacher a member with default permissions; **Decline** can carry a reason. The applicant is notified either way.
3. **Recruitment** (institution owners only): a switch on the **Recruitment** page. When ON, the organization and its open postings are visible to teachers under **Find jobs**. Teachers apply (this creates a join request linked to the posting). The owner accepts the wanted teachers, then **closes the position and declines the remaining applicants** in one step. Turning recruitment OFF hides the organization at once; applications already received stay reviewable.
4. **Students** join an institution by Organization ID (owner approves) or a group by its code (instantly, or after the tutor's approval if the tutor turned auto-approve off).
5. Owners can **remove** teachers/students at any time (Teachers / Students pages).

## How a new organization joins

1. The owner opens **Sign up → Organization owner** and fills in the details, the administrator's name and designation, a login, and uploads documents (ID proof and authorization letter are required; PDF/PNG/JPG, up to 5 MB each).
2. The request is stored as `PENDING`. The administrator **cannot log in yet** (the login page explains the status).
3. The Super Admin opens the request, downloads and reads the documents, compares them with official records, then **approves** (an organization ID like `ORG-1A2B3C4D` is generated and the administrator account is activated) or **rejects** with a reason.
4. After approval the owner logs in and adds teachers and students, or lets them join through requests. Teachers and students sign up themselves, but only the owner of an institution can create the institution.

**About verification.** Uploading an ID does not verify anybody, and the app does not pretend it does. Documents are stored in a private folder (`STORAGE_DIR`, default `quizapp/uploads/`), outside anything the web server serves, with random file names. Only the Super Admin can download them, every download is written to the activity log, and files are type-checked (PDF/PNG/JPG, by content, not only by name). The review is done by a person. Verification goes through the `OrganizationVerificationProvider` interface; the shipped `ManualReviewVerificationProvider` just records "manual review". To connect an official database or an external service later, add another class implementing that interface and mark it `@Primary`.

## Requirements

- Java 21 (JDK)
- Node.js 20 or newer
- PostgreSQL 14 or newer

## 1. Database

Create an empty database (tables are created automatically when the backend starts):

```sql
CREATE DATABASE questiondb;
```

`database/schema.sql` is only a reference of the tables.

### Upgrading an existing database

Just start the new backend on your existing database. A start-up step (`LegacyDataMigrator`) is safe to run repeatedly and:

- removes the old `users.role` CHECK constraint (it only allowed ADMIN/TEACHER/STUDENT, so a SUPER_ADMIN could not be saved),
- creates one **"Default Organization"** (`ORG-DEFAULT`, already active) and moves every existing user, question, quiz and result into it,
- gives existing teachers all four permissions so nothing they could do stops working,
- sets the new `active` flags.

Existing `ADMIN` users become owners of that default organization.

**Round 3 change (memberships).** The one-time conversion also turns every old `users.organization_id` link into a row in `memberships`, copies the old per-user teacher permissions to `membership_permissions`, and then **drops the `users.organization_id` column** (it is replaced by memberships, so this runs only once). **Make a backup first** (`pg_dump questiondb > backup.sql`). Everyone keeps their organization and permissions; nothing needs to be re-created.

## 2. Backend

```bash
cd quizapp
cp .env.example .env        # Windows: copy .env.example .env
```

Open `quizapp/.env` and set:

| Variable | Meaning |
|---|---|
| `DB_PASSWORD` | your PostgreSQL password |
| `JWT_SECRET` | **required**, random Base64 string (`openssl rand -base64 48`) |
| `SUPER_ADMIN_USERNAME`, `SUPER_ADMIN_PASSWORD`, `SUPER_ADMIN_EMAIL` | the platform administrator, created on first start if none exists (password: 8+ characters) |
| `JWT_EXPIRATION` | access token life in ms, default 900000 (15 minutes) |
| `JWT_REFRESH_EXPIRATION` | refresh token life in ms, default 604800000 (7 days) |
| `STORAGE_DIR` | where verification documents are stored, default `uploads` |
| `DB_URL`, `DB_USERNAME` | only if different from `jdbc:postgresql://localhost:5432/questiondb` and `postgres` |
| `CORS_ALLOWED_ORIGINS` | frontend address, default `http://localhost:5173` |

Start from inside the `quizapp` folder:

```bash
./mvnw spring-boot:run      # Windows: mvnw.cmd spring-boot:run
```

API: http://localhost:8080. Real environment variables also work. In IntelliJ set the working directory to `quizapp`, or define the variables in the run configuration.

## 3. Frontend

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. If the backend is not on `http://localhost:8080`, copy `frontend/.env.example` to `frontend/.env` and set `VITE_API_URL`.

## First use

1. Log in as the Super Admin (the username/password from `.env`).
2. In another window sign up as **Organization owner** and approve it as Super Admin (**Organizations → Review → Approve**).
3. Log in as the new administrator. Add teachers (**Teachers**) and students (**Students**), then create a **Course** and assign them.
4. Log in as the teacher: add questions (**Question bank**), then **Quizzes → Create quiz** and pick the course.
5. Log in as the student: **Quizzes → Start quiz**, submit, and see the score under **My results**.

## Security notes

- Passwords: BCrypt. Access tokens: signed JWT, 15 minutes. Refresh tokens: random, stored only as SHA-256 hashes, rotated on every use; if an already-used one is presented again it is treated as stolen and all sessions of that user end (so two browser tabs refreshing at the exact same moment can, rarely, log the user out; they just log in again).
- The server re-reads the user on every request, so deactivating a user or suspending an organization takes effect immediately.
- Expired, invalid and missing tokens get a JSON `401` with a `code` (`TOKEN_EXPIRED`, `TOKEN_INVALID`, `UNAUTHENTICATED`); the frontend renews silently on `TOKEN_EXPIRED`.
- Every important action is written to `audit_logs`.
- Public sign-ups (`/Auth/register-*`) and `/Auth/login` have a simple in-memory **rate limit per IP** (`RATE_LIMIT_REGISTER_PER_HOUR`, default 10; `RATE_LIMIT_LOGIN_PER_5_MIN`, default 30; 0 turns one off). Email verification is **not** built: self-registered accounts are not proven to own their email address.
- **For production, also do:** serve over HTTPS; add a CAPTCHA and email verification in front of public sign-up (behind a reverse proxy, forward the real client IP, otherwise everybody shares one rate limit); the frontend keeps tokens in `localStorage` (simple, but readable by any script on the page; an httpOnly-cookie design is stronger); back up `STORAGE_DIR` together with the database; use a dedicated database user.
- Usernames are unique across the whole platform. Accounts are never deleted, only deactivated or removed from an organization, so results stay intact.

## API overview

| Area | Endpoints |
|---|---|
| Auth (public) | `POST /Auth/login`, `/Auth/refresh`, `/Auth/logout`, `/Auth/register-organization` (multipart), `/Auth/register-teacher`, `/Auth/register-student`, `/Auth/register-tutor` |
| Auth (logged in) | `GET /Auth/me`, `POST /Auth/change-password`, `POST /Auth/switch-workspace` |
| Teacher | `GET/PUT /Profile`, `POST /Profile/documents` (multipart), `DELETE /Profile/documents/{id}`, `GET /Profile/documents/{id}/download`, `GET /Jobs?search=` |
| Teacher / student | `POST /Requests` (`code` or `jobPostingId`), `GET /Requests/mine`, `DELETE /Requests/{id}` (withdraw) |
| Notifications | `GET /Notifications`, `/Notifications/unread-count`, `POST /Notifications/{id}/read`, `/Notifications/read-all` |
| Owner extras | `GET /Admin/requests?status=&role=`, `/Admin/requests/pending-count`, `POST /Admin/requests/{id}/accept|reject`, `GET /Admin/teachers/{userId}/profile`, `…/documents/{docId}`, `DELETE /Admin/users/{id}` (remove member), recruitment (ADMIN only): `GET/PUT /Admin/recruitment`, `GET/POST /Admin/postings`, `PUT …/{id}`, `POST …/{id}/close|reopen` |
| Groups (TUTOR) | `GET/POST /Groups`, `PUT /Groups/{id}`, `POST /Groups/{id}/regenerate-code` |
| Super Admin | `/SuperAdmin/stats`, `/organizations` (+`?status=&kind=INSTITUTION|GROUP`), `/organizations/{id}`, `POST …/{id}/approve|reject|suspend|deactivate|activate`, `GET …/{id}/documents/{docId}`, `/admins`, `PATCH /admins/{id}/status`, `POST /admins/{id}/reset-password`, `/audit-logs` |
| Admin | `/Admin/stats`, `GET/PUT /Admin/organization`, `GET/POST /Admin/users`, `PUT /Admin/users/{id}`, `PATCH /Admin/users/{id}/status`, `/Admin/audit-logs` |
| Courses | `GET /Courses` (role-specific), `POST`, `PUT /{id}`, `DELETE /{id}` (admin) |
| Questions | `GET /Questions/allQuestions`, `/categories`, `/category/{c}`, `POST /addQuestions`, `PUT /update/{id}`, `DELETE /delete/{id}` |
| Quizzes | `GET /Quiz/all`, `POST /Quiz/create`, `PUT /Quiz/update/{id}`, `DELETE /Quiz/delete/{id}`, `GET /Quiz/get/{id}` and `POST /Quiz/submit/{id}` (students), `GET /Quiz/attempts/me` (students), `GET /Quiz/attempts` (results) |

Compared with the first version: the old `POST /Auth/register` is gone; teachers, students and tutors now use the dedicated `register-*` endpoints above (rate-limited), and nobody can register as an organization owner without Super Admin approval; `GET /Questions/categories` now returns `[{category, count}]`; `POST /Quiz/create` accepts an optional `courseId`.

## Project structure

```
quizapp/    Spring Boot backend (controller, service, dao, model, dto, security, bootstrap, config, exception)
frontend/   React frontend (pages, components, context, api)
database/   schema.sql (reference)
```

## Production build

```bash
cd quizapp && ./mvnw clean package          # jar in quizapp/target/
cd frontend && npm run build                 # static files in frontend/dist/
```

Serve `frontend/dist/` with any static host that falls back to `index.html` for unknown paths. Set `VITE_API_URL` before building and `CORS_ALLOWED_ORIGINS` on the backend.

## Troubleshooting

- **`Could not resolve placeholder 'JWT_SECRET'`**: `.env` not found or without `JWT_SECRET`. Check `quizapp/.env` exists (not only `.env.example`), is named exactly `.env`, and has a `JWT_SECRET=...` line. In IntelliJ you can use Run > Edit Configurations > Environment variables.
- **"No Super Administrator exists" warning in the log**: set `SUPER_ADMIN_USERNAME` and `SUPER_ADMIN_PASSWORD` in `.env` and restart.
- **`password authentication failed`**: check `DB_PASSWORD`/`DB_USERNAME`.
- **"Cannot reach the server"**: backend not running, or `VITE_API_URL` wrong. **CORS error**: add your frontend address to `CORS_ALLOWED_ORIGINS`.
- **Upload fails with 413**: a file is over 5 MB.
- **Organization admin cannot log in**: the login page shows why (pending, rejected, suspended, deactivated).
- `QuizappApplicationTests` starts the whole application, so it needs the database and `JWT_SECRET`.
