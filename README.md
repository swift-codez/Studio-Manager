# StudioPro

Photography studio management platform. Photographers manage clients, events, and photo galleries. Clients and guests browse and select photos via shareable links and QR codes.

![System Architecture](./system_architecture.png)

---
## Live Demo
https://pixora.pixora-ap.workers.dev

Test credentials:
Username: test
Password: testadmin

## Features

- **Phone OTP auth** — bcrypt-hashed OTPs, 60s resend cooldown, 5/hr cap, 5-attempt lock
- **Dual storage** — originals to Google Drive, compressed copies to Backblaze B2
- **Chunked upload** — 3 files/batch, parallel compression, resume-on-failure
- **Magic-byte MIME validation** — server-side file type verification, not client headers
- **Pessimistic DB locking** — prevents race conditions on concurrent upload quota checks
- **JWT + HttpOnly cookies** — short-lived access token in memory, refresh token in HttpOnly cookie
- **Real infinite scroll** — paginated API (`Page<T>`), 20 photos per request
- **Photo selection** — guests browse and finalise a selection; auto-creates a selected-photos folder
- **ZIP download** — streams selected folder as ZIP directly to browser
- **QR code generation** — shareable gallery links encoded as base64 PNG

---

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Spring Boot 4.0.2, Spring Security, Spring Data JPA |
| Auth | JWT (jjwt 0.12.6), BCrypt, HttpOnly cookies |
| Database | PostgreSQL 16 |
| Storage | Backblaze B2 (S3 SDK), Google Drive API v3 |
| Frontend | React 18, TypeScript, Vite 6, Axios |
| Containerisation | Docker, Docker Compose, Nginx |
| Testing | JUnit 5, Mockito 5 |

---

## Architecture

```
Browser / Mobile
      │
      ▼
  Nginx :3000
  ├── /           → serves React SPA (dist/)
  └── /api/*      → proxies to Spring Boot :8080
                          │
                ┌─────────┴──────────┐
                │                    │
          PostgreSQL 16        External Services
          (Docker volume)      ├── Backblaze B2
                               ├── Google Drive
```

See [`system_architecture.png`](./system_architecture.png) and [`user_flow.png`](./user_flow.png) for full diagrams.

---

## Project Structure

```
1STUDIOAPP/
├── studio-backend/        # Spring Boot API
│   ├── src/main/java/com/vcms/studio/
│   │   ├── controller/    # REST endpoints
│   │   ├── service/       # Business logic
│   │   ├── entity/        # JPA entities
│   │   ├── repository/    # Spring Data repositories
│   │   ├── security/      # JWT filter, CORS, SecurityConfig
│   │   └── dto/           # Request/response objects
│   └── .env.example
├── studio-frontend/       # React + Vite SPA
│   ├── src/
│   │   ├── pages/         # Route-level components
│   │   ├── services/      # Axios instance, image compression
│   │   └── styles/        # CSS modules
│   └── .env.example
└── docker-compose.yml
```

---

## Local Setup

### Prerequisites

- Java 21
- Maven
- Node 20+
- PostgreSQL 16

### 1. Clone

```bash
git clone <repo-url>
cd 1STUDIOAPP
```

### 2. Backend env

```bash
cp studio-backend/.env.example studio-backend/.env
```

Fill in `studio-backend/.env`:

```env
JWT_SECRET=<random 64-char hex string>
DB_URL=jdbc:postgresql://localhost:5432/studio_db
DB_USERNAME=postgres
DB_PASSWORD=your_password

GOOGLE_CLIENT_ID=<from Google Cloud Console>
GOOGLE_CLIENT_SECRET=<from Google Cloud Console>
GOOGLE_REDIRECT_URI=http://localhost:8080/api/drive/callback

B2_KEY_ID=<Backblaze key ID>
B2_APPLICATION_KEY=<Backblaze application key>
B2_ENDPOINT=https://s3.us-west-004.backblazeb2.com
B2_BUCKET_NAME=your-bucket-name
B2_BASE_URL=https://f004.backblazeb2.com/file/your-bucket-name

CORS_ALLOWED_ORIGINS=http://localhost:3000,http://localhost:5173
APP_BASE_URL=http://localhost:3000
```

### 3. Frontend env

```bash
cp studio-frontend/.env.example studio-frontend/.env
# .env already contains: VITE_API_URL=http://localhost:8080
```

### 4. Create the database

```bash
psql -U postgres -c "CREATE DATABASE studio_db;"
```

### 5. Run

```bash
# Terminal 1 — backend
cd studio-backend
./mvnw spring-boot:run

# Terminal 2 — frontend
cd studio-frontend
npm install
npm run dev
```

Open http://localhost:3000

---

## Docker

Runs the full stack (Postgres + backend + frontend) with one command. No Java, Node, or Postgres installation required.

### Setup

Create `studio-backend/.env` as above, then create a root `.env`:

```env
DB_USERNAME=postgres
DB_PASSWORD=your_password
```

### Run

```bash
docker compose up --build
```

Open http://localhost:3000

Data persists in a named Docker volume (`postgres_data`). To reset:

```bash
docker compose down -v
```

---

## API Overview

### Photographer Auth
| Method | Path | Description |
|---|---|---|
| POST | `/api/auth/photographer/signup/request-otp` | Request signup OTP |
| POST | `/api/auth/photographer/signup/verify-otp` | Verify OTP, receive signup token |
| POST | `/api/auth/photographer/signup/complete` | Set username + password |
| POST | `/api/auth/photographer/login` | Login with credentials |
| POST | `/api/auth/photographer/refresh` | Refresh access token via cookie |
| POST | `/api/auth/photographer/logout` | Invalidate refresh token |

### Guest Auth
| Method | Path | Description |
|---|---|---|
| POST | `/api/auth/guest/request-otp` | Request gallery access OTP |
| POST | `/api/auth/guest/verify-otp` | Verify OTP, receive guest token |

### Photos
| Method | Path | Description |
|---|---|---|
| POST | `/api/photos/upload` | Upload photos (multipart) |
| GET | `/api/photos/folder/{folderId}` | List all photos in folder |
| GET | `/api/photos/folder/{folderId}/paged` | Paginated photo list |
| DELETE | `/api/photos/{id}` | Delete photo |

### Events & Folders
| Method | Path | Description |
|---|---|---|
| POST | `/api/events` | Create event |
| GET | `/api/events/client/{clientId}` | List events for client |
| POST | `/api/folders` | Create folder |
| GET | `/api/folders/event/{eventId}` | List folders in event |
| GET | `/api/folders/{folderId}/download-zip` | Stream folder as ZIP |

### Public (unauthenticated)
| Method | Path | Description |
|---|---|---|
| GET | `/api/public/{token}` | Get access token info |
| GET | `/api/public/event/{token}/folders` | List public folders |
| GET | `/api/public/folder/{token}/{folderId}` | List public photos |

---

## Running Tests

```bash
cd studio-backend
./mvnw test
```

Key test classes:
- `OtpServiceTest` — OTP cooldown, hourly cap, attempt locking, expiry, consume
- `PhotoServiceTest` — upload validation, MIME checking, quota enforcement, delete behaviour
