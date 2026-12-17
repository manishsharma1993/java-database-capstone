# Admin User Stories

## User Story 1: Admin Login

**Title:**
_As an admin, I want to log into the portal with my username and password, so that I can manage the platform securely._

**Acceptance Criteria:**
1. The login page accepts a username and password.
2. On valid credentials, the admin is redirected to the admin dashboard.
3. On invalid credentials, an error message is shown and access is denied.

**Priority:** High
**Story Points:** 3
**Notes:**
- Passwords must be stored hashed, never in plain text.
- Consider locking the account after repeated failed login attempts.

---

## User Story 2: Admin Logout

**Title:**
_As an admin, I want to log out of the portal, so that I can protect system access._

**Acceptance Criteria:**
1. A logout option is visible on every admin page.
2. Logging out ends the session and invalidates the session token.
3. After logout, the admin is redirected to the login page and cannot reach admin pages with the browser's back button.

**Priority:** High
**Story Points:** 2
**Notes:**
- Sessions should also expire automatically after a period of inactivity.

---

## User Story 3: Add Doctor

**Title:**
_As an admin, I want to add doctors to the portal, so that they can manage their appointments and patients can book with them._

**Acceptance Criteria:**
1. The admin can open an "Add Doctor" form from the dashboard.
2. The form captures the doctor's name, specialty, email, phone number, password and available times.
3. On submit, the doctor is saved to the database and appears in the doctor list.

**Priority:** High
**Story Points:** 5
**Notes:**
- Reject the submission if a doctor with the same email already exists.
- Validate required fields and the email and phone formats.

---

## User Story 4: Delete Doctor Profile

**Title:**
_As an admin, I want to delete a doctor's profile from the portal, so that I can remove doctors who no longer practice at the clinic._

**Acceptance Criteria:**
1. Each doctor in the list has a delete option.
2. The admin is asked to confirm before the profile is deleted.
3. After deletion, the doctor no longer appears in the doctor list or in patient search results.

**Priority:** Medium
**Story Points:** 3
**Notes:**
- Decide how to handle the doctor's upcoming appointments (cancel them and notify patients, or block deletion until they are resolved).

---

## User Story 5: Monthly Appointment Statistics

**Title:**
_As an admin, I want to run a stored procedure in MySQL CLI to get the number of appointments per month, so that I can track usage statistics._

**Acceptance Criteria:**
1. A stored procedure exists in the MySQL database that returns the appointment count grouped by month.
2. The admin can run it from the MySQL CLI with a single `CALL` statement.
3. The output lists each month alongside its total number of appointments.

**Priority:** Medium
**Story Points:** 3
**Notes:**
- Optionally accept a year as a parameter to filter the results.
- Months with no appointments may return 0 or be omitted; document which.
