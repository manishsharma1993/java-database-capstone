# Patient User Stories

## User Story 1: Browse Doctors Without Logging In

**Title:**
_As a patient, I want to view a list of doctors without logging in, so that I can explore options before registering._

**Acceptance Criteria:**
1. The doctor list is reachable from the home page without an account.
2. Each doctor shows their name, specialty and available times.
3. Booking an appointment from this list prompts the patient to log in or sign up.

**Priority:** High
**Story Points:** 3
**Notes:**
- Do not show private details (such as a doctor's phone number) to visitors who are not logged in.
- Support filtering by name or specialty.

---

## User Story 2: Patient Sign Up

**Title:**
_As a patient, I want to sign up using my email and password, so that I can book appointments._

**Acceptance Criteria:**
1. The sign-up form captures name, email, password, phone number and address.
2. On submit, a patient account is created and the patient can log in.
3. Sign-up fails with a clear message if the email is already registered.

**Priority:** High
**Story Points:** 3
**Notes:**
- Validate the email and phone formats and enforce a minimum password length.
- Store passwords hashed, never in plain text.

---

## User Story 3: Patient Login

**Title:**
_As a patient, I want to log into the portal, so that I can manage my bookings._

**Acceptance Criteria:**
1. The login page accepts email and password.
2. On valid credentials, the patient is taken to their dashboard.
3. On invalid credentials, an error message is shown and access is denied.

**Priority:** High
**Story Points:** 2
**Notes:**
- Consider limiting repeated failed login attempts.

---

## User Story 4: Patient Logout

**Title:**
_As a patient, I want to log out of the portal, so that I can secure my account._

**Acceptance Criteria:**
1. A logout option is visible on every patient page.
2. Logging out ends the session and invalidates the session token.
3. After logout, the patient is redirected to the home page and cannot reach patient pages with the back button.

**Priority:** High
**Story Points:** 1
**Notes:**
- Sessions should also expire after a period of inactivity.

---

## User Story 5: Book an Appointment

**Title:**
_As a patient, I want to log in and book an hour-long appointment, so that I can consult with a doctor._

**Acceptance Criteria:**
1. A logged-in patient can choose a doctor, a date and an available time slot.
2. Each appointment is one hour long, and only free slots can be chosen.
3. On confirmation, the appointment is saved and appears in the patient's appointments.

**Priority:** High
**Story Points:** 5
**Notes:**
- Prevent double-booking the same doctor slot when two patients book at the same time.
- Past dates and times cannot be booked.

---

## User Story 6: View Upcoming Appointments

**Title:**
_As a patient, I want to view my upcoming appointments, so that I can prepare accordingly._

**Acceptance Criteria:**
1. A logged-in patient can open a list of their upcoming appointments.
2. Each entry shows the doctor's name, specialty, date and time.
3. Appointments are sorted by date, soonest first, and past appointments are not shown in this list.

**Priority:** Medium
**Story Points:** 2
**Notes:**
- Show a friendly message when the patient has no upcoming appointments.
