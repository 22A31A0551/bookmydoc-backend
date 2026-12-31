package com.bookmydoc.bookmydoc.dto;

import com.bookmydoc.bookmydoc.entity.Appointment;
import com.bookmydoc.bookmydoc.entity.AppointmentStatus;

import java.time.LocalDateTime;

public record AppointmentResponse(
        Long id,
        Long doctorId,
        String doctorName,
        String doctorSpecialty,
        Long patientId,
        String patientName,
        LocalDateTime appointmentTime,
        AppointmentStatus status,
        LocalDateTime createdAt
) {
    public static AppointmentResponse from(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getDoctor().getId(),
                appointment.getDoctor().getName(),
                appointment.getDoctor().getSpecialty(),
                appointment.getPatient().getId(),
                appointment.getPatient().getName(),
                appointment.getAppointmentTime(),
                appointment.getStatus(),
                appointment.getCreatedAt()
        );
    }
}
