package com.example.mediCareBackend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.example.mediCareBackend.model.Payment;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
}
