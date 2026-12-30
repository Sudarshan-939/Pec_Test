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
## Experimental local visual assessment safeguards

This opt-in camera assessment feature helps a student see their own framing zone and flags repeated sustained observations of a face outside the calibrated zone, a missing face, or a possible phone. It does not identify people, estimate gaze, infer intent, recognize cheating, store camera images or retain face geometry. Initial stable face framing is held only in browser memory; reloading recalibrates but does not reset recorded warning counts. The browser runs both models locally on-device and does not send camera pixels to a third-party model service. The existing optional temporary JPEG monitor remains visible to the authorized assessment creator alone.

Technical errors, denial, bad lighting, ambiguous multiple faces, and disconnected models/cameras lead to review without incrementing warnings. Server-clock sustained observations require at least four samples spanning 4.5 seconds; rapid or gapped samples do not count. A sustained episode counts only once until a clear condition lasts 2.5 seconds, and events are separated by at least 10 seconds. Three numbered warnings are allowed; the fourth places the exam in a provisional stopped state, retains answers, issues no score or answer key, and requires mentor review. A creator can reopen before the exam deadline after documenting a reason, or schedule a new assessment otherwise. Event history remains after reopening. Logs contain category/time/count/reviewer and review reason only, not images or biometric data. This is not tamper-proof (browser events are untrusted telemetry) or proof of misconduct. Do not use automated observation as a disciplinary finding or deny accommodations. Seek institutional privacy/accessibility review and representative validation before any actual deployment.

Locally packaged SDK and model provenance (all Apache-2.0):
- @mediapipe/tasks-vision 0.10.21 npm distribution tarball SHA-256 343736570f433c0100ffc360dbe70f09cc502a5fc573f5cd95954692edc9cfde. https://www.npmjs.com/package/@mediapipe/tasks-vision/v/0.10.21 ; https://github.com/google-ai-edge/mediapipe/tree/v0.10.21
- BlazeFace short-range FP16 229,746 bytes, SHA-256 b4578f35940bf5a1a655214a1cce5cab13eba73c1297cd78e1a04c2380b0152f. https://storage.googleapis.com/mediapipe-models/face_detector/blaze_face_short_range/float16/1/blaze_face_short_range.tflite ; https://huggingface.co/litert-community/MediaPipe-FaceDetector-BlazeFace-Short-Range . Model card describes self-framing/AR as intended and surveillance or identity recognition as out-of-scope; this experimental student-facing framing aid is not validated for proctoring decisions and must not be treated as surveillance-grade evidence.
- EfficientDet-Lite0 INT8 4,602,795 bytes, SHA-256 0720bf247bd76e6594ea28fa9c6f7c5242be774818997dbbeffc4da460c723bb. https://storage.googleapis.com/mediapipe-models/object_detector/efficientdet_lite0/int8/latest/efficientdet_lite0.tflite ; https://huggingface.co/litert-community/MediaPipe-ObjectDetector-EfficientDet-Lite0 . COCO label cell phone is object presence only; it can miss phones, mistake lookalike objects or report a phone nearby rather than in use. No claim of real-world phone accuracy.
- Model/license guidance: https://developers.google.com/edge/mediapipe/solutions/vision/face_detector and https://developers.google.com/edge/mediapipe/solutions/vision/object_detector . SDK Apache license is included under static/vision/LICENSE.txt.

Tests: ViolationPolicyTest covers explicit synthetic passage of time, persistence and cooldown, and ProctorPolicyIntegrationTest uses isolated database and synthetic JPEG. tests/proctor-detection-ui.mjs loads the actual models on synthetic non-person video, then substitutes deterministic detector outputs ONLY inside a separate test browser; no real webcam, actual student, or camera accuracy evaluation. The normal app never uses a mock detector.