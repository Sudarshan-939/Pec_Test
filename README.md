# PEC Test

**College aptitude, logical reasoning and assessment platform**

PEC Test is a responsive web application for B.Tech placement preparation and college-managed assessments. Students practise original company-placement-style questions, take assigned timed exams, and review their performance. Faculty manage assessments and monitor results within their authorized scope.

**Live application:** [PEC Test Portal](https://pec-test-portal.vercel.app/)

> Development preview. PEC Test is not an official college service; institutional approval, privacy review and load testing are recommended before real classroom use.

## Key features

- 12,000 active original placement-style questions across 20 topics: 11 quantitative aptitude and 9 logical reasoning.
- Easy, Medium and Hard difficulty levels, with 200 questions per topic per level.
- Practice hints, explicit per-question submission, and explanations after submission.
- Timed assigned exams with automatic scoring, final answer sheets and performance reports.
- Four role-based dashboards: Student, Mentor, HOD and Principal.
- New student registration with authorized staff approval.
- Principal-managed account enrollment and password reset, including secure Principal self-service password changes.
- Optional experimental camera observation. Hosted mode is review-only; see the [assessment safeguards](backend/README.md#experimental-local-visual-assessment-safeguards).
- Responsive maroon-and-red interface for desktop and mobile.

## User roles

| Role | Responsibilities |
|---|---|
| Student | Practise aptitude and reasoning, take assigned exams, view results. |
| Mentor | Create assessments, manage questions, review assigned student progress and registrations. |
| HOD | View department-scoped exam reports, manage questions and assessments within scope. |
| Principal | View college-wide reports, enroll and manage accounts, reset passwords, review registrations. |

## Technology stack

| Layer | Technology |
|---|---|
| Frontend | HTML, CSS, JavaScript |
| Backend | Java 21, Spring Boot 3.4, JDBC |
| Build | Maven Wrapper |
| Database | SQLite for local development; PostgreSQL (Neon) for hosted deployment |
| Authentication | Server-side sessions, scrypt password hashing, role-based access control |
| Deployment | Single Vercel Spring Boot container |
| Testing | JUnit, Node.js API regression tests, Chromium browser checks, isolated PostgreSQL tests |

## Project structure

```text
Pec_Test/
├── README.md
├── frontend/
│   ├── public/         # HTML, CSS, JS, bundled vision assets
│   ├── DESIGN.md       # UI design notes
│   └── README.md
└── backend/
    ├── pom.xml
    ├── mvnw / mvnw.cmd
    ├── src/
    │   ├── main/
    │   │   ├── java/   # Controller, service, repository, DTO, entity,
    │   │   │           # config, security, mapper, exception and utilities
    │   │   └── resources/  # Configuration, migrations, question bank
    │   └── test/       # Java tests
    ├── tests/         # API, database and browser tests
    ├── deploy/        # Verified frontend asset manifest
    ├── Dockerfile.vercel
    ├── vercel.json
    └── README.md
```

Spring Boot packages the client from `frontend/public/` and serves the frontend and APIs from the same origin. No separate frontend server is required.

## Run locally (Windows)

Prerequisites: JDK 21, Git and internet access for Maven dependency resolution.

```powershell
git clone https://github.com/Sudarshan-939/Pec_Test.git
cd Pec_Test\backend
.\mvnw.cmd package
java -jar target/college-aptitude-1.0.0.jar
```

Open [http://localhost:8091/](http://localhost:8091/).

A fresh development database is created locally and populated with practice questions and demonstration users. Configure a private `LOCAL_DEMO_PASSWORD` before first launch or save the generated local credential privately. Existing databases are not overwritten. Hosted accounts are not initialized with public demonstration passwords.

## Testing

From `backend/`:

```powershell
.\mvnw.cmd test
.\mvnw.cmd package
node --test tests/flow.test.mjs
```

See the [backend guide](backend/README.md#tests) for browser, migration and isolated PostgreSQL integration checks.

## Deployment and security

- The existing Vercel project uses `backend/` as its project root. The container imports the pinned, checksum-verified frontend revision; see the backend deployment instructions when changing frontend assets.
- Database credentials and private student records must never be committed to GitHub. Configure secrets through protected environment variables.
- Principal password changes require current Principal password confirmation and invalidate affected sessions. Account forms support passwords of 5–100 characters; choose strong, unique passwords, especially for staff.
- Hosted camera observations are optional, on-device and review-only. Camera pixels are not sent to the hosted server. Physical webcam accuracy and real-world assessment readiness have not been established.
- The public practice bank is not suitable as an unchanged high-stakes examination bank. Use a separately reviewed, private assessment bank.

## Documentation

- [Frontend guide](frontend/README.md)
- [Backend setup, architecture, testing and deployment](backend/README.md)
- [UI design notes](frontend/DESIGN.md)
