package com.ikary.multidb.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

/** Body di PUT /api/customers/{id}/pantry. Lista vuota = svuota la dispensa. */
public record PantryUpdateRequest(@NotNull List<@NotNull Long> ingredientIds) {
}
