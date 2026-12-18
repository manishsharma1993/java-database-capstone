package com.project.back_end.services;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.PatientRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Patient registration, details, and the patient's own appointments (with filters).
 */
@org.springframework.stereotype.Service
public class PatientService {

    private static final Logger log = LoggerFactory.getLogger(PatientService.class);

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final TokenService tokenService;

    public PatientService(PatientRepository patientRepository,
                          AppointmentRepository appointmentRepository,
                          TokenService tokenService) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.tokenService = tokenService;
    }

    /** Saves a new patient. Returns 1 on success, 0 on error. */
    @Transactional
    public int createPatient(Patient patient) {
        try {
            patientRepository.save(patient);
            return 1;
        } catch (Exception e) {
            log.error("Error creating patient", e);
            return 0;
        }
    }

    /**
     * All appointments of the patient, but only if the token belongs to that same patient.
     * Returns {"appointments": [AppointmentDTO...]}, or 401 if the token is for someone else.
     */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getPatientAppointment(Long id, String token) {
        Map<String, Object> response = new HashMap<>();
        try {
            String email = tokenService.extractIdentifier(token);
            Patient patient = patientRepository.findByEmail(email);
            if (patient == null || !Objects.equals(patient.getId(), id)) {
                response.put("message", "Unauthorized");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            response.put("appointments", toDTOs(appointmentRepository.findByPatientId(id)));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error fetching appointments for patient {}", id, e);
            response.put("message", "Internal server error while fetching appointments");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * All appointments of a patient, without the ownership check. Only for callers already
     * validated as a doctor (the doctor's patient-record page).
     */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getAppointmentsForPatient(Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            response.put("appointments", toDTOs(appointmentRepository.findByPatientId(id)));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error fetching appointments for patient {}", id, e);
            response.put("message", "Internal server error while fetching appointments");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /** The patient's "past" (status 1) or "future" (status 0) appointments. */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByCondition(String condition, Long id) {
        Map<String, Object> response = new HashMap<>();
        Integer status = statusFor(condition);
        if (status == null) {
            response.put("message", "Invalid condition: use 'past' or 'future'");
            return ResponseEntity.badRequest().body(response);
        }
        try {
            List<Appointment> appointments =
                    appointmentRepository.findByPatient_IdAndStatusOrderByAppointmentTimeAsc(id, status);
            response.put("appointments", toDTOs(appointments));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error filtering appointments by condition", e);
            response.put("message", "Internal server error while filtering appointments");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /** The patient's appointments with doctors whose name contains the given text. */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByDoctor(String name, Long patientId) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<Appointment> appointments = appointmentRepository.filterByDoctorNameAndPatientId(name, patientId);
            response.put("appointments", toDTOs(appointments));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error filtering appointments by doctor", e);
            response.put("message", "Internal server error while filtering appointments");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /** The patient's appointments filtered by doctor name and "past"/"future". */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByDoctorAndCondition(String condition, String name, long patientId) {
        Map<String, Object> response = new HashMap<>();
        Integer status = statusFor(condition);
        if (status == null) {
            response.put("message", "Invalid condition: use 'past' or 'future'");
            return ResponseEntity.badRequest().body(response);
        }
        try {
            List<Appointment> appointments =
                    appointmentRepository.filterByDoctorNameAndPatientIdAndStatus(name, patientId, status);
            response.put("appointments", toDTOs(appointments));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error filtering appointments by doctor and condition", e);
            response.put("message", "Internal server error while filtering appointments");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /** The logged-in patient's details: {"patient": {...}} (password is never serialized). */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getPatientDetails(String token) {
        Map<String, Object> response = new HashMap<>();
        try {
            String email = tokenService.extractIdentifier(token);
            Patient patient = patientRepository.findByEmail(email);
            if (patient == null) {
                response.put("message", "Patient not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
            response.put("patient", patient);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error fetching patient details", e);
            response.put("message", "Internal server error while fetching patient details");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /** "past" -> 1 (completed), "future" -> 0 (scheduled), anything else -> null. */
    private static Integer statusFor(String condition) {
        if (condition == null) return null;
        return switch (condition.trim().toLowerCase()) {
            case "past" -> 1;
            case "future" -> 0;
            default -> null;
        };
    }

    private static List<AppointmentDTO> toDTOs(List<Appointment> appointments) {
        return appointments.stream().map(AppointmentService::toDTO).toList();
    }
}
