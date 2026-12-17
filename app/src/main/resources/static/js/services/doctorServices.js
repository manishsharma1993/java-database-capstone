// doctorServices.js
// All API calls for doctor data. Pages call these functions instead of using fetch() directly.

import { API_BASE_URL } from "../config/config.js";

const DOCTOR_API = API_BASE_URL + "/doctor";

// Turns an optional filter value into a URL path segment.
// Empty or missing values are sent as "null", which the backend treats as "no filter".
function pathParam(value) {
  return encodeURIComponent(value === null || value === undefined || value === "" ? "null" : value);
}

// GET all doctors. Returns an array (empty if anything goes wrong) so callers can always loop over it.
export async function getDoctors() {
  try {
    // Step 1: request the full doctor list
    const response = await fetch(DOCTOR_API);
    if (!response.ok) {
      console.error("getDoctors failed:", response.status, response.statusText);
      return [];
    }

    // Step 2: read the doctors array from the JSON body
    const data = await response.json();
    return Array.isArray(data.doctors) ? data.doctors : [];
  } catch (error) {
    console.error("Error fetching doctors:", error);
    return [];
  }
}

// DELETE a doctor (admin only). Returns { success, message }.
export async function deleteDoctor(id, token) {
  try {
    // Step 1: the doctor id and admin token go in the URL path
    const response = await fetch(`${DOCTOR_API}/${encodeURIComponent(id)}/${encodeURIComponent(token)}`, {
      method: "DELETE"
    });

    // Step 2: report the server's result
    const data = await response.json().catch(() => ({}));
    return {
      success: response.ok,
      message: data.message || (response.ok ? "Doctor deleted successfully." : "Failed to delete doctor.")
    };
  } catch (error) {
    console.error("Error deleting doctor:", error);
    return { success: false, message: "An error occurred while deleting the doctor." };
  }
}

// POST a new doctor (admin only). Returns { success, message }.
export async function saveDoctor(doctor, token) {
  try {
    // Step 1: send the doctor as JSON, with the admin token in the URL path
    const response = await fetch(`${DOCTOR_API}/${encodeURIComponent(token)}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(doctor)
    });

    // Step 2: report the server's result
    const data = await response.json().catch(() => ({}));
    return {
      success: response.ok,
      message: data.message || (response.ok ? "Doctor added successfully." : "Failed to add doctor.")
    };
  } catch (error) {
    console.error("Error saving doctor:", error);
    return { success: false, message: "An error occurred while saving the doctor." };
  }
}

// GET doctors matching a name, time (AM/PM) and specialty. Any of them may be null.
// Returns an object with a `doctors` array (empty if nothing matched or the request failed).
export async function filterDoctors(name, time, specialty) {
  try {
    // Step 1: each filter is a path segment; missing ones are sent as "null"
    const url = `${DOCTOR_API}/filter/${pathParam(name)}/${pathParam(time)}/${pathParam(specialty)}`;
    const response = await fetch(url);

    // Step 2: return the matching doctors, or an empty list on failure
    if (response.ok) {
      const data = await response.json();
      return { ...data, doctors: Array.isArray(data.doctors) ? data.doctors : [] };
    }
    console.error("Failed to filter doctors:", response.status, response.statusText);
    return { doctors: [] };
  } catch (error) {
    console.error("Error filtering doctors:", error);
    alert("Something went wrong while filtering doctors.");
    return { doctors: [] };
  }
}
