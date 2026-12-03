# E-Healthcare – Backend (full)

Java + Spring Boot 3 + Spring Security (JWT) + Spring Data JPA + MySQL 8 + Maven.

All features of the frontend are implemented: register / login / reset password, patient, doctor and admin modules, subscription plans (activated without payment), doctor slots, appointment booking, cancel, reschedule and status changes.

## API list (same as the frontend uses)
| Who | Endpoints |
|---|---|
| Open | `GET /api/health`, `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/reset-password`, `GET /api/plans`, `GET /api/specializations` |
| Patient | `GET/PUT /api/patient/profile`, `GET/POST /api/patient/subscription`, `GET/POST /api/patient/appointments`, `PUT /api/patient/appointments/{id}/cancel`, `PUT .../{id}/reschedule`, `GET /api/doctors`, `GET /api/doctors/{id}`, `GET /api/doctors/{id}/slots?date=` |
| Doctor | `GET/PUT /api/doctor/profile`, `PUT /api/doctor/availability`, `GET/POST /api/doctor/slots`, `POST /api/doctor/slots/copy`, `DELETE /api/doctor/slots/{id}`, `GET /api/doctor/appointments`, `PUT .../{id}/status`, `PUT .../{id}/notes` |
| Admin | `GET /api/admin/stats`, `/reports`, `/subscriptions`, `/patients`, `/doctors`, `/appointments`, `/plans`; `POST /api/admin/doctors`, `/plans`; `PUT` and `DELETE` on patients / doctors / plans / appointment status |

Rules built in: booking needs an active, unexpired plan with consultations left; two people cannot book the same slot; cancel / reschedule only 2 or more hours before the slot; cancelling gives the consultation back; status flow BOOKED -> CONFIRMED -> COMPLETED, or BOOKED / CONFIRMED -> CANCELLED; a doctor on leave cannot be booked; a booked slot cannot be deleted; a patient or doctor with appointments cannot be deleted (deactivate instead). Role checks are enforced by the server, not only by the frontend.

On first start the app creates: the admin account, the 6 plans and, while `SEED_DEMO=true`, 5 demo doctors (`doctor1@ehealth.com` ... `doctor5@ehealth.com`, password `doctor123`) with slots for the next 7 days. Register patients through the register page.

## 1. What you need
- JDK 17 or newer (IntelliJ can download one)
- MySQL 8 running on your computer (port 3306)
- IntelliJ IDEA (Maven is built in)

## 2. Run it locally
1. Open the `backend` folder in IntelliJ (File → Open → select `pom.xml` → *Open as Project*). Wait for Maven to download libraries.
2. MySQL password: by default the app uses user `root` and password `root`. If your MySQL password is different, edit `spring.datasource.password` in `src/main/resources/application.properties`, or set an environment variable `DB_PASSWORD` in IntelliJ (Run → Edit Configurations → Environment variables).
3. Run `EHealthcareApplication` (green play button next to `main`).
   - The database `ehealthcare` and the `users` table are created automatically on the first start.
   - An administrator is created automatically: **admin@ehealth.com / admin123**.
4. Open <http://localhost:8080/api/health>. You should see `{"status":"UP"}`.

## 3. Test with Postman (optional)
Import `postman/E-Healthcare.postman_collection.json`. It contains the register / login checks. The easiest full test is the frontend itself (next section).

## 4. Connect the frontend
In `frontend/js/config.js` set:
```js
API_BASE: "http://localhost:8080/api",
USE_MOCK: false
```
Open the frontend with **Live Server** (so its address is `http://127.0.0.1:5500` or `http://localhost:5500`). Opening the HTML file directly from the disk (`file://`) is blocked by CORS.
- Register a new patient on `register.html`, then log in on `login.html`.
- Log in as a patient, activate a plan, book a doctor. Log in as `doctor1@ehealth.com` / `doctor123` to see the appointment, and as `admin@ehealth.com` / `admin123` for the admin pages.

## 5. How the code is organised
```
config/      SecurityConfig (rules, CORS, password hashing), AdminSeeder, DataSeeder, ProductionSafetyCheck
controller/  Auth, Public, DoctorBrowse, Patient, Doctor, Admin controllers (thin: they call the services)
dto/         RegisterRequest, LoginRequest, AuthResponse  (what goes in / out as JSON)
entity/      User, Role
exception/   ApiException, GlobalExceptionHandler  (every error becomes {"message": "..."})
repository/  UserRepository
security/    JwtService (make/read tokens), JwtAuthFilter (checks the token on each request)
service/     Auth, Patient, Doctor, Admin, Browse services (the business rules), Views (JSON shapes)
```
Security basics already in place: passwords are stored as BCrypt hashes, the token is signed with `JWT_SECRET`, login errors do not reveal whether an email exists, public registration can only create PATIENT accounts, and a deactivated account cannot log in.

## 6. Settings (environment variables)
| Variable | Default (local only) | Notes |
|---|---|---|
| `PORT` | 8080 | hosting sites set this for you |
| `DB_URL` | local MySQL `ehealthcare` | JDBC URL, e.g. `jdbc:mysql://HOST:PORT/DBNAME` |
| `DB_USERNAME` / `DB_PASSWORD` | root / root | |
| `JWT_SECRET` | a placeholder | **must be changed in production**, at least 32 random characters |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | admin@ehealth.com / admin123 | **change the password in production** |
| `CORS_ORIGINS` | `http://localhost:*,http://127.0.0.1:*` | after deploying the frontend set it to its URL, e.g. `https://your-site.onrender.com` |
| `SEED_DEMO` | true | `false` in production: no demo doctors (the prod profile refuses to start while it is true) |
| `APP_TIMEZONE` | Asia/Kolkata | time zone used for "today" and "now" |
| `SPRING_PROFILES_ACTIVE` | (not set) | set to `prod` on the hosting site: the app then refuses to start if the placeholder secret/passwords are still used |

## 7. Deploying later (Railway)
Create a MySQL service and the backend service from your GitHub repo, then set the variables above on the backend service (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD` from the MySQL service, a long random `JWT_SECRET`, `ADMIN_PASSWORD`, `CORS_ORIGINS`, `SPRING_PROFILES_ACTIVE=prod`). We will do this together once more features are working. Remember to stop the services after your demo to avoid charges.

## 8. Known limits (college project level)
- Reset password works with email + the phone number saved on the account (no email sending). Anyone who knows both can reset it, so do not use real data.
- Tokens last 24 hours and cannot be revoked, but a deactivated account is blocked on every request.
- Failed-login rate limiting is not included.
