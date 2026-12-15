package com.alertanorte.backend.repository;

import com.alertanorte.backend.model.MedicineOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MedicineOrderRepository extends JpaRepository<MedicineOrder, Long> {
    List<MedicineOrder> findAllByOrderByCreatedAtDesc();
}
