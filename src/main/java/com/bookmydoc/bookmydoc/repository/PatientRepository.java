package com.bookmydoc.bookmydoc.repository;

import com.bookmydoc.bookmydoc.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PatientRepository extends JpaRepository<Patient, Long> {
}
