package com.alertanorte.backend.repository;

import com.alertanorte.backend.model.IncidentComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IncidentCommentRepository extends JpaRepository<IncidentComment, Long> {
    List<IncidentComment> findByIncidentIdOrderByCreatedAtAscIdAsc(Long incidentId);
    Optional<IncidentComment> findByClientUuid(String clientUuid);
}
