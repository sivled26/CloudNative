package com.example.redNorte.kafkaadmin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Mueve los offsets de un grupo (sin consumidores activos) al inicio o al final de un topico. */
public record ResetOffsetsRequest(
        @NotBlank(message = "topico es obligatorio")
        String topico,

        @NotBlank(message = "posicion es obligatoria")
        @Pattern(regexp = "earliest|latest", message = "posicion debe ser earliest o latest")
        String posicion) {
}
