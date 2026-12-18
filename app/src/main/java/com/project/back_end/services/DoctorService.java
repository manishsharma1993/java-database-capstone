package com.project.back_end.services;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Doctor management: availability, saving, updating, deleting, login and searching.
 */
@org.springframework.stereotype.Service
public class DoctorService {

    private static final Logger log = LoggerFactory.getLogger(DoctorService.class);
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final TokenService tokenService;

    public DoctorService(DoctorRepository doctorRepository,
                         AppointmentRepository appointmentRepository,
                         TokenService tokenService) {
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.tokenService = tokenService;
    }

    /**
     * The doctor's time slots (such as "09:00-10:00") that are not yet booked on the given date.
     * A slot counts as booked when an appointment starts at the slot's start time.
     */
    @Transactional(readOnly = true)
    public List<String> getDoctorAvailability(Long doctorId, LocalDate date) {
        Doctor doctor = doctorRepository.findById(doctorId).orElse(null);
        if (doctor == null || doctor.getAvailableTimes() == null) {
            return List.of();
        }

        List<Appointment> appointments = appointmentRepository.findByDoctorIdAndAppointmentTimeBetween(
                doctorId, date.atStartOfDay(), date.atTime(LocalTime.MAX));

        Set<String> bookedStarts = appointments.stream()
                .map(a -> a.getAppointmentTime().toLocalTime().format(HH_MM))
                .collect(Collectors.toSet());

        return doctor.getAvailableTimes().stream()
                .filter(slot -> !bookedStarts.contains(slotStart(slot)))
                .toList();
    }

    /** Saves a new doctor. 1 = saved, -1 = a doctor with this email already exists, 0 = error. */
    @Transactional
    public int saveDoctor(Doctor doctor) {
        try {
            if (doctorRepository.findByEmail(doctor.getEmail()) != null) {
                return -1;
            }
            doctorRepository.save(doctor);
            return 1;
        } catch (Exception e) {
            log.error("Error saving doctor", e);
            return 0;
        }
    }

    /** Updates an existing doctor. 1 = updated, -1 = not found, 0 = error. */
    @Transactional
    public int updateDoctor(Doctor doctor) {
        try {
            Doctor existing = doctor.getId() == null ? null : doctorRepository.findById(doctor.getId()).orElse(null);
            if (existing == null) {
                return -1;
            }
            // The password is never sent back to the browser, so an update usually arrives without one:
            // keep the stored password instead of overwriting it with null.
            if (doctor.getPassword() == null || doctor.getPassword().isBlank()) {
                doctor.setPassword(existing.getPassword());
            }
            doctorRepository.save(doctor);
            return 1;
        } catch (Exception e) {
            log.error("Error updating doctor", e);
            return 0;
        }
    }

    /** All doctors, with their available times loaded. */
    @Transactional(readOnly = true)
    public List<Doctor> getDoctors() {
        return doctorRepository.findAll();
    }

    /** Deletes a doctor and all their appointments. 1 = deleted, -1 = not found, 0 = error. */
    @Transactional
    public int deleteDoctor(long id) {
        try {
            if (!doctorRepository.existsById(id)) {
                return -1;
            }
            appointmentRepository.deleteAllByDoctorId(id);
            doctorRepository.deleteById(id);
            return 1;
        } catch (Exception e) {
            log.error("Error deleting doctor {}", id, e);
            return 0;
        }
    }

    /** Checks a doctor's email and password; returns {"token": ...} or 401 with a message. */
    public ResponseEntity<Map<String, String>> validateDoctor(Login login) {
        Map<String, String> response = new HashMap<>();
        try {
            Doctor doctor = doctorRepository.findByEmail(login.getIdentifier());
            if (doctor == null || doctor.getPassword() == null
                    || !doctor.getPassword().equals(login.getPassword())) {
                response.put("message", "Invalid email or password");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
            response.put("token", tokenService.generateToken(doctor.getEmail()));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error validating doctor login", e);
            response.put("message", "Internal server error during login");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /** Doctors whose name contains the given text. */
    @Transactional(readOnly = true)
    public Map<String, Object> findDoctorByName(String name) {
        return doctorsResult(doctorRepository.findByNameLike(name));
    }

    /** Doctors matching name and specialty, available in the AM or PM. */
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorsByNameSpecilityandTime(String name, String specialty, String amOrPm) {
        List<Doctor> doctors = doctorRepository.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(name, specialty);
        return doctorsResult(filterDoctorByTime(doctors, amOrPm));
    }

    /** Doctors matching name, available in the AM or PM. */
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByNameAndTime(String name, String amOrPm) {
        List<Doctor> doctors = doctorRepository.findByNameLike(name);
        return doctorsResult(filterDoctorByTime(doctors, amOrPm));
    }

    /** Doctors matching name and specialty. */
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByNameAndSpecility(String name, String specilty) {
        return doctorsResult(doctorRepository.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(name, specilty));
    }

    /** Doctors with the specialty, available in the AM or PM. */
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByTimeAndSpecility(String specilty, String amOrPm) {
        List<Doctor> doctors = doctorRepository.findBySpecialtyIgnoreCase(specilty);
        return doctorsResult(filterDoctorByTime(doctors, amOrPm));
    }

    /** Doctors with the specialty. */
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorBySpecility(String specilty) {
        return doctorsResult(doctorRepository.findBySpecialtyIgnoreCase(specilty));
    }

    /** All doctors available in the AM or PM. */
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorsByTime(String amOrPm) {
        return doctorsResult(filterDoctorByTime(doctorRepository.findAll(), amOrPm));
    }

    /**
     * Keeps doctors who are available at the requested time. The time can be:
     * - "AM" or "PM": at least one slot starting before 12:00 (AM) or at/after 12:00 (PM);
     * - an exact slot such as "09:00-10:00" (or just its start, "09:00"): that slot is in the doctor's list.
     * Any other value leaves the list unfiltered.
     */
    private List<Doctor> filterDoctorByTime(List<Doctor> doctors, String time) {
        if (time == null || time.isBlank()) {
            return doctors;
        }
        String wanted = time.trim().toUpperCase();

        if (wanted.equals("AM") || wanted.equals("PM")) {
            boolean wantAm = wanted.equals("AM");
            return doctors.stream()
                    .filter(d -> d.getAvailableTimes() != null && d.getAvailableTimes().stream()
                            .anyMatch(slot -> {
                                try {
                                    int hour = LocalTime.parse(slotStart(slot), HH_MM).getHour();
                                    return wantAm ? hour < 12 : hour >= 12;
                                } catch (Exception e) {
                                    return false; // ignore malformed slots
                                }
                            }))
                    .toList();
        }

        if (wanted.matches("\\d{2}:\\d{2}(-\\d{2}:\\d{2})?")) {
            String wantedStart = slotStart(wanted);
            return doctors.stream()
                    .filter(d -> d.getAvailableTimes() != null && d.getAvailableTimes().stream()
                            .anyMatch(slot -> wanted.contains("-")
                                    ? slot.replace(" ", "").equals(wanted)
                                    : slotStart(slot).equals(wantedStart)))
                    .toList();
        }

        return doctors;
    }

    /** "09:00-10:00" -> "09:00" */
    private static String slotStart(String slot) {
        return slot.split("-")[0].trim();
    }

    private static Map<String, Object> doctorsResult(List<Doctor> doctors) {
        Map<String, Object> result = new HashMap<>();
        result.put("doctors", doctors);
        return result;
    }
}
