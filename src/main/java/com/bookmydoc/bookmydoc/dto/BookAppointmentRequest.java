package com.bookmydoc.bookmydoc.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record BookAppointmentRequest(
        @NotNull(message = "doctorId is required")
        Long doctorId,

        @NotNull(message = "patientId is required")
        Long patientId,

        @NotNull(message = "appointmentTime is required")
        @Future(message = "appointmentTime must be in the future")
        LocalDateTime appointmentTime
) {
}
