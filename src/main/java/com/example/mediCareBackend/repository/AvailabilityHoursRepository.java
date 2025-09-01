package com.example.mediCareBackend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.example.mediCareBackend.model.AvailabilityHours;

@Repository
public interface AvailabilityHoursRepository extends JpaRepository<AvailabilityHours, Long> {
}
