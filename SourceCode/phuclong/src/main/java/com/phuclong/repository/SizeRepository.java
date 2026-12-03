package com.phuclong.repository;

import com.phuclong.entity.Size;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Truy cập bảng Sizes. */
public interface SizeRepository extends JpaRepository<Size, Integer> {

    List<Size> findByIsActiveTrueOrderBySortOrderAscSizeIdAsc();

    List<Size> findAllByOrderBySortOrderAscSizeIdAsc();

    boolean existsBySizeNameIgnoreCase(String sizeName);

    boolean existsBySizeNameIgnoreCaseAndSizeIdNot(String sizeName, Integer sizeId);
}
