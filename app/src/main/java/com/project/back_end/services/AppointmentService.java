package com.project.back_end.services;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Booking, updating, cancelling and listing appointments.
 */
@org.springframework.stereotype.Service
public class AppointmentService {

    private static final Logger log = LoggerFactory.getLogger(AppointmentService.class);

    private final AppointmentRepository appointmentRepository;
    private final Service service;
    private final TokenService tokenService;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              Service service,
                              TokenService tokenService,
                              PatientRepository patientRepository,
                              DoctorRepository doctorRepository) {
        this.appointmentRepository = appointmentRepository;
        this.service = service;
        this.tokenService = tokenService;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
    }

    /** Saves a new appointment. Returns 1 on success, 0 on error. */
    @Transactional
    public int bookAppointment(Appointment appointment) {
        try {
            appointmentRepository.save(appointment);
            return 1;
        } catch (Exception e) {
            log.error("Error booking appointment", e);
            return 0;
        }
    }

    /**
     * Updates an existing appointment after checking that it exists, belongs to the same patient,
     * and that the doctor is free at the new time.
     */
    @Transactional
    public ResponseEntity<Map<String, String>> updateAppointment(Appointment appointment) {
        Map<String, String> response = new HashMap<>();
        try {
            if (appointment.getId() == null) {
                response.put("message", "Appointment ID is required");
                return ResponseEntity.badRequest().body(response);
            }

            Optional<Appointment> found = appointmentRepository.findById(appointment.getId());
            if (found.isEmpty()) {
                response.put("message", "Appointment not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
            Appointment existing = found.get();

            // Only the patient who booked the appointment may change it.
            Long existingPatientId = existing.getPatient() != null ? existing.getPatient().getId() : null;
            Long requestPatientId = appointment.getPatient() != null ? appointment.getPatient().getId() : null;
            if (!Objects.equals(existingPatientId, requestPatientId)) {
                response.put("message", "You can only update your own appointments");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            // Only re-check availability when the doctor or time actually changes;
            // otherwise the appointment's own booking would make its slot look taken.
            Long existingDoctorId = existing.getDoctor() != null ? existing.getDoctor().getId() : null;
            Long requestDoctorId = appointment.getDoctor() != null ? appointment.getDoctor().getId() : null;
            boolean slotChanged = !Objects.equals(existingDoctorId, requestDoctorId)
                    || !Objects.equals(existing.getAppointmentTime(), appointment.getAppointmentTime());

            if (slotChanged) {
                int check = service.validateAppointment(appointment);
                if (check == -1) {
                    response.put("message", "Invalid doctor ID");
                    return ResponseEntity.badRequest().body(response);
                }
                if (check == 0) {
                    response.put("message", "Appointment time is not available");
                    return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
                }
            }

            appointmentRepository.save(appointment);
            response.put("message", "Appointment updated successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error updating appointment", e);
            response.put("message", "Internal server error while updating the appointment");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /** Cancels (deletes) an appointment, but only for the patient who booked it. */
    @Transactional
    public ResponseEntity<Map<String, String>> cancelAppointment(long id, String token) {
        Map<String, String> response = new HashMap<>();
        try {
            Optional<Appointment> found = appointmentRepository.findById(id);
            if (found.isEmpty()) {
                response.put("message", "Appointment not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
            Appointment appointment = found.get();

            String email = tokenService.extractIdentifier(token);
            Patient patient = patientRepository.findByEmail(email);
            if (patient == null || appointment.getPatient() == null
                    || !Objects.equals(patient.getId(), appointment.getPatient().getId())) {
                response.put("message", "You can only cancel your own appointments");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            appointmentRepository.delete(appointment);
            response.put("message", "Appointment cancelled successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error cancelling appointment {}", id, e);
            response.put("message", "Internal server error while cancelling the appointment");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * The logged-in doctor's appointments on one date, optionally filtered by patient name.
     * Returns {"appointments": [AppointmentDTO...]}.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getAppointment(String pname, LocalDate date, String token) {
        Map<String, Object> result = new HashMap<>();

        String email = tokenService.extractIdentifier(token);
        Doctor doctor = doctorRepository.findByEmail(email);
        if (doctor == null) {
            result.put("appointments", List.of());
            result.put("message", "Doctor not found");
            return result;
        }

        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.atTime(LocalTime.MAX);

        boolean hasName = pname != null && !pname.isBlank() && !"null".equalsIgnoreCase(pname);
        List<Appointment> appointments = hasName
                ? appointmentRepository.findByDoctorIdAndPatient_NameContainingIgnoreCaseAndAppointmentTimeBetween(
                        doctor.getId(), pname.trim(), start, end)
                : appointmentRepository.findByDoctorIdAndAppointmentTimeBetween(doctor.getId(), start, end);

        result.put("appointments", appointments.stream()
                .sorted((a, b) -> a.getAppointmentTime().compareTo(b.getAppointmentTime()))
                .map(AppointmentService::toDTO)
                .toList());
        return result;
    }

    /** Sets an appointment's status (0 = scheduled, 1 = completed). */
    @Transactional
    public void changeStatus(long id, int status) {
        appointmentRepository.updateStatus(status, id);
    }

    /** Flattens an Appointment entity into the DTO sent to the frontend. */
    static AppointmentDTO toDTO(Appointment a) {
        Doctor d = a.getDoctor();
        Patient p = a.getPatient();
        return new AppointmentDTO(
                a.getId(),
                d != null ? d.getId() : null,
                d != null ? d.getName() : null,
                p != null ? p.getId() : null,
                p != null ? p.getName() : null,
                p != null ? p.getEmail() : null,
                p != null ? p.getPhone() : null,
                p != null ? p.getAddress() : null,
                a.getAppointmentTime(),
                a.getStatus());
    }
}
