package com.ikary.multidb.dto;

import jakarta.validation.constraints.NotNull;

/** Corpo di PUT /api/failover/simulation: true = simula il guasto del database principale. */
public record FailoverSimulationRequest(@NotNull Boolean primaryDown) {
}
