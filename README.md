# E-Healthcare Management System

A web-based healthcare management system designed to simplify the interaction between patients, doctors, and administrators.

## About the Project

The E-Healthcare Management System is developed to provide an organized platform for managing healthcare services online. Patients can search for doctors, view their availability, subscribe to consultation plans, and book appointments.

Doctors can manage their profiles, create availability slots, and handle appointments. Administrators can manage patients, doctors, subscription plans, and appointments.
📸 Application Screenshots

Login Page

"Login Page" (screenshots/login-page.png)

Patient Dashboard

"Patient Dashboard" (screenshots/patient-dashboard.png)

Doctor Dashboard

"Doctor Dashboard" (screenshots/doctor-dashboard.png)

Admin Dashboard

"Admin Dashboard" (screenshots/admin-dashboard.png)

Find Doctors

"Find Doctors" (screenshots/find-doctors.png)

Appointment Booking

"Appointment Booking" (screenshots/appointment-booking.png)

Appointment Confirmation

"Appointment Confirmation" (screenshots/appointment-confirmation.png)

Appointment Tracking

"Appointment Tracking" (screenshots/appointment-tracking.png)

## Features

### Patient Module
- Patient registration and login.
- Search and view doctors.
- View doctor profiles and availability.
- View and activate subscription plans.
- Book doctor appointments.
- View and cancel eligible appointments.

### Doctor Module
- Doctor login.
- Manage doctor profile.
- Create and manage availability slots.
- View assigned appointments.
- Confirm, complete, or cancel appointments.

### Admin Module
- Manage patient accounts.
- Manage doctor accounts.
- Manage subscription plans.
- Manage appointments.

## Technologies Used

**Frontend**
- HTML
- CSS
- JavaScript
- Bootstrap

**Backend**
- Java
- Spring Boot
- REST APIs

**Database**
- MySQL

**Development Tools**
- Visual Studio Code
- IntelliJ IDEA
- MySQL Workbench
- Git and GitHub

## Project Structure

```text
E-Healthcare-Management-System/
│
├── frontend/
│   ├── admin/
│   ├── doctor/
│   ├── patient/
│   ├── css/
│   ├── js/
│   └── index.html
│
├── backend/
│   ├── src/
│   │   └── main/
│   │       ├── java/
│   │       └── resources/
│   └── pom.xml
│
└── README.md
```

## Main Database Entities

- USER
- DOCTOR_PROFILE
- SUBSCRIPTION_PLAN
- PATIENT_SUBSCRIPTION
- AVAILABILITY_SLOT
- APPOINTMENT

## Appointment Booking Rules

- Patients must have an active and unexpired subscription.
- A consultation must be available in the subscription plan.
- The selected doctor slot must be available.
- One consultation is deducted after a successful booking.
- Eligible cancellations must be made at least two hours before the appointment.
- Eligible cancellations release the slot and restore one consultation.

## How to Run the Project

### 1. Clone the Repository

```bash
git clone https://github.com/YOUR_USERNAME/E-Healthcare-Management-System.git
```

### 2. Open the Backend

- Open the `backend` folder in IntelliJ IDEA.
- Configure the MySQL database connection in `application.properties`.
- Ensure MySQL is running and the required database is created.
- Run the Spring Boot application.

### 3. Open the Frontend

- Open the `frontend` folder in Visual Studio Code.
- Open `index.html` using a browser or Live Server.
- Ensure the backend is running and the frontend API configuration points to the correct backend address.

## Important Note

Subscription activation and payment functionality are simulated for academic project purposes. This project does not represent a live payment gateway integration.

## Future Enhancements

- Integration with a real payment gateway.
- Online video consultations.
- Prescription management.
- Medical history management.
- Email and SMS notifications.

## Author

**J. Dhanyakishori**

B.Tech – Computer Science and Engineering  
RGUKT RK Valley

## License

This project was developed for academic purposes.