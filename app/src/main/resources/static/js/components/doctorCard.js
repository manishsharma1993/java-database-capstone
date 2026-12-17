// doctorCard.js
// Builds a reusable card showing one doctor's details, with action buttons that depend on the user's role:
//   admin         -> Delete
//   patient       -> Book Now (asks the patient to log in first)
//   loggedPatient -> Book Now (opens the booking overlay)

import { getPatientData } from "../services/patientServices.js";

// deleteDoctor (doctorServices.js) and showBookingOverlay (loggedPatient.js) are loaded only when a
// button is clicked. Importing them up front would also run loggedPatient.js's page-load code on
// every dashboard that shows doctor cards, and would fail until deleteDoctor is implemented.
async function deleteDoctor(id, token) {
  const services = await import("../services/doctorServices.js");
  return services.deleteDoctor(id, token);
}

async function showBookingOverlay(e, doctor, patient) {
  const loggedPatient = await import("../loggedPatient.js");
  return loggedPatient.showBookingOverlay(e, doctor, patient);
}

export function createDoctorCard(doctor) {
  const card = document.createElement("div");
  card.classList.add("doctor-card");

  const role = localStorage.getItem("userRole");

  // ---- Doctor info ----
  const infoDiv = document.createElement("div");
  infoDiv.classList.add("doctor-info");

  const name = document.createElement("h3");
  name.textContent = doctor.name;

  const specialization = document.createElement("p");
  specialization.textContent = `Specialty: ${doctor.specialty ?? "N/A"}`;

  const email = document.createElement("p");
  email.textContent = `Email: ${doctor.email ?? "N/A"}`;

  const availability = document.createElement("p");
  const times = Array.isArray(doctor.availableTimes) ? doctor.availableTimes : [];
  availability.textContent = `Available: ${times.length ? times.join(", ") : "No slots listed"}`;

  infoDiv.appendChild(name);
  infoDiv.appendChild(specialization);
  infoDiv.appendChild(email);
  infoDiv.appendChild(availability);

  // ---- Action buttons ----
  const actionsDiv = document.createElement("div");
  actionsDiv.classList.add("card-actions");

  if (role === "admin") {
    const removeBtn = document.createElement("button");
    removeBtn.textContent = "Delete";

    removeBtn.addEventListener("click", async () => {
      if (!confirm(`Delete Dr. ${doctor.name}? This cannot be undone.`)) return;

      const token = localStorage.getItem("token");
      if (!token) {
        alert("Your session has expired. Please log in again.");
        window.location.href = "/";
        return;
      }

      try {
        const result = await deleteDoctor(doctor.id, token);
        if (result && result.success) {
          alert(result.message || "Doctor deleted successfully.");
          card.remove();
        } else {
          alert((result && result.message) || "Failed to delete doctor.");
        }
      } catch (error) {
        console.error("Error deleting doctor:", error);
        alert("An error occurred while deleting the doctor.");
      }
    });

    actionsDiv.appendChild(removeBtn);
  } else if (role === "patient") {
    const bookNow = document.createElement("button");
    bookNow.textContent = "Book Now";
    bookNow.addEventListener("click", () => {
      alert("Patient needs to login first.");
    });
    actionsDiv.appendChild(bookNow);
  } else if (role === "loggedPatient") {
    const bookNow = document.createElement("button");
    bookNow.textContent = "Book Now";
    bookNow.addEventListener("click", async (e) => {
      const token = localStorage.getItem("token");
      if (!token) {
        alert("Session expired. Please log in again.");
        window.location.href = "/pages/patientDashboard.html";
        return;
      }

      try {
        const patientData = await getPatientData(token);
        await showBookingOverlay(e, doctor, patientData);
      } catch (error) {
        console.error("Error starting booking:", error);
        alert("Could not start booking. Please try again.");
      }
    });
    actionsDiv.appendChild(bookNow);
  }

  card.appendChild(infoDiv);
  card.appendChild(actionsDiv);

  return card;
}
