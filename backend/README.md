# PEC Test — College Aptitude

Repository layout: `frontend/public/` holds the client application and its vision assets; `backend/` holds Spring Boot source, Maven, tests, configuration and deployment files. Run all backend commands below from `backend/` (Windows: `cd backend`). Keep local databases and secrets under ignored backend paths, never directly at the repository root. The Maven build bundles sibling `frontend/public/` into its jar as Spring Boot static resources; no separate frontend server or project is required.

Spring Boot 3.4.0 / Java 21, SQLite, unchanged responsive frontend (maroon/red).

## Local run (Windows)

1. Set JAVA_HOME to JDK 21; make Java available in PATH.
2. Run .\mvnw.cmd package (the official Maven wrapper resolves the pinned Maven distribution).
3. Run java -jar target/college-aptitude-1.0.0.jar, or .\start.ps1.
4. Open http://localhost:8091/. If the original preview is already using 8091, choose an unused port first (PowerShell: $env:SERVER_PORT="8095"; .\start.ps1), then open http://localhost:8095/.

Default development data: data/college.sqlite (private Desktop snapshot). If Desktop is OneDrive-synced, treat the database as private and avoid running the same SQLite file simultaneously on several PCs. The source bank is src/main/resources/question-bank.json. A fresh development database is seeded with 12,000 canonical questions and demonstration users only. Demo credentials are not hardcoded: set the local-only `LOCAL_DEMO_PASSWORD` environment variable before first startup to use a private persistent credential, or a new random demo password is generated and shown on the local login page for that first run. Save that password privately before restarting. For an existing demo database, supply its established password via `LOCAL_DEMO_PASSWORD` to activate role shortcuts, or enter the saved password manually; existing hashes are never overwritten. Hosted/prod profiles never expose demo credentials. A migrated database is authoritative: no question, score, session or practice row is overwritten. DB_PATH can point to an existing private snapshot. Do not publish SQLite databases, backups, tokens, generated JARs, or logs.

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

The account registration, staff enrollment and principal-led account reset forms accept passwords of 5–100 characters. This is a usability minimum, not a security recommendation: use unique passwords of at least 12 characters, especially for staff. The hosted application rejects the retired, previously public local demo credential at login and in account creation/reset. Fresh demo credentials are generated locally or configured only through the development environment, not tracked in source. Infrastructure provisioning and fresh production principal passwords retain their stronger requirements. Existing account hashes, sessions, and data are unchanged.

Student signup requests are pending until a cohort-scoped mentor, department HOD or principal approves the college-issued ID. Passwords are hashed, never shown to reviewers, and users cannot self-enroll as staff. V3 adds registration requests and the camera-enabled flag without deleting historical rows.

Optional exam camera monitoring requires explicit consent, displays a local camera preview and status, and shares low-rate temporary JPEG snapshots with only the authorized assessment creator while the attempt is active. No audio, biometrics, recording, or on-disk image storage. Students may decline or stop; permission is not required for exam submission. Images expire within 12 seconds and are removed after submission/logout. Browser camera use requires localhost or HTTPS, and institutional notice, consent and review before deployment. This is a development feature, not a guarantee against cheating. The synthetic browser regression uses fake camera media only (`tests/new-features-ui.mjs`).

Visual design direction and skill credit: see ../frontend/DESIGN.md.
## Experimental local visual assessment safeguards

This opt-in camera assessment feature helps a student see their own framing zone and flags repeated sustained observations of a face outside the calibrated zone, a missing face, or a possible phone. It does not identify people, estimate gaze, infer intent, recognize cheating, store camera images or retain face geometry. Initial stable face framing is held only in browser memory; reloading recalibrates but does not reset recorded warning counts. The browser runs both models locally on-device and does not send camera pixels to a third-party model service. The existing optional temporary JPEG monitor remains visible to the authorized assessment creator alone.

Technical errors, denial, bad lighting, ambiguous multiple faces, and disconnected models/cameras lead to review without incrementing warnings. Server-clock sustained observations require at least four samples spanning 4.5 seconds; rapid or gapped samples do not count. A sustained episode counts only once until a clear condition lasts 2.5 seconds, and events are separated by at least 10 seconds. Three numbered warnings are allowed; the fourth places the exam in a provisional stopped state, retains answers, issues no score or answer key, and requires mentor review. A creator can reopen before the exam deadline after documenting a reason, or schedule a new assessment otherwise. Event history remains after reopening. Logs contain category/time/count/reviewer and review reason only, not images or biometric data. This is not tamper-proof (browser events are untrusted telemetry) or proof of misconduct. Do not use automated observation as a disciplinary finding or deny accommodations. Seek institutional privacy/accessibility review and representative validation before any actual deployment.

Locally packaged SDK and model provenance (all Apache-2.0):
- @mediapipe/tasks-vision 0.10.21 npm distribution tarball SHA-256 343736570f433c0100ffc360dbe70f09cc502a5fc573f5cd95954692edc9cfde. https://www.npmjs.com/package/@mediapipe/tasks-vision/v/0.10.21 ; https://github.com/google-ai-edge/mediapipe/tree/v0.10.21
- BlazeFace short-range FP16 229,746 bytes, SHA-256 b4578f35940bf5a1a655214a1cce5cab13eba73c1297cd78e1a04c2380b0152f. https://storage.googleapis.com/mediapipe-models/face_detector/blaze_face_short_range/float16/1/blaze_face_short_range.tflite ; https://huggingface.co/litert-community/MediaPipe-FaceDetector-BlazeFace-Short-Range . Model card describes self-framing/AR as intended and surveillance or identity recognition as out-of-scope; this experimental student-facing framing aid is not validated for proctoring decisions and must not be treated as surveillance-grade evidence.
- EfficientDet-Lite0 INT8 4,602,795 bytes, SHA-256 0720bf247bd76e6594ea28fa9c6f7c5242be774818997dbbeffc4da460c723bb. https://storage.googleapis.com/mediapipe-models/object_detector/efficientdet_lite0/int8/latest/efficientdet_lite0.tflite ; https://huggingface.co/litert-community/MediaPipe-ObjectDetector-EfficientDet-Lite0 . COCO label cell phone is object presence only; it can miss phones, mistake lookalike objects or report a phone nearby rather than in use. No claim of real-world phone accuracy.
- Model/license guidance: https://developers.google.com/edge/mediapipe/solutions/vision/face_detector and https://developers.google.com/edge/mediapipe/solutions/vision/object_detector . SDK Apache license is included under static/vision/LICENSE.txt.

Tests: ViolationPolicyTest covers explicit synthetic passage of time, persistence and cooldown, and ProctorPolicyIntegrationTest uses isolated database and synthetic JPEG. tests/proctor-detection-ui.mjs loads the actual models on synthetic non-person video, then substitutes deterministic detector outputs ONLY inside a separate test browser; no real webcam, actual student, or camera accuracy evaluation. The normal app never uses a mock detector.
## Hosted Vercel deployment (single Spring Boot container)

Use the Vercel Container Runtime with `backend/Dockerfile.vercel`, framework container, and protected project production environment. Set Project Root Directory to `backend`. Vercel's container build context is only that directory, even when source files outside it are available to the build platform. The Dockerfile imports `frontend/public/` from an immutable public Git revision via the `FRONTEND_SOURCE_COMMIT` build argument, validates each file against `deploy/frontend.sha256`, and bundles it into the Spring Boot jar. This keeps all frontend source in one folder with no duplicate source tree. When frontend files change, publish the reviewed frontend commit, update the Dockerfile's default pin to that exact commit, and regenerate the manifest from its `frontend/public/` files (relative paths, lowercase SHA-256, sorted lines), then deploy. Backend-only edits may retain the existing pin. Local Maven builds continue to use the live sibling frontend directory. From the repository root, run `docker build -f backend/Dockerfile.vercel backend` to build the hosted image. Set PORT=8080 and DATABASE_URL (Neon PostgreSQL URL; POSTGRES_URL fallback). HTTPS is required. Hosted mode refuses missing DB configuration and requires TLS certificate validation for any remote PostgreSQL endpoint. For a completely new empty database, set a unique strong PRINCIPAL_PASSWORD (16+ characters); for migrated database the separately re-keyed principal password is established during migration. Never put these values in source, GitHub, build arguments, logs or publicly shared messages. The Docker image includes only application source/resources and compiled code, not the local SQLite database. Vercel Container Runtime is beta and uses ephemeral instances; the application serializes existing assessment invariants using a PostgreSQL advisory transaction lock across workers and stores durable session, practice-run, registration and attempt state in PostgreSQL. This is a low-concurrency pilot; load test before college-wide use.

Hosted visual observation is deliberately review-only: consented camera pixels are processed on-device and never sent to the server. The staff page shares short-lived presence metadata and category/time/count observations, not live JPEG images. No automatic exam cancellation or score penalty in hosted profile. Local SQLite development retains optional live snapshots and provisional fourth-event hold. This distinction is explicit in the UI. A vetted ephemeral, privacy-preserving cross-instance relay would be needed before adding remote live images; do not store camera images in PostgreSQL, disk, or backups. The local model assets are downloaded using 2 MiB HTTP range requests in hosted mode to avoid normal function response-size limits. Model-card limitations above remain applicable.

### Migration (owner-approved target only)

Create a consistent private SQLite snapshot with SQLite VACUUM INTO; never copy a live WAL database by ordinary file copy. Keep snapshot outside Git tracking. Obtain the authorized target database direct URL from the provider using normal account authentication; set DATABASE_URL, MIGRATION_SOURCE_SNAPSHOT (explicit snapshot path), MIGRATION_EXPECT_HOST (independently confirmed target hostname), and MIGRATION_APPLY=NO. Run:

    java -jar target/college-aptitude-1.0.0.jar --migrate-sqlite

Dry-run checks SQLite integrity, source relationships, active attempts, explicit target host and empty app tables without writing. Review counts before applying. Set a new 16+ character PRINCIPAL_PASSWORD in the secure process environment, MIGRATION_APPLY=YES, and rerun. One transaction copies durable user identities/cohorts, question records, exam IDs, historical attempt answers/scores, practice, registration and any existing observation metadata. Verification compares each table's row count and canonical row hashes before commit, excluding intentionally re-keyed credential fields. Old passwords and sessions are never copied: principal gets its new password; all imported nonprincipal accounts are locked with random replacement hashes until principal resets them privately in Manage accounts. Pending registration credentials are also re-keyed; reset after approval as needed. Browser session/rate/practice-run state, old demo passwords, camera frames, logs and backups are not imported. Target must be empty of app records; never overwrite. Existing local DB and server remain untouched. Clear secrets from process environment after migration.

tests/hosted-postgres.mjs is a disposable local-only PostgreSQL integration test; it refuses non-loopback targets and verifies two Worker instances, cross-instance shared state and restart persistence. Never execute this test against hosted real user data. Docker deployment uses the same packaged JAR and protected production environment.

Official deployment docs: https://vercel.com/docs/functions/runtimes/container ; https://vercel.com/docs/postgres ; https://vercel.com/marketplace/neon .
For the migration smoke test, pass the actual local demonstration password privately through the process environment (`LOCAL_DEMO_PASSWORD`); it is not saved or printed. Production rejects the retired public demo credential before authentication, even if an older database retains its hash. No local account or session is changed by this policy.

## Password management

Only an authenticated Principal can change any existing account password, including their own or another principal account. For a principal target, supply the acting principal current password; incorrect confirmations are rate-limited across sessions. A successful change immediately revokes all target sessions and an own-account change returns to the sign-in page. Other user reset behavior, password hashing, the 5–100 character user-facing minimum, and production bootstrap rules remain unchanged.

## Principal Accounts directory

The Principal Overview includes an Accounts panel, also available through the Accounts navigation. Students, Mentors and HODs appear in separate role tabs, with department groups and filters and actual enrolled account details (name, College ID, department, section). The directory is loaded dynamically from the database and has separate controls from Manage accounts. The GET /api/users/directory route is Principal-only and returns an explicit five-field projection: id, name, role, dept, and cohort (section). No credential hashes or salts are selected. Other roles retain their existing scope.
