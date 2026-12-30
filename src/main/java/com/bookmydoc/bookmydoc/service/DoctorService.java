package com.bookmydoc.bookmydoc.service;

import com.bookmydoc.bookmydoc.dto.DoctorResponse;
import com.bookmydoc.bookmydoc.exception.ResourceNotFoundException;
import com.bookmydoc.bookmydoc.repository.DoctorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class DoctorService {

    private final DoctorRepository doctorRepository;

    public DoctorService(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    public List<DoctorResponse> getDoctors(String specialty) {
        var doctors = (specialty != null && !specialty.isBlank())
                ? doctorRepository.findBySpecialtyIgnoreCase(specialty.trim())
                : doctorRepository.findAll();

        return doctors.stream()
                .map(DoctorResponse::from)
                .toList();
    }

    public DoctorResponse getDoctorById(Long id) {
        return doctorRepository.findById(id)
                .map(DoctorResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + id));
    }
}

