# SkillSprint — College Aptitude

Spring Boot 3.4.0 / Java 21, SQLite, unchanged responsive frontend (maroon/red).

## Local run (Windows)

1. Set JAVA_HOME to JDK 21; make Java available in PATH.
2. Run .\mvnw.cmd package (the official Maven wrapper resolves the pinned Maven distribution).
3. Run java -jar target/college-aptitude-1.0.0.jar, or .\start.ps1.
4. Open http://localhost:8091/. If the original preview is already using 8091, choose an unused port first (PowerShell: $env:SERVER_PORT="8095"; .\start.ps1), then open http://localhost:8095/.

Default development data: data/college.sqlite (private Desktop snapshot). If Desktop is OneDrive-synced, treat the database as private and avoid running the same SQLite file simultaneously on several PCs. The source bank is src/main/resources/question-bank.json. A fresh database is seeded with 12,000 canonical questions and demonstration users only. A migrated database is authoritative: no question, score, session or practice row is overwritten. DB_PATH can point to an existing private snapshot. Do not publish SQLite databases, backups, tokens, generated JARs, or logs.

## Backend architecture

- controller/ — HTTP routing for authentication, dashboard, practice, exams, questions, and users.
- service/ — business rules, role scopes, assessment lifecycle, scoring, enrollment and reporting.
- repository/ — prepared-statement JDBC persistence for users, sessions, questions, exams, attempts and practice.
- entity/ — domain records representing the existing SQLite rows and canonical question JSON.
- dto/ — transport request types and public user response.
- mapper/ — safe response mapping, excluding password hashes and exam answer keys.
- security/ — SessionFilter, SessionService, PasswordService and RolePolicy. The existing HttpOnly SameSite cookie is deliberately retained instead of JWT. The opaque session token table, scrypt credential format, login lockouts, expiry and logout are compatible with all previous data. SessionFilter serializes API operations on the shared SQLite connection lock; the scheduled exam-expiry task uses that same lock.
- config/ — application settings, data source configuration, canonical question bank, and initialization.
- exception/ — API errors and response handling.
- util/ — JSON decoding and validation helpers.

Schema resources under db/migration/ are applied idempotently by DatabaseInitializer. V1 creates only absent tables; the original active column is added only if absent; V2 creates only the missing index. No data is deleted or re-seeded in a populated database.

## Profiles

Default dev profile uses loopback and port 8091. Configure DB_PATH, SERVER_PORT and SERVER_ADDRESS as needed. Production: SPRING_PROFILES_ACTIVE=prod (legacy NODE_ENV=production also activates production safeguards). Set a strong PRINCIPAL_PASSWORD for a newly initialized production database. The application rejects the demonstration database in production and sets Secure session cookies in production. Deploy behind HTTPS with a persistent SQLite volume and appropriate institutional security/privacy review; this is a local prototype, not a deployed official college system.

## Tests

- .\mvnw.cmd test — Java security/service/domain tests, SQLite repository tests, exam expiry/scoring, and HTTP controller integration test on independent in-memory databases.
- node --test tests/flow.test.mjs after building the JAR — full API behavior regression against an isolated temporary in-memory Spring Boot process.
- node tests/migration-smoke.mjs — tests all seven existing login hashes and prior results against a temporary copy of the local migrated database, not the live database.
- tests/ui-smoke.mjs — desktop/mobile browser flow against a separate test server (TEST_URL). Install playwright-core/Chromium or set PLAYWRIGHT_MODULE (file URL) and CHROME_EXE for an existing browser. JAVA_EXE or JAVA_HOME can select JDK for the external test harness.

## Question bank

20 topics, 11 quantitative aptitude and 9 logical reasoning, with 200 original variants per difficulty (Easy, Medium, Hard) for 12,000 active items. Existing retired and staff-created questions are preserved in migrated data. Original generated variants are informed by public placement assessment formats, not copied company exams. Educator review is recommended for high-stakes use.
## Assessment safeguards and registration

Students select practice options locally, can request a topic-specific hint, and explicitly submit each question to reveal explanations. Formal exams block practice while assigned and expose only question/options and the student's own saved selections until final submission. Submitted answer sheets show correct, selected and unanswered options. Because this development repository includes a generated practice bank with its answers, do not use the public bank unchanged for high-stakes assessments; provision a private reviewed bank of rotating assessment items.

Student signup requests are pending until a cohort-scoped mentor, department HOD or principal approves the college-issued ID. Passwords are hashed, never shown to reviewers, and users cannot self-enroll as staff. V3 adds registration requests and the camera-enabled flag without deleting historical rows.

Optional exam camera monitoring requires explicit consent, displays a local camera preview and status, and shares low-rate temporary JPEG snapshots with only the authorized assessment creator while the attempt is active. No audio, biometrics, recording, or on-disk image storage. Students may decline or stop; permission is not required for exam submission. Images expire within 12 seconds and are removed after submission/logout. Browser camera use requires localhost or HTTPS, and institutional notice, consent and review before deployment. This is a development feature, not a guarantee against cheating. The synthetic browser regression uses fake camera media only (`tests/new-features-ui.mjs`).

Visual design direction and skill credit: see DESIGN.md.