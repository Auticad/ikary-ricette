package com.ikary.multidb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body di POST /api/chat. Il limite di 500 caratteri tiene basso il costo di ogni richiesta. */
public record ChatRequest(
        @NotBlank
        @Size(max = 500, message = "massimo 500 caratteri")
        String message) {
}
