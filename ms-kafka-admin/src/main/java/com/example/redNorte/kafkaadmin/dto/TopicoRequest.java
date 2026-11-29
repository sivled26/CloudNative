package com.example.redNorte.kafkaadmin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TopicoRequest(
        @NotBlank(message = "El nombre del topico es obligatorio")
        @Size(max = 249, message = "El nombre no puede superar 249 caracteres")
        @Pattern(regexp = "^[A-Za-z0-9._-]*$",
                message = "El nombre solo puede tener letras, numeros, punto, guion y guion bajo")
        String nombre,

        @NotNull(message = "particiones es obligatorio")
        @Min(value = 1, message = "particiones debe ser al menos 1")
        @Max(value = 12, message = "particiones no puede superar 12")
        Integer particiones,

        @NotNull(message = "replicas es obligatorio")
        @Min(value = 1, message = "replicas debe ser al menos 1")
        @Max(value = 2, message = "el cluster tiene 2 brokers: replicas maximo 2")
        Short replicas,

        @Min(value = 1000, message = "retentionMs debe ser al menos 1000")
        Long retentionMs,

        @Pattern(regexp = "delete|compact", message = "cleanupPolicy debe ser delete o compact")
        String cleanupPolicy) {
}
