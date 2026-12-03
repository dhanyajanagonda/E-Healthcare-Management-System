package com.ehealthcare.repository;

import com.ehealthcare.entity.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

    List<Subscription> findByPatientId(Long patientId);

    void deleteByPatientId(Long patientId);
}
