package com.ikary.multidb.secondary.repository;

import com.ikary.multidb.secondary.entity.SecondaryNote;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SecondaryNoteRepository extends JpaRepository<SecondaryNote, Long> {
}
