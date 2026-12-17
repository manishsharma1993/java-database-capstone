// adminDashboard.js
// Admin dashboard: lists all doctors, filters them by name / time / specialty,
// and adds new doctors through the "Add Doctor" modal.

import { openModal } from "./components/modals.js";
import { getDoctors, filterDoctors, saveDoctor } from "./services/doctorServices.js";
import { createDoctorCard } from "./components/doctorCard.js";

// "Add Doctor" lives in the header, which header.js renders before this module runs.
const addDocBtn = document.getElementById("addDocBtn");
if (addDocBtn) {
  addDocBtn.addEventListener("click", () => {
    openModal("addDoctor");
  });
}

document.addEventListener("DOMContentLoaded", () => {
  loadDoctorCards();
});

// Fetch every doctor and show them as cards.
async function loadDoctorCards() {
  try {
    const doctors = await getDoctors();
    renderDoctorCards(doctors);
  } catch (error) {
    console.error("Failed to load doctors:", error);
  }
}

// Search and filters
document.getElementById("searchBar").addEventListener("input", filterDoctorsOnChange);
document.getElementById("filterTime").addEventListener("change", filterDoctorsOnChange);
document.getElementById("filterSpecialty").addEventListener("change", filterDoctorsOnChange);

async function filterDoctorsOnChange() {
  // Read the current filters; empty values become null (no filter)
  const searchValue = document.getElementById("searchBar").value.trim();
  const timeValue = document.getElementById("filterTime").value;
  const specialtyValue = document.getElementById("filterSpecialty").value;

  const name = searchValue.length > 0 ? searchValue : null;
  const time = timeValue.length > 0 ? timeValue : null;
  const specialty = specialtyValue.length > 0 ? specialtyValue : null;

  try {
    const response = await filterDoctors(name, time, specialty);
    const doctors = response.doctors || [];

    if (doctors.length > 0) {
      renderDoctorCards(doctors);
    } else {
      document.getElementById("content").innerHTML = "<p>No doctors found with the given filters.</p>";
    }
  } catch (error) {
    console.error("Failed to filter doctors:", error);
    alert("An error occurred while filtering doctors.");
  }
}

// Replace the content area with one card per doctor.
export function renderDoctorCards(doctors) {
  const contentDiv = document.getElementById("content");
  contentDiv.innerHTML = "";

  doctors.forEach((doctor) => {
    contentDiv.appendChild(createDoctorCard(doctor));
  });
}

// Called by the modal's "Save" button (modals.js looks it up by name), so it must be global.
window.adminAddDoctor = async function () {
  // Step 1: collect the form values
  const name = document.getElementById("doctorName").value.trim();
  const specialty = document.getElementById("specialization").value;
  const email = document.getElementById("doctorEmail").value.trim();
  const password = document.getElementById("doctorPassword").value;
  const phone = document.getElementById("doctorPhone").value.trim();
  const availableTimes = Array.from(
    document.querySelectorAll('input[name="availability"]:checked')
  ).map((checkbox) => checkbox.value);

  if (!name || !specialty || !email || !password || !phone) {
    alert("Please fill in all fields.");
    return;
  }

  // Step 2: only a logged-in admin can add doctors
  const token = localStorage.getItem("token");
  if (!token) {
    alert("Your session has expired. Please log in again.");
    return;
  }

  // Step 3: send the new doctor to the backend
  const doctor = { name, specialty, email, password, phone, availableTimes };

  try {
    const { success, message } = await saveDoctor(doctor, token);
    if (success) {
      alert(message || "Doctor added successfully.");
      document.getElementById("modal").style.display = "none";
      await loadDoctorCards();
    } else {
      alert(message || "Failed to add doctor.");
    }
  } catch (error) {
    console.error("Error adding doctor:", error);
    alert("An error occurred while adding the doctor.");
  }
};
