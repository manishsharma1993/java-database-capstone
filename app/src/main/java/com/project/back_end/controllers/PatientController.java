package com.project.back_end.controllers;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Patient;
import com.project.back_end.services.PatientService;
import com.project.back_end.services.Service;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * Patient endpoints: signup, login, own details, and appointment lists/filters.
 */
@RestController
@RequestMapping("/patient")
public class PatientController {

    @Autowired
    private PatientService patientService;

    @Autowired
    private Service service;

    /** The logged-in patient's details: {"patient": {...}}. */
    @GetMapping("/{token}")
    public ResponseEntity<?> getPatient(@PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "patient");
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        return patientService.getPatientDetails(token);
    }

    /** Patient signup. 409 if the email or phone is already registered. */
    @PostMapping
    public ResponseEntity<Map<String, String>> createPatient(@Valid @RequestBody Patient patient) {
        Map<String, String> response = new HashMap<>();
        if (!service.validatePatient(patient)) {
            response.put("message", "Patient with email id or phone no already exist");
            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
        }
        if (patientService.createPatient(patient) == 1) {
            response.put("message", "Signup successful");
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        }
        response.put("message", "Internal server error");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    /** Patient login: {"email": ..., "password": ...} returns {"token": ...} or 401. */
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody Login login) {
        return service.validatePatientLogin(login);
    }

    /** A patient's own appointments: {"appointments": [...]}. */
    @GetMapping("/{id}/{token}")
    public ResponseEntity<?> getPatientAppointment(@PathVariable Long id, @PathVariable String token) {
        return getPatientAppointment(id, "patient", token);
    }

    /**
     * Same list, also used by the doctor's patient-record page, which calls this with user = "doctor".
     * A patient may only see their own appointments; a doctor may see any patient's.
     */
    @GetMapping("/{id}/{user}/{token}")
    public ResponseEntity<?> getPatientAppointment(@PathVariable Long id,
                                                   @PathVariable String user,
                                                   @PathVariable String token) {
        if (!"patient".equals(user) && !"doctor".equals(user)) {
            return ResponseEntity.badRequest().body(Map.of("message", "user must be patient or doctor"));
        }
        ResponseEntity<Map<String, String>> check = service.validateToken(token, user);
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        return "doctor".equals(user)
                ? patientService.getAppointmentsForPatient(id)
                : patientService.getPatientAppointment(id, token);
    }

    /** Filters the logged-in patient's appointments; send "null" for an unused filter. */
    @GetMapping("/filter/{condition}/{name}/{token}")
    public ResponseEntity<?> filterPatientAppointment(@PathVariable String condition,
                                                      @PathVariable String name,
                                                      @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "patient");
        if (!check.getStatusCode().is2xxSuccessful()) {
            return check;
        }
        return service.filterPatient(condition, name, token);
    }
}
