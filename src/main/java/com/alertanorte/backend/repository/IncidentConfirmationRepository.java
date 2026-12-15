package com.alertanorte.backend.repository;

import com.alertanorte.backend.model.IncidentConfirmation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IncidentConfirmationRepository extends JpaRepository<IncidentConfirmation, Long> {
    Optional<IncidentConfirmation> findByClientUuid(String clientUuid);
    boolean existsByIncidentIdAndDeviceId(Long incidentId, String deviceId);
}
