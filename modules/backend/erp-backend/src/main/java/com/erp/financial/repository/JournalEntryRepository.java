package com.erp.financial.repository;

import com.erp.financial.entity.JournalEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, Long> {
    Optional<JournalEntry> findByReferenceTypeAndReferenceId(String referenceType, Long referenceId);
}
