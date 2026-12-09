package com.ikary.multidb.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Risposte di errore scritte dai filtri di Spring Security (401, 403, 503 al login).
 * I filtri lavorano PRIMA dei controller, quindi ApiExceptionHandler non li vede:
 * qui si produce a mano lo stesso formato ProblemDetail (RFC 9457) usato dal resto dell'API,
 * così il frontend legge sempre il campo "detail".
 */
final class SecurityResponses {

    private SecurityResponses() {
    }

    static void problem(HttpServletResponse response, HttpStatus status, String detail) throws IOException {
        response.setStatus(status.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/problem+json");
        response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"" + escape(status.getReasonPhrase())
                + "\",\"status\":" + status.value()
                + ",\"detail\":\"" + escape(detail) + "\"}");
    }

    private static String escape(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
