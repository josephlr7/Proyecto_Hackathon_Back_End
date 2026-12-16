package com.alertanorte.backend.repository;

import com.alertanorte.backend.model.MedicineResource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MedicineResourceRepository extends JpaRepository<MedicineResource, Long> {
    List<MedicineResource> findAllByOrderByReferencePricePenAscIdAsc();
}
