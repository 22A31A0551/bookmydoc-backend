package com.bookmydoc.bookmydoc.repository;

import com.bookmydoc.bookmydoc.entity.Appointment;
import com.bookmydoc.bookmydoc.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    boolean existsByDoctorIdAndAppointmentTimeAndStatus(
            Long doctorId,
            LocalDateTime appointmentTime,
            AppointmentStatus status
    );

    @EntityGraph(attributePaths = {"doctor", "patient"})
    List<Appointment> findByPatientIdOrderByAppointmentTimeAsc(Long patientId);
}
