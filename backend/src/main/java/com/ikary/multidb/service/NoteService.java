package com.ikary.multidb.service;

import com.ikary.multidb.primary.entity.PrimaryNote;
import com.ikary.multidb.primary.repository.PrimaryNoteRepository;
import com.ikary.multidb.secondary.entity.SecondaryNote;
import com.ikary.multidb.secondary.repository.SecondaryNoteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mostra come scegliere il database nei servizi.
 *
 * - @Transactional senza argomenti usa il transaction manager @Primary (database principale).
 * - Per il database secondario va indicato il transaction manager per nome.
 *
 * Attenzione: le due transazioni sono indipendenti. Non esiste atomicita' tra i due database
 * (servirebbe una transazione distribuita XA/JTA, che qui non e' configurata).
 */
@Service
public class NoteService {

    private final PrimaryNoteRepository primaryRepository;
    private final SecondaryNoteRepository secondaryRepository;

    public NoteService(PrimaryNoteRepository primaryRepository, SecondaryNoteRepository secondaryRepository) {
        this.primaryRepository = primaryRepository;
        this.secondaryRepository = secondaryRepository;
    }

    @Transactional
    public PrimaryNote addToPrimary(String text) {
        return primaryRepository.save(new PrimaryNote(text));
    }

    @Transactional(transactionManager = "secondaryTransactionManager")
    public SecondaryNote addToSecondary(String text) {
        return secondaryRepository.save(new SecondaryNote(text));
    }

    @Transactional(readOnly = true)
    public long countPrimary() {
        return primaryRepository.count();
    }

    @Transactional(transactionManager = "secondaryTransactionManager", readOnly = true)
    public long countSecondary() {
        return secondaryRepository.count();
    }
}
