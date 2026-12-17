// doctorDashboard.js
// Doctor dashboard: shows the doctor's appointments for a chosen date as a patient table,
// with a search by patient name.

import { getAllAppointments } from "./services/appointmentRecordService.js";
import { createPatientRow } from "./components/patientRows.js";

// Today's date as YYYY-MM-DD in the user's local time zone
// (toISOString() would use UTC and can give yesterday's or tomorrow's date).
function todayLocal() {
  const now = new Date();
  const month = String(now.getMonth() + 1).padStart(2, "0");
  const day = String(now.getDate()).padStart(2, "0");
  return `${now.getFullYear()}-${month}-${day}`;
}

const tableBody = document.getElementById("patientTableBody");
const datePicker = document.getElementById("datePicker");
let selectedDate = todayLocal();
const token = localStorage.getItem("token");
let patientName = null;

datePicker.value = selectedDate;

// Search by patient name; the backend expects the string "null" when there is no search.
document.getElementById("searchBar").addEventListener("input", (event) => {
  const value = event.target.value.trim();
  patientName = value.length > 0 ? value : "null";
  loadAppointments();
});

// "Today's Appointments" resets the date to today.
document.getElementById("todayButton").addEventListener("click", () => {
  selectedDate = todayLocal();
  datePicker.value = selectedDate;
  loadAppointments();
});

// Any other date from the picker.
datePicker.addEventListener("change", (event) => {
  selectedDate = event.target.value;
  loadAppointments();
});

// Shows a single message across the whole table.
function showMessageRow(message) {
  tableBody.innerHTML = `<tr><td colspan="5" class="noPatientRecord">${message}</td></tr>`;
}

async function loadAppointments() {
  try {
    // Step 1: fetch appointments for the selected date and (optional) patient name
    const response = await getAllAppointments(selectedDate, patientName ?? "null", token);
    const appointments = (response && response.appointments) || [];

    // Step 2: clear the table
    tableBody.innerHTML = "";

    // Step 3: nothing to show
    if (appointments.length === 0) {
      showMessageRow(selectedDate === todayLocal()
        ? "No Appointments found for today."
        : `No Appointments found for ${selectedDate}.`);
      return;
    }

    // Step 4: one row per appointment
    appointments.forEach((appointment) => {
      // Supports both a flat appointment DTO (patientName, ...) and a nested patient object.
      const p = appointment.patient || {};
      const patient = {
        id: appointment.patientId ?? p.id,
        name: appointment.patientName ?? p.name,
        phone: appointment.patientPhone ?? p.phone,
        email: appointment.patientEmail ?? p.email
      };
      const doctorId = appointment.doctorId ?? (appointment.doctor && appointment.doctor.id);
      tableBody.appendChild(createPatientRow(patient, appointment.id, doctorId));
    });
  } catch (error) {
    // Step 5: fallback message
    console.error("Error loading appointments:", error);
    showMessageRow("Error loading appointments. Try again later.");
  }
}

document.addEventListener("DOMContentLoaded", () => {
  if (typeof renderContent === "function") renderContent();
  loadAppointments();
});
