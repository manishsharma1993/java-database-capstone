package com.project.back_end.models;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * A prescription issued during an appointment, stored in the MongoDB "prescriptions" collection.
 * Links back to the MySQL appointment through appointmentId.
 */
@Document(collection = "prescriptions")
public class Prescription {

    // MongoDB _id; generated automatically as an ObjectId and exposed as a String.
    @Id
    private String id;

    @NotNull(message = "patient name cannot be null")
    @Size(min = 3, max = 100, message = "patient name must be between 3 and 100 characters")
    private String patientName;

    // ID of the Appointment (MySQL) this prescription was issued in.
    @NotNull(message = "appointment ID cannot be null")
    private Long appointmentId;

    @NotNull(message = "medication cannot be null")
    @Size(min = 3, max = 100, message = "medication must be between 3 and 100 characters")
    private String medication;

    @NotNull(message = "dosage cannot be null")
    @Size(min = 3, max = 20, message = "dosage must be between 3 and 20 characters")
    private String dosage;

    // Optional.
    @Size(max = 200, message = "doctor notes cannot exceed 200 characters")
    private String doctorNotes;

    // ---- Optional extra details ----

    @Min(value = 0, message = "refill count cannot be negative")
    private Integer refillCount;

    @Size(max = 100, message = "pharmacy name cannot exceed 100 characters")
    private String pharmacyName;

    // No-argument constructor used by Spring Data when reading documents.
    public Prescription() {
    }

    public Prescription(String patientName, Long appointmentId, String medication, String dosage, String doctorNotes) {
        this.patientName = patientName;
        this.appointmentId = appointmentId;
        this.medication = medication;
        this.dosage = dosage;
        this.doctorNotes = doctorNotes;
    }

    // ---- Getters and setters ----

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(Long appointmentId) {
        this.appointmentId = appointmentId;
    }

    public String getMedication() {
        return medication;
    }

    public void setMedication(String medication) {
        this.medication = medication;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public String getDoctorNotes() {
        return doctorNotes;
    }

    public void setDoctorNotes(String doctorNotes) {
        this.doctorNotes = doctorNotes;
    }

    public Integer getRefillCount() {
        return refillCount;
    }

    public void setRefillCount(Integer refillCount) {
        this.refillCount = refillCount;
    }

    public String getPharmacyName() {
        return pharmacyName;
    }

    public void setPharmacyName(String pharmacyName) {
        this.pharmacyName = pharmacyName;
    }
}
