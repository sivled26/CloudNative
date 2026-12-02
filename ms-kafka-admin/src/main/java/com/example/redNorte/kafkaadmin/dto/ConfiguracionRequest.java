package com.example.redNorte.kafkaadmin.dto;

import java.util.List;
import java.util.Map;

/**
 * Cambio de configuracion de un topico.
 * establecer: claves y valores nuevos (por ejemplo {"retention.ms": "86400000"}).
 * restablecer: claves que vuelven al valor por defecto del broker.
 * Solo se aceptan las claves de TopicoService.CLAVES_PERMITIDAS.
 */
public record ConfiguracionRequest(Map<String, String> establecer, List<String> restablecer) {
}
