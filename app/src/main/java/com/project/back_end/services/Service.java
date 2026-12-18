package com.project.back_end.services;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Admin;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Shared service: token checks, admin and patient login, doctor filtering, and appointment/patient validation.
 */
@org.springframework.stereotype.Service
public class Service {

    private static final Logger log = LoggerFactory.getLogger(Service.class);
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private final TokenService tokenService;
    private final AdminRepository adminRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final DoctorService doctorService;
    private final PatientService patientService;

    public Service(TokenService tokenService,
                   AdminRepository adminRepository,
                   DoctorRepository doctorRepository,
                   PatientRepository patientRepository,
                   DoctorService doctorService,
                   PatientService patientService) {
        this.tokenService = tokenService;
        this.adminRepository = adminRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.doctorService = doctorService;
        this.patientService = patientService;
    }

    /**
     * Checks that the token is valid for the given role ("admin", "doctor" or "patient").
     * Valid: 200 OK with an empty map. Invalid or expired: 401 Unauthorized with "error" and "message" set.
     */
    public ResponseEntity<Map<String, String>> validateToken(String token, String user) {
        Map<String, String> response = new HashMap<>();
        if (!tokenService.validateToken(token, user)) {
            response.put("error", "Invalid or expired token");
            response.put("message", "Invalid or expired token");
            return new ResponseEntity<>(response, HttpStatus.UNAUTHORIZED);
        }
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /** Admin login: {"token": ...} on success, 401 for a wrong username or password, 500 on errors. */
    public ResponseEntity<Map<String, String>> validateAdmin(Admin receivedAdmin) {
        Map<String, String> response = new HashMap<>();
        try {
            Admin admin = adminRepository.findByUsername(receivedAdmin.getUsername());
            if (admin == null || admin.getPassword() == null
                    || !admin.getPassword().equals(receivedAdmin.getPassword())) {
                response.put("message", "Invalid username or password");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
            response.put("token", tokenService.generateToken(admin.getUsername()));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error validating admin login", e);
            response.put("message", "Internal server error during login");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Filters doctors by any combination of name, specialty and time ("AM"/"PM").
     * Empty values (or the text "null" that the frontend sends) count as "not given".
     * With no filters, all doctors are returned. Result: {"doctors": [...]}.
     */
    public Map<String, Object> filterDoctor(String name, String specialty, String time) {
        boolean hasName = isGiven(name);
        boolean hasSpecialty = isGiven(specialty);
        boolean hasTime = isGiven(time);

        if (hasName && hasSpecialty && hasTime) {
            return doctorService.filterDoctorsByNameSpecilityandTime(name, specialty, time);
        }
        if (hasName && hasSpecialty) {
            return doctorService.filterDoctorByNameAndSpecility(name, specialty);
        }
        if (hasName && hasTime) {
            return doctorService.filterDoctorByNameAndTime(name, time);
        }
        if (hasSpecialty && hasTime) {
            return doctorService.filterDoctorByTimeAndSpecility(specialty, time);
        }
        if (hasName) {
            return doctorService.findDoctorByName(name);
        }
        if (hasSpecialty) {
            return doctorService.filterDoctorBySpecility(specialty);
        }
        if (hasTime) {
            return doctorService.filterDoctorsByTime(time);
        }

        Map<String, Object> all = new HashMap<>();
        all.put("doctors", doctorService.getDoctors());
        return all;
    }

    /**
     * Checks the appointment time against the doctor's free slots on that date.
     * 1 = a free slot starts at that time, 0 = not available, -1 = doctor does not exist.
     */
    public int validateAppointment(Appointment appointment) {
        if (appointment.getDoctor() == null || appointment.getDoctor().getId() == null) {
            return -1;
        }
        Optional<Doctor> doctor = doctorRepository.findById(appointment.getDoctor().getId());
        if (doctor.isEmpty()) {
            return -1;
        }
        if (appointment.getAppointmentTime() == null) {
            return 0;
        }

        List<String> freeSlots = doctorService.getDoctorAvailability(
                doctor.get().getId(), appointment.getAppointmentTime().toLocalDate());
        String requestedStart = appointment.getAppointmentTime().toLocalTime().format(HH_MM);

        boolean matches = freeSlots.stream()
                .anyMatch(slot -> slot.split("-")[0].trim().equals(requestedStart));
        return matches ? 1 : 0;
    }

    /** true if no patient with this email or phone exists yet (so registration may go ahead). */
    public boolean validatePatient(Patient patient) {
        return patientRepository.findByEmailOrPhone(patient.getEmail(), patient.getPhone()) == null;
    }

    /** Patient login: {"token": ...} on success, 401 for a wrong email or password, 500 on errors. */
    public ResponseEntity<Map<String, String>> validatePatientLogin(Login login) {
        Map<String, String> response = new HashMap<>();
        try {
            Patient patient = patientRepository.findByEmail(login.getIdentifier());
            if (patient == null || patient.getPassword() == null
                    || !patient.getPassword().equals(login.getPassword())) {
                response.put("message", "Invalid email or password");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
            response.put("token", tokenService.generateToken(patient.getEmail()));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error validating patient login", e);
            response.put("message", "Internal server error during login");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Filters the logged-in patient's appointments by condition ("past"/"future") and/or doctor name.
     * With neither filter, returns all of the patient's appointments.
     */
    public ResponseEntity<Map<String, Object>> filterPatient(String condition, String name, String token) {
        Map<String, Object> response = new HashMap<>();
        try {
            String email = tokenService.extractIdentifier(token);
            Patient patient = patientRepository.findByEmail(email);
            if (patient == null) {
                response.put("message", "Patient not found");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            boolean hasCondition = isGiven(condition);
            boolean hasName = isGiven(name);

            if (hasCondition && hasName) {
                return patientService.filterByDoctorAndCondition(condition, name, patient.getId());
            }
            if (hasCondition) {
                return patientService.filterByCondition(condition, patient.getId());
            }
            if (hasName) {
                return patientService.filterByDoctor(name, patient.getId());
            }
            return patientService.getPatientAppointment(patient.getId(), token);
        } catch (Exception e) {
            log.error("Error filtering patient appointments", e);
            response.put("message", "Internal server error while filtering appointments");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /** A filter value counts as given unless it is null, blank, or the text "null". */
    private static boolean isGiven(String value) {
        return value != null && !value.isBlank() && !"null".equalsIgnoreCase(value.trim());
    }
}
