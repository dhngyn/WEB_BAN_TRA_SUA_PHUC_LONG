package com.phuclong.repository;

import com.phuclong.entity.Supplier;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Truy cập bảng Suppliers. */
public interface SupplierRepository extends JpaRepository<Supplier, Integer> {

    List<Supplier> findAllByOrderBySupplierIdAsc();

    List<Supplier> findByIsActiveTrueOrderBySupplierNameAsc();
}
