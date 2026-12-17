# Smart Clinic System – Schema Design

The Smart Clinic System stores its data in two databases:

- **MySQL** holds structured, validated, related data: patients, doctors, admins, doctor availability and appointments.
- **MongoDB** holds flexible data whose shape varies: prescriptions (and, later, feedback, logs or chat messages).

---

## MySQL Database Design

### Table: admin

- id: INT, Primary Key, Auto Increment
- username: VARCHAR(50), Not Null, Unique
- password: VARCHAR(255), Not Null  <!-- stored as a hash (e.g. BCrypt), never plain text -->
- created_at: TIMESTAMP, Not Null, Default CURRENT_TIMESTAMP

### Table: doctors

- id: INT, Primary Key, Auto Increment
- name: VARCHAR(100), Not Null
- specialty: VARCHAR(100), Not Null
- email: VARCHAR(100), Not Null, Unique  <!-- doctors log in with email -->
- phone: VARCHAR(15), Not Null  <!-- string keeps leading zeros and "+"; format validated in code -->
- password: VARCHAR(255), Not Null  <!-- hashed -->
- is_active: BOOLEAN, Not Null, Default TRUE  <!-- "delete doctor" sets this to FALSE so past appointments stay intact -->
- created_at: TIMESTAMP, Not Null, Default CURRENT_TIMESTAMP

### Table: patients

- id: INT, Primary Key, Auto Increment
- name: VARCHAR(100), Not Null
- email: VARCHAR(100), Not Null, Unique  <!-- patients sign up and log in with email; format validated in code -->
- phone: VARCHAR(15), Not Null
- address: VARCHAR(255), Null  <!-- optional at sign-up -->
- date_of_birth: DATE, Null
- password: VARCHAR(255), Not Null  <!-- hashed -->
- created_at: TIMESTAMP, Not Null, Default CURRENT_TIMESTAMP

### Table: doctor_available_times

- id: INT, Primary Key, Auto Increment
- doctor_id: INT, Foreign Key → doctors(id), Not Null, On Delete Cascade
- day_of_week: TINYINT, Not Null  <!-- 1 = Monday … 7 = Sunday -->
- start_time: TIME, Not Null  <!-- start of a one-hour slot, e.g. 09:00 -->
- Unique (doctor_id, day_of_week, start_time)  <!-- no duplicate slots for the same doctor -->

### Table: doctor_unavailability

- id: INT, Primary Key, Auto Increment
- doctor_id: INT, Foreign Key → doctors(id), Not Null, On Delete Cascade
- start_time: DATETIME, Not Null
- end_time: DATETIME, Not Null, Check (end_time > start_time)
- reason: VARCHAR(255), Null  <!-- e.g. "Leave"; never shown to patients -->

### Table: appointments

- id: INT, Primary Key, Auto Increment
- doctor_id: INT, Foreign Key → doctors(id), Not Null, On Delete Restrict
- patient_id: INT, Foreign Key → patients(id), Not Null, On Delete Restrict
- appointment_time: DATETIME, Not Null
- duration_minutes: INT, Not Null, Default 60  <!-- appointments are one hour long -->
- status: INT, Not Null, Default 0 (0 = Scheduled, 1 = Completed, 2 = Cancelled)
- created_at: TIMESTAMP, Not Null, Default CURRENT_TIMESTAMP
- Unique (doctor_id, appointment_time)  <!-- the database itself blocks double-booking a doctor's slot -->

### Relationships

- One **doctor** has many **appointments**; one **patient** has many **appointments**.
- One **doctor** has many **doctor_available_times** (weekly slots) and many **doctor_unavailability** entries (exceptions such as leave).
- **admin** stands alone; admins manage doctors through the application.

### Design decisions

- **What happens if a patient is deleted?** Appointments are *not* deleted with them (`On Delete Restrict`). Appointment history is a medical and billing record. A patient who leaves would be deactivated or anonymised instead of hard-deleted.
- **Can a doctor have overlapping appointments?** No. Every appointment is a fixed one-hour slot that starts on the hour, so `Unique (doctor_id, appointment_time)` is enough to prevent overlaps. The booking service also checks the slot against `doctor_available_times` and `doctor_unavailability`.
- **Does each doctor have their own time slots?** Yes. `doctor_available_times` holds each doctor's regular weekly slots, and `doctor_unavailability` blocks out exceptions.
- **Is past appointment history kept forever?** It is kept by default, because clinics usually have to keep medical records for years. Old rows can be archived later rather than deleted.
- **Is a prescription tied to an appointment?** Yes. Each prescription in MongoDB stores the `appointmentId` it came from, so it always traces back to a consultation.
- **Email and phone validation:** the database enforces Not Null and Unique. Format checks (valid email, phone digits) are done in application code, where clear error messages can be returned.

### SQL

```sql
CREATE TABLE admin (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  username   VARCHAR(50)  NOT NULL UNIQUE,
  password   VARCHAR(255) NOT NULL,
  created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE doctors (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  name       VARCHAR(100) NOT NULL,
  specialty  VARCHAR(100) NOT NULL,
  email      VARCHAR(100) NOT NULL UNIQUE,
  phone      VARCHAR(15)  NOT NULL,
  password   VARCHAR(255) NOT NULL,
  is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE patients (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(100) NOT NULL,
  email         VARCHAR(100) NOT NULL UNIQUE,
  phone         VARCHAR(15)  NOT NULL,
  address       VARCHAR(255),
  date_of_birth DATE,
  password      VARCHAR(255) NOT NULL,
  created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE doctor_available_times (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  doctor_id   INT     NOT NULL,
  day_of_week TINYINT NOT NULL,
  start_time  TIME    NOT NULL,
  CONSTRAINT fk_avail_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE CASCADE,
  CONSTRAINT uq_avail_slot   UNIQUE (doctor_id, day_of_week, start_time),
  CONSTRAINT chk_avail_day   CHECK (day_of_week BETWEEN 1 AND 7)
);

CREATE TABLE doctor_unavailability (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  doctor_id  INT      NOT NULL,
  start_time DATETIME NOT NULL,
  end_time   DATETIME NOT NULL,
  reason     VARCHAR(255),
  CONSTRAINT fk_unavail_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE CASCADE,
  CONSTRAINT chk_unavail_range CHECK (end_time > start_time)
);

CREATE TABLE appointments (
  id               INT AUTO_INCREMENT PRIMARY KEY,
  doctor_id        INT       NOT NULL,
  patient_id       INT       NOT NULL,
  appointment_time DATETIME  NOT NULL,
  duration_minutes INT       NOT NULL DEFAULT 60,
  status           INT       NOT NULL DEFAULT 0,  -- 0 = Scheduled, 1 = Completed, 2 = Cancelled
  created_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_appt_doctor  FOREIGN KEY (doctor_id)  REFERENCES doctors(id)  ON DELETE RESTRICT,
  CONSTRAINT fk_appt_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE RESTRICT,
  CONSTRAINT uq_doctor_slot  UNIQUE (doctor_id, appointment_time),
  CONSTRAINT chk_appt_status CHECK (status IN (0, 1, 2))
);

CREATE INDEX idx_appt_patient_time ON appointments (patient_id, appointment_time); -- "my upcoming appointments"

-- Admin usage statistics: appointments per month for a given year
DELIMITER //
CREATE PROCEDURE GetAppointmentsPerMonth(IN p_year INT)
BEGIN
  SELECT MONTH(appointment_time) AS month,
         COUNT(*)                AS total_appointments
  FROM appointments
  WHERE YEAR(appointment_time) = p_year
    AND status <> 2              -- leave out cancelled appointments
  GROUP BY MONTH(appointment_time)
  ORDER BY month;
END //
DELIMITER ;

-- Usage: CALL GetAppointmentsPerMonth(2026);
```

---

## MongoDB Collection Design

### Collection: prescriptions

Prescriptions suit MongoDB because their shape varies. One prescription may list one medication or ten, each with its own dosage and instructions, plus optional pharmacy, refill and notes fields. Keeping all of that in one document avoids several join tables and lets the format change without a schema migration.

```json
{
  "_id": "ObjectId('6762f1a9c2b4e81d2f9a3c11')",
  "appointmentId": 51,
  "patientId": 12,
  "doctorId": 4,
  "patientName": "Anita Verma",
  "doctorName": "Dr. Rahul Mehta",
  "issuedAt": "2026-12-17T10:30:00Z",
  "diagnosis": "Acute bronchitis",
  "medications": [
    {
      "name": "Amoxicillin",
      "dosage": "500mg",
      "frequency": "3 times a day",
      "durationDays": 7,
      "instructions": "Take after meals"
    },
    {
      "name": "Paracetamol",
      "dosage": "650mg",
      "frequency": "Every 6 hours as needed",
      "durationDays": 5,
      "instructions": "Only if fever is above 38°C"
    }
  ],
  "doctorNotes": "Rest and drink plenty of fluids. Return if breathing worsens.",
  "refillCount": 1,
  "pharmacy": {
    "name": "City Care Pharmacy",
    "location": "MG Road"
  },
  "tags": ["respiratory", "antibiotic"],
  "metadata": {
    "schemaVersion": 1,
    "createdBy": "doctor",
    "updatedAt": "2026-12-17T10:30:00Z"
  }
}
```

### Design decisions

- **Full patient object or just an ID?** Just the IDs (`patientId`, `doctorId`, `appointmentId`). MySQL stays the single source of truth for people. `patientName` and `doctorName` are copied in only as a snapshot from when the prescription was issued, so it can be displayed without a MySQL lookup.
- **Arrays and embedded documents:** `medications` is an array, so a prescription can hold any number of drugs. `pharmacy` and `metadata` are embedded objects because they are always read together with the prescription.
- **Schema evolution:** `metadata.schemaVersion` records which format a document uses. New fields can be added to new documents, and the app reads old and new versions side by side without migrating existing data.
- **Indexes:** on `patientId` ("all prescriptions for this patient") and on `appointmentId` ("the prescription for this appointment").

### What would a chat message look like?

A possible future `messages` collection, one document per message:

```json
{
  "_id": "ObjectId('6762f3b0c2b4e81d2f9a3c42')",
  "conversationId": "appt-51",
  "appointmentId": 51,
  "sender": { "role": "patient", "id": 12 },
  "receiver": { "role": "doctor", "id": 4 },
  "text": "Should I continue the antibiotic if the fever is gone?",
  "attachments": [
    { "fileName": "temperature-log.pdf", "url": "/files/9f2c1a.pdf", "sizeKb": 84 }
  ],
  "sentAt": "2026-12-18T08:15:00Z",
  "readAt": null
}
```
