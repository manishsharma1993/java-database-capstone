# Doctor User Stories

## User Story 1: Doctor Login

**Title:**
_As a doctor, I want to log into the portal, so that I can manage my appointments._

**Acceptance Criteria:**
1. The login page accepts the doctor's email and password.
2. On valid credentials, the doctor is taken to their dashboard.
3. On invalid credentials, an error message is shown and access is denied.

**Priority:** High
**Story Points:** 2
**Notes:**
- Doctor accounts are created by the admin; doctors cannot self-register.
- Consider limiting repeated failed login attempts.

---

## User Story 2: Doctor Logout

**Title:**
_As a doctor, I want to log out of the portal, so that I can protect my data._

**Acceptance Criteria:**
1. A logout option is visible on every doctor page.
2. Logging out ends the session and invalidates the session token.
3. After logout, the doctor is redirected to the login page and cannot reach doctor pages with the back button.

**Priority:** High
**Story Points:** 1
**Notes:**
- Sessions should also expire after a period of inactivity.

---

## User Story 3: View Appointment Calendar

**Title:**
_As a doctor, I want to view my appointment calendar, so that I can stay organized._

**Acceptance Criteria:**
1. The doctor can see their appointments in a day or week calendar view.
2. Each appointment shows the patient's name and the time slot.
3. The doctor can move between dates to see past and upcoming appointments.

**Priority:** High
**Story Points:** 5
**Notes:**
- Show only the logged-in doctor's own appointments.

---

## User Story 4: Mark Unavailability

**Title:**
_As a doctor, I want to mark my unavailability, so that patients only see the slots I'm available for._

**Acceptance Criteria:**
1. The doctor can mark specific dates or time slots as unavailable.
2. Unavailable slots are hidden from patients when they book.
3. The doctor can remove an unavailability to reopen those slots.

**Priority:** High
**Story Points:** 3
**Notes:**
- Decide what happens if the doctor marks a slot unavailable that already has a booked appointment (block it, or cancel and notify the patient).

---

## User Story 5: Update Profile

**Title:**
_As a doctor, I want to update my profile with my specialization and contact information, so that patients have up-to-date information._

**Acceptance Criteria:**
1. The doctor can edit their specialization, phone number and email from a profile page.
2. Changes are validated and saved to the database.
3. The updated details appear in the doctor list that patients see.

**Priority:** Medium
**Story Points:** 2
**Notes:**
- If the email is used to log in, changing it should require confirmation.

---

## User Story 6: View Patient Details

**Title:**
_As a doctor, I want to view the patient details for upcoming appointments, so that I can be prepared._

**Acceptance Criteria:**
1. From an upcoming appointment, the doctor can open the patient's details.
2. The details include the patient's name, contact information and the appointment time.
3. Doctors can only see details of patients who have appointments with them.

**Priority:** Medium
**Story Points:** 3
**Notes:**
- Patient data is sensitive; enforce access checks on the server, not only in the UI.
