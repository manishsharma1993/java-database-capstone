// header.js
// Renders the header at the top of every page. The buttons shown depend on the
// user's role (admin, doctor, patient, loggedPatient) and whether they have a login token.

const LOGO_HTML = `
  <div class="logo-section">
    <a href="/" class="logo-link">
      <img src="/assets/images/logo/logo.png" alt="Hospital CMS Logo" class="logo-img">
      <span class="logo-title">Hospital CMS</span>
    </a>
  </div>`;

function renderHeader() {
  const headerDiv = document.getElementById("header");
  if (!headerDiv) return;

  // On the home page (role selection) start a fresh session and show only the logo.
  const path = window.location.pathname;
  if (path.endsWith("/") || path.endsWith("/index.html")) {
    localStorage.removeItem("userRole");
    localStorage.removeItem("token");
    headerDiv.innerHTML = `<header class="header">${LOGO_HTML}</header>`;
    return;
  }

  const role = localStorage.getItem("userRole");
  const token = localStorage.getItem("token");

  // Roles that require a login must have a token; otherwise the session is invalid.
  if ((role === "loggedPatient" || role === "admin" || role === "doctor") && !token) {
    localStorage.removeItem("userRole");
    alert("Session expired or invalid login. Please log in again.");
    window.location.href = "/";
    return;
  }

  let headerContent = `<header class="header">${LOGO_HTML}<nav>`;

  if (role === "admin") {
    // The "Add Doctor" click is handled in adminDashboard.js, which opens the modal.
    headerContent += `
      <button id="addDocBtn" class="adminBtn">Add Doctor</button>
      <a href="#" id="logoutLink">Logout</a>`;
  } else if (role === "doctor") {
    headerContent += `
      <button id="doctorHome" class="adminBtn">Home</button>
      <a href="#" id="logoutLink">Logout</a>`;
  } else if (role === "patient") {
    // Login / Sign Up clicks open modals; patientDashboard.js attaches those listeners.
    headerContent += `
      <button id="patientLogin" class="adminBtn">Login</button>
      <button id="patientSignup" class="adminBtn">Sign Up</button>`;
  } else if (role === "loggedPatient") {
    headerContent += `
      <button id="home" class="adminBtn">Home</button>
      <button id="patientAppointments" class="adminBtn">Appointments</button>
      <a href="#" id="logoutPatientLink">Logout</a>`;
  }

  headerContent += `</nav></header>`;

  headerDiv.innerHTML = headerContent;
  attachHeaderButtonListeners();
}

// The buttons were created dynamically, so listeners are attached after they are inserted.
// Each lookup is checked because not every button exists for every role.
function attachHeaderButtonListeners() {
  const logoutLink = document.getElementById("logoutLink");
  if (logoutLink) {
    logoutLink.addEventListener("click", (e) => {
      e.preventDefault();
      logout();
    });
  }

  const logoutPatientLink = document.getElementById("logoutPatientLink");
  if (logoutPatientLink) {
    logoutPatientLink.addEventListener("click", (e) => {
      e.preventDefault();
      logoutPatient();
    });
  }

  const doctorHome = document.getElementById("doctorHome");
  if (doctorHome) {
    doctorHome.addEventListener("click", () => selectRole("doctor"));
  }

  const home = document.getElementById("home");
  if (home) {
    home.addEventListener("click", () => {
      window.location.href = "/pages/loggedPatientDashboard.html";
    });
  }

  const appointments = document.getElementById("patientAppointments");
  if (appointments) {
    appointments.addEventListener("click", () => {
      window.location.href = "/pages/patientAppointments.html";
    });
  }
}

// Admin and doctor logout: clear the whole session and return to role selection.
function logout() {
  localStorage.removeItem("token");
  localStorage.removeItem("userRole");
  window.location.href = "/";
}

// Patient logout: drop the token but stay a (not logged-in) patient,
// so the dashboard shows Login / Sign Up again.
function logoutPatient() {
  localStorage.removeItem("token");
  localStorage.setItem("userRole", "patient");
  window.location.href = "/pages/patientDashboard.html";
}

renderHeader();
