package com.alertanorte.backend.repository;

import com.alertanorte.backend.model.MedicineResource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MedicineResourceRepository extends JpaRepository<MedicineResource, Long> {

    @Query("""
        SELECT m FROM MedicineResource m
        WHERE (:category IS NULL OR m.category = :category)
          AND (:district IS NULL OR LOWER(m.district) LIKE LOWER(CONCAT('%', :district, '%')))
          AND (:q IS NULL OR LOWER(m.name) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(m.pharmacyName) LIKE LOWER(CONCAT('%', :q, '%')))
        ORDER BY m.referencePricePen ASC, m.id ASC
        """)
    List<MedicineResource> search(
        @Param("q") String q,
        @Param("category") String category,
        @Param("district") String district
    );
}
