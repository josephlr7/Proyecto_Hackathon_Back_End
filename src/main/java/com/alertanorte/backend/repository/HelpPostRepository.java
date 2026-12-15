package com.alertanorte.backend.repository;

import com.alertanorte.backend.model.HelpPost;
import com.alertanorte.backend.model.HelpPostStatus;
import com.alertanorte.backend.model.HelpPostType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface HelpPostRepository extends JpaRepository<HelpPost, Long> {

    Optional<HelpPost> findByClientUuid(String clientUuid);

    @Query("""
        SELECT h FROM HelpPost h
        WHERE (:postType IS NULL OR h.postType = :postType)
          AND (:status IS NULL OR h.status = :status)
          AND (:category IS NULL OR h.category = :category)
        ORDER BY h.createdAt DESC, h.id DESC
        """)
    List<HelpPost> findFiltered(
        @Param("postType") HelpPostType postType,
        @Param("status") HelpPostStatus status,
        @Param("category") String category
    );
}
