package com.erp.warehouse.repo;

import com.erp.warehouse.domain.InternalReturn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InternalReturnRepository extends JpaRepository<InternalReturn, Long> {
}
