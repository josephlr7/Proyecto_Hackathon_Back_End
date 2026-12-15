package com.alertanorte.backend.repository;

import com.alertanorte.backend.model.Incident;
import com.alertanorte.backend.model.IncidentSeverity;
import com.alertanorte.backend.model.IncidentStatus;
import com.alertanorte.backend.model.IncidentType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IncidentRepository extends JpaRepository<Incident, Long> {

    Optional<Incident> findByClientUuid(String clientUuid);

    @Query("""
        SELECT i FROM Incident i
        WHERE i.type = :type
          AND i.createdAt >= :since
          AND i.status <> com.alertanorte.backend.model.IncidentStatus.ATENDIDO
          AND i.status <> com.alertanorte.backend.model.IncidentStatus.DESCARTADO
        ORDER BY i.createdAt DESC
        """)
    List<Incident> findActiveByTypeSince(
        @Param("type") IncidentType type,
        @Param("since") LocalDateTime since
    );

    @Query("""
        SELECT i FROM Incident i
        WHERE (:type IS NULL OR i.type = :type)
          AND (:severity IS NULL OR i.severity = :severity)
          AND (
            (:status IS NOT NULL AND i.status = :status)
            OR (:status IS NULL AND (:includeDiscarded = true OR i.status <> com.alertanorte.backend.model.IncidentStatus.DESCARTADO))
          )
        ORDER BY i.createdAt DESC, i.id DESC
        """)
    List<Incident> findFiltered(
        @Param("type") IncidentType type,
        @Param("severity") IncidentSeverity severity,
        @Param("status") IncidentStatus status,
        @Param("includeDiscarded") boolean includeDiscarded
    );
}
