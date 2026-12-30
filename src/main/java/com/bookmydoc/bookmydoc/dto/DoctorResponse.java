package com.bookmydoc.bookmydoc.dto;

import com.bookmydoc.bookmydoc.entity.Doctor;

import java.math.BigDecimal;

public record DoctorResponse(
        Long id,
        String name,
        String specialty,
        BigDecimal consultationFee,
        Integer experienceYears
) {
    public static DoctorResponse from(Doctor doctor) {
        return new DoctorResponse(
                doctor.getId(),
                doctor.getName(),
                doctor.getSpecialty(),
                doctor.getConsultationFee(),
                doctor.getExperienceYears()
        );
    }
}
