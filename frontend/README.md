# E-Healthcare – Frontend

HTML5 + CSS3 + JavaScript + Bootstrap 5 (CDN). No build step.

## Run it
1. Open the `frontend` folder in VS Code / IntelliJ and start any static server, e.g. VS Code **Live Server**, or `python -m http.server 5500` inside `frontend`.
2. Open `http://localhost:5500/`.

By default `js/config.js` has `USE_MOCK: true`, so everything works in the browser with no backend (data is kept in localStorage).

| Role    | Email                | Password   |
|---------|----------------------|------------|
| Patient | patient@ehealth.com  | patient123 |
| Doctor  | doctor1@ehealth.com  | doctor123  |
| Admin   | admin@ehealth.com    | admin123   |

To reset demo data, run `MockServer.reset()` in the browser console and reload.

## Connect to the Spring Boot backend
Edit `js/config.js`:
```js
API_BASE: "http://localhost:8080/api",   // or your Railway URL + /api
USE_MOCK: false
```
Backend needs CORS enabled for the frontend origin and must accept `Authorization: Bearer <token>`.

## Structure
```
index.html  login.html  register.html
patient/  dashboard, profile, doctors, doctor-detail (slots + booking), appointments, subscription
doctor/   dashboard, profile, slots, appointments
admin/    dashboard, patients, doctors, appointments, plans
js/       config.js  api.js  mock.js  common.js
css/      style.css
```

## REST contract the frontend expects (JSON, JWT)
Errors: non-2xx with `{ "message": "..." }`.

**Auth / public**
- `POST /auth/reset-password` `{email,phone,newPassword}` (verifies email + registered phone; not for ADMIN)
- `POST /auth/register` `{name,email,phone,gender,dob,password}` (creates a PATIENT)
- `POST /auth/login` `{email,password}` → `{token, user:{id,name,email,role}}` (role = PATIENT | DOCTOR | ADMIN)
- `GET /plans` (active plans only) · `GET /specializations` → `["Cardiology", ...]`

**Patient**
- `GET|PUT /patient/profile` (name, phone, gender, dob, address, bloodGroup)
- `GET /doctors?specialization=&name=` → doctors with `availableSlots` count
- `GET /doctors/{id}` · `GET /doctors/{id}/slots?date=YYYY-MM-DD` → `[{id,date,startTime,endTime,booked}]`
- `POST /patient/appointments` `{slotId, reason}` · `GET /patient/appointments` · `PUT /patient/appointments/{id}/cancel` · `PUT /patient/appointments/{id}/reschedule` `{slotId}` (same doctor, same time rule as cancel, consultation not consumed again)
- `GET /patient/subscription` (latest, or null) · `POST /patient/subscription` `{planId}`
  - subscription: `{planName,status,startDate,endDate,totalConsultations,remaining}`

**Doctor**
- `GET|PUT /doctor/profile` (name, specialization, qualification, experienceYears, consultationFee, phone, clinicAddress, bio)
- `GET /doctor/slots` · `POST /doctor/slots` `{date,startTime,endTime,durationMinutes}` → created slots · `DELETE /doctor/slots/{id}` · `POST /doctor/slots/copy` `{fromDate, toDates:[...]}` → `{created, skipped}`
- `PUT /doctor/availability` `{available}` (false = on leave: hidden from search, slots hidden, booking blocked; profile returns `onLeave`)
- `PUT /doctor/appointments/{id}/notes` `{notes}` (max 500 chars; `doctorNotes` is returned to doctor/admin only, never to patients)
- `GET /doctor/appointments` · `PUT /doctor/appointments/{id}/status` `{status}`

**Admin**
- `GET /admin/reports` → `{perDay:[{date,count}] (last 14 days, non-cancelled), bySpecialization:[{name,count}] (top 6)}`
- `GET /admin/subscriptions` → subscriptions with `patientName`, `patientEmail`
- `GET /admin/stats` → `{patients,doctors,appointments,activeSubscriptions,plans,byStatus:{BOOKED:n,...}}`
- `GET /admin/patients` · `PUT /admin/patients/{id}/status` `{active}` · `DELETE /admin/patients/{id}`
- `GET|POST /admin/doctors` · `PUT /admin/doctors/{id}` · `PUT /admin/doctors/{id}/status` `{active}` · `DELETE /admin/doctors/{id}`
- `GET /admin/appointments` · `PUT /admin/appointments/{id}/status` `{status}`
- `GET|POST /admin/plans` `{name,price,validityDays,consultationLimit,description}` · `PUT /admin/plans/{id}` · `PUT /admin/plans/{id}/status` `{active}`

Appointment object: `{id,doctorId,date,startTime,endTime,status,reason,doctorNotes,patientName,patientPhone,patientGender,doctorName,specialization,clinicAddress}`.
Dates `YYYY-MM-DD`, times `HH:mm`.

## Business rules (enforced in the mock, must be mirrored in the backend)
- Booking needs an ACTIVE, unexpired subscription with `remaining > 0`; booking uses 1 consultation.
- A slot can be booked only once and only if it is in the future.
- Patient may cancel only if the slot starts at least `CANCEL_BEFORE_HOURS` (2, set in `js/config.js`) hours away; cancelling frees the slot and returns 1 consultation.
- Status flow: BOOKED → CONFIRMED → COMPLETED; BOOKED/CONFIRMED → CANCELLED.
- A new plan can be activated only when there is no active subscription with consultations left.
- Booked slots cannot be deleted; users with appointments cannot be deleted (deactivate instead).

## Themes
Click the palette icon in the navbar: **Light / Dark / Auto** mode and 5 color themes (teal, blue, purple, rose, orange). The sun/moon button toggles light and dark quickly. Choices are remembered in localStorage. Until you pick a color, patient pages use teal, doctor pages blue and admin pages purple. Logic is in `js/theme.js`; colors are CSS variables at the top of `css/style.css`.

## Extra features (v3)
- Password show/hide + strength bar, forgot-password page (email + phone check), custom 404 page (`404.html`, uses absolute paths: deploy at the domain root and set it as the host's not-found page).
- Patient: doctor sorting, favorites (saved in the browser per user), reschedule, appointment search, printable slip, subscription expiry / low-balance banner.
- Doctor: today's timeline, on-leave switch, private appointment notes, copy a day's slots to the next day / 7 days / 4 weeks.
- Admin: charts (Chart.js from CDN), CSV export, sortable + paginated tables, Subscriptions page.
- General: loading skeletons, themed confirmation dialogs, footer, back-to-top button.
- Demo data was bumped to v3: the demo patient starts with an *expired* plan (so the banner shows) and one upcoming appointment; doctor1 has appointments today. New demo patients: anjali@, imran@, sneha@, vikram@ehealth.com (password `patient123`).
