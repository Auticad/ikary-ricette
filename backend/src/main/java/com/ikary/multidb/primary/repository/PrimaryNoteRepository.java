package com.ikary.multidb.primary.repository;

import com.ikary.multidb.primary.entity.PrimaryNote;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrimaryNoteRepository extends JpaRepository<PrimaryNote, Long> {
}
