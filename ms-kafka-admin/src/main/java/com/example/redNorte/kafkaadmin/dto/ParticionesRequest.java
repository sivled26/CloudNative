package com.example.redNorte.kafkaadmin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ParticionesRequest(
        @NotNull(message = "total es obligatorio")
        @Min(value = 1, message = "total debe ser al menos 1")
        @Max(value = 12, message = "total no puede superar 12")
        Integer total) {
}
