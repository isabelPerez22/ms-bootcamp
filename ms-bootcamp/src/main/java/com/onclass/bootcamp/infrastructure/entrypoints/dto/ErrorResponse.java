package com.onclass.bootcamp.infrastructure.entrypoints.dto;

import java.time.Instant;

public record ErrorResponse(String code, String message, Instant timestamp) {
}
