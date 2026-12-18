package com.project.back_end.controllers;

import com.project.back_end.models.Appointment;
import com.project.back_end.services.AppointmentService;
import com.project.back_end.services.Service;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * Appointment endpoints: doctors list their day; patients book, update and cancel.
 */
@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private Service service;

    /** The logged-in doctor's appointments on a date; patientName "null" means no name filter. */
    @GetMapping("/{date}/{patientName}/{token}")
    public ResponseEntity<?> getAppointments(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                             @PathVariable String patientName,
                                             @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "doctor");
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        return ResponseEntity.ok(appointmentService.getAppointment(patientName, date, token));
    }

    /** Books an appointment (patient only) if the doctor has a free slot at that time. */
    @PostMapping("/{token}")
    public ResponseEntity<Map<String, String>> bookAppointment(@Valid @RequestBody Appointment appointment,
                                                               @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "patient");
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }

        Map<String, String> response = new HashMap<>();
        int valid = service.validateAppointment(appointment);
        if (valid == -1) {
            response.put("message", "Invalid doctor id");
            return ResponseEntity.badRequest().body(response);
        }
        if (valid == 0) {
            response.put("message", "Appointment already booked or not in the doctor's available times");
            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
        }

        if (appointmentService.bookAppointment(appointment) == 1) {
            response.put("message", "Appointment booked successfully");
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        }
        response.put("message", "Internal server error while booking the appointment");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    /** Updates an appointment (patient only; the service checks it is their own). */
    @PutMapping("/{token}")
    public ResponseEntity<Map<String, String>> updateAppointment(@Valid @RequestBody Appointment appointment,
                                                                 @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "patient");
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        return appointmentService.updateAppointment(appointment);
    }

    /** Cancels an appointment (patient only; the service checks it is their own). */
    @DeleteMapping("/{id}/{token}")
    public ResponseEntity<Map<String, String>> cancelAppointment(@PathVariable long id,
                                                                 @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "patient");
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        return appointmentService.cancelAppointment(id, token);
    }
}
