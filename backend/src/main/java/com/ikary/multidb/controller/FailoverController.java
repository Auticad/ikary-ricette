package com.ikary.multidb.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ikary.multidb.dto.FailoverSimulationRequest;
import com.ikary.multidb.dto.FailoverStatusDto;
import com.ikary.multidb.service.PrimaryHealth;

import jakarta.validation.Valid;

/** Stato del failover e interruttore per simulare il guasto del database principale (usato da fetch-ikary). */
@RestController
@RequestMapping("/api/failover")
public class FailoverController {

    private final PrimaryHealth health;

    public FailoverController(PrimaryHealth health) {
        this.health = health;
    }

    @GetMapping
    public FailoverStatusDto status() {
        return currentStatus();
    }

    /** {"primaryDown": true} simula il guasto; {"primaryDown": false} lo ripristina. */
    @PutMapping("/simulation")
    public FailoverStatusDto simulate(@Valid @RequestBody FailoverSimulationRequest request) {
        health.setSimulatedFailure(request.primaryDown());
        return currentStatus();
    }

    private FailoverStatusDto currentStatus() {
        return new FailoverStatusDto(
                health.isSimulatedFailure(), health.isUsable(), health.activeOrigin().name());
    }
}
