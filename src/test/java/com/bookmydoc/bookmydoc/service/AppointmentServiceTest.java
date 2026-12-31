package com.bookmydoc.bookmydoc.service;

import com.bookmydoc.bookmydoc.dto.AppointmentResponse;
import com.bookmydoc.bookmydoc.dto.BookAppointmentRequest;
import com.bookmydoc.bookmydoc.entity.Appointment;
import com.bookmydoc.bookmydoc.entity.AppointmentStatus;
import com.bookmydoc.bookmydoc.entity.Doctor;
import com.bookmydoc.bookmydoc.entity.Patient;
import com.bookmydoc.bookmydoc.exception.SlotAlreadyBookedException;
import com.bookmydoc.bookmydoc.repository.AppointmentRepository;
import com.bookmydoc.bookmydoc.repository.DoctorRepository;
import com.bookmydoc.bookmydoc.repository.PatientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private PatientRepository patientRepository;

    @InjectMocks
    private AppointmentService appointmentService;

    @Test
    void bookAppointment_shouldSucceed_whenSlotIsAvailable() {
        LocalDateTime futureTime = LocalDateTime.now().plusDays(2);
        Doctor doctor = new Doctor("Dr. Ananya Sharma", "Cardiology", BigDecimal.valueOf(800), 12);
        Patient patient = new Patient("Aarav Reddy", "9876543210", "aarav@example.com");
        BookAppointmentRequest request = new BookAppointmentRequest(1L, 1L, futureTime);

        when(doctorRepository.findById(1L)).thenReturn(Optional.of(doctor));
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
        when(appointmentRepository.existsByDoctorIdAndAppointmentTimeAndStatus(
                any(), any(), any())).thenReturn(false);
        when(appointmentRepository.saveAndFlush(any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AppointmentResponse response = appointmentService.bookAppointment(request);

        assertEquals(AppointmentStatus.BOOKED, response.status());
        assertEquals("Dr. Ananya Sharma", response.doctorName());
        assertEquals("Aarav Reddy", response.patientName());
        assertEquals(futureTime, response.appointmentTime());
        verify(appointmentRepository).saveAndFlush(any(Appointment.class));
    }

    @Test
    void bookAppointment_shouldThrowSlotAlreadyBooked_whenSlotAlreadyTaken() {
        LocalDateTime futureTime = LocalDateTime.now().plusDays(2);
        Doctor doctor = new Doctor("Dr. Ananya Sharma", "Cardiology", BigDecimal.valueOf(800), 12);
        Patient patient = new Patient("Aarav Reddy", "9876543210", "aarav@example.com");
        BookAppointmentRequest request = new BookAppointmentRequest(1L, 1L, futureTime);

        when(doctorRepository.findById(1L)).thenReturn(Optional.of(doctor));
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
        when(appointmentRepository.existsByDoctorIdAndAppointmentTimeAndStatus(
                any(), any(), any())).thenReturn(true);

        assertThrows(SlotAlreadyBookedException.class,
                () -> appointmentService.bookAppointment(request));
        verify(appointmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void bookAppointment_shouldThrowSlotAlreadyBooked_whenConcurrentInsertViolatesConstraint() {
        LocalDateTime futureTime = LocalDateTime.now().plusDays(2);
        Doctor doctor = new Doctor("Dr. Ananya Sharma", "Cardiology", BigDecimal.valueOf(800), 12);
        Patient patient = new Patient("Aarav Reddy", "9876543210", "aarav@example.com");
        BookAppointmentRequest request = new BookAppointmentRequest(1L, 1L, futureTime);

        when(doctorRepository.findById(1L)).thenReturn(Optional.of(doctor));
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
        when(appointmentRepository.existsByDoctorIdAndAppointmentTimeAndStatus(
                any(), any(), any())).thenReturn(false);
        when(appointmentRepository.saveAndFlush(any(Appointment.class)))
                .thenThrow(new DataIntegrityViolationException("uq_doctor_active_appointment"));

        assertThrows(SlotAlreadyBookedException.class,
                () -> appointmentService.bookAppointment(request));
    }

    @Test
    void bookAppointment_shouldThrowIllegalArgument_whenTimeIsInThePast() {
        LocalDateTime pastTime = LocalDateTime.now().minusDays(1);
        BookAppointmentRequest request = new BookAppointmentRequest(1L, 1L, pastTime);

        assertThrows(IllegalArgumentException.class,
                () -> appointmentService.bookAppointment(request));
        verify(appointmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void cancelAppointment_shouldMarkAsCancelled_whenFound() {
        Doctor doctor = new Doctor("Dr. Ananya Sharma", "Cardiology", BigDecimal.valueOf(800), 12);
        Patient patient = new Patient("Aarav Reddy", "9876543210", "aarav@example.com");
        Appointment appointment = new Appointment(doctor, patient, LocalDateTime.now().plusDays(1));

        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(appointment));

        AppointmentResponse response = appointmentService.cancelAppointment(10L);

        assertEquals(AppointmentStatus.CANCELLED, response.status());
    }
}
