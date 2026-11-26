# PawCare

A veterinary clinic appointment and pet health records system.
This repository currently contains the **User Accounts and Authentication** module.

> **Verification status:** the frontend builds, and its main screens were checked in a headless browser
> against a temporary stand-in server. The Spring Boot backend and its tests have **not yet been compiled
> or run**. Follow "Verify the build" below, then update this note.

## Stack

ReactJS (Vite) → Spring Boot REST API → Firebase Cloud Firestore (Admin SDK).
The browser never connects to Firestore directly.

## Features

| Requirement | Feature |
|---|---|
| FR-001 | Pet owner registration with validation, privacy consent, unique email |
| FR-002 | Email and password login, redirect to the role's dashboard |
| FR-003 | Role-based access (Owner, Vet, Admin) in the API and the UI |
| FR-004 | Logout that revokes the session on the server |
| FR-005 | Admin creates, edits, activates and deactivates accounts |
| FR-006 | Users edit their name and mobile number and change their password |

Not included: FR-007 (temporary passwords) and the clinic features (pets, appointments, records, payments, SMS).

## Requirements

- JDK 21 (the app targets Java 17; the Firestore emulator needs a recent JDK)
- Maven 3.9 or later
- Node.js 22.12 or later

## 1. Set up the database (choose one)

**A. Local emulator (no Firebase account or key).** In a first terminal, from the project folder:

```bash
npx firebase-tools@latest emulators:start --only firestore --project demo-pawcare
```

Emulator data is erased when it stops.

**B. Real Cloud Firestore (data is kept).** Create a Firebase project, create a Firestore database,
then go to Project settings → Service accounts → Generate new private key.
Save the file **outside this repository**.

## 2. Run the backend

Set the environment variables in the terminal that runs the backend. Choose your own values.

**Windows PowerShell**

```powershell
$env:PAWCARE_JWT_SECRET = "<random text, at least 32 characters>"
$env:PAWCARE_ADMIN_EMAIL = "<admin email>"
$env:PAWCARE_ADMIN_PASSWORD = "<test password: 8+ characters, a letter and a number>"
$env:PAWCARE_ADMIN_MOBILE = "<09XXXXXXXXX>"
# Option A only:
$env:FIRESTORE_EMULATOR_HOST = "localhost:8081"
# Option B only:
$env:GOOGLE_APPLICATION_CREDENTIALS = "C:\path\outside\repo\key.json"

cd backend
mvn spring-boot:run
```

**macOS / Linux**

```bash
export PAWCARE_JWT_SECRET="<random text, at least 32 characters>"
export PAWCARE_ADMIN_EMAIL="<admin email>"
export PAWCARE_ADMIN_PASSWORD="<test password>"
export PAWCARE_ADMIN_MOBILE="<09XXXXXXXXX>"
export FIRESTORE_EMULATOR_HOST="localhost:8081"          # option A
# export GOOGLE_APPLICATION_CREDENTIALS=/path/key.json   # option B
cd backend && mvn spring-boot:run
```

The first admin is created at startup if that email is not yet registered.
No account or password is stored in the source code.

## 3. Run the frontend

```bash
cd frontend
npm ci
npm run dev
```

Open http://localhost:5173. The dev server forwards `/api` to http://localhost:8080.

## Verify the build

1. Automated tests. With the emulator **not** already running:
   ```bash
   npx firebase-tools@latest emulators:exec --only firestore --project demo-pawcare "mvn -f backend/pom.xml verify"
   ```
   `AuthFlowTest` tests the API and security over HTTP with an in-memory test double for the database.
   `FirestoreRepositoryTest` tests the Firestore code against the emulator; it is skipped without one.
   GitHub Actions runs the same command on every push (`.github/workflows/ci.yml`).
2. Manual check:
   - [ ] Register an owner. Submit an empty form and a duplicate email to see the errors.
   - [ ] In the database, the user has a BCrypt `passwordHash` (starts with `$2`), not a password.
   - [ ] A wrong password shows "Invalid email or password."
   - [ ] The owner lands on `/owner`; opening `/admin` shows "Access denied".
   - [ ] As admin, create a vet account. The vet lands on `/vet`.
   - [ ] As admin, deactivate the owner. The owner's session ends and login is refused.
   - [ ] After logout, the Back button does not reopen a protected page.

## API

| Method and path | Access |
|---|---|
| `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout` | Public |
| `GET /api/auth/me`, `PUT /api/profile`, `PUT /api/profile/password` | Any logged-in user |
| `GET /api/owner/dashboard` | Owner |
| `GET /api/vet/dashboard` | Vet |
| `GET /api/admin/dashboard`, `GET`/`POST /api/admin/users`, `PUT /api/admin/users/{userId}` | Admin |

Requests other than GET must send the header `X-Requested-With: PawCare`.

## Security design

- Passwords are hashed with BCrypt (strength 12).
- Login issues a signed token that expires in 60 minutes, kept in an `HttpOnly`, `SameSite=Strict` cookie.
- Each request reloads the user. Logout, password change, role change and deactivation raise the
  user's `tokenVersion`, so older tokens stop working. Logout therefore ends the user's sessions on all devices.
- Five failed logins within 15 minutes block that email for 15 minutes.
- Public registration always creates an Owner; any role sent by the client is ignored.
- In production, serve over HTTPS and set `PAWCARE_COOKIE_SECURE=true`.

## Known limitations

- The failed-login counter is held in memory: it resets on restart and works for one server only.
- Registration reveals whether an email is already registered, because duplicates need a clear error.
- Email addresses are not verified and there is no self-service password reset.
- Sessions are not renewed automatically; users log in again after 60 minutes.
