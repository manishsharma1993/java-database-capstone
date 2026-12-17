package com.project.back_end.repo;

import com.project.back_end.models.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {

    // Returns the patient with this email, or null if none exists.
    Patient findByEmail(String email);

    // Returns the patient matching either the email or the phone number.
    Patient findByEmailOrPhone(String email, String phone);
}
