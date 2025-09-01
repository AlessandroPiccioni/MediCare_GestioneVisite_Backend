package com.example.mediCareBackend.service;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.example.mediCareBackend.model.Doctor;
import com.example.mediCareBackend.repository.DoctorRepository;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;

    public DoctorService(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    public Optional<Doctor> getDoctorByUserId(Long userId) {
        System.out.println("[DEBUG] Cercando il medico per user_id: " + userId);
        Optional<Doctor> doctor = doctorRepository.findByUserId(userId);
        if (doctor.isPresent()) {
            System.out.println("[DEBUG] Medico trovato: Nome file -> " + doctor.get().getNomeFile());
        } else {
            System.out.println("[DEBUG] Nessun medico trovato per user_id: " + userId);
        }
        return doctor;
    }
}
