package com.bookmydoc.bookmydoc.service;

import com.bookmydoc.bookmydoc.dto.AppointmentResponse;
import com.bookmydoc.bookmydoc.dto.BookAppointmentRequest;
import com.bookmydoc.bookmydoc.entity.Appointment;
import com.bookmydoc.bookmydoc.entity.AppointmentStatus;
import com.bookmydoc.bookmydoc.entity.Doctor;
import com.bookmydoc.bookmydoc.entity.Patient;
import com.bookmydoc.bookmydoc.exception.ResourceNotFoundException;
import com.bookmydoc.bookmydoc.exception.SlotAlreadyBookedException;
import com.bookmydoc.bookmydoc.repository.AppointmentRepository;
import com.bookmydoc.bookmydoc.repository.DoctorRepository;
import com.bookmydoc.bookmydoc.repository.PatientRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            DoctorRepository doctorRepository,
            PatientRepository patientRepository) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
    }

    @Transactional
    public AppointmentResponse bookAppointment(BookAppointmentRequest request) {
        if (!request.appointmentTime().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Appointment time must be in the future");
        }

        Doctor doctor = doctorRepository.findById(request.doctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + request.doctorId()));

        Patient patient = patientRepository.findById(request.patientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + request.patientId()));

        if (appointmentRepository.existsByDoctorIdAndAppointmentTimeAndStatus(
                doctor.getId(), request.appointmentTime(), AppointmentStatus.BOOKED)) {
            throw new SlotAlreadyBookedException("Doctor already has an appointment at this time");
        }

        try {
            Appointment appointment = new Appointment(doctor, patient, request.appointmentTime());
            Appointment saved = appointmentRepository.saveAndFlush(appointment);
            return AppointmentResponse.from(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new SlotAlreadyBookedException("Doctor already has an appointment at this time");
        }
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getAppointmentsByPatient(Long patientId) {
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient not found with id: " + patientId);
        }

        return appointmentRepository.findByPatientIdOrderByAppointmentTimeAsc(patientId).stream()
                .map(AppointmentResponse::from)
                .toList();
    }

    @Transactional
    public AppointmentResponse cancelAppointment(Long id) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found with id: " + id));

        appointment.cancel();
        return AppointmentResponse.from(appointment);
    }
}
