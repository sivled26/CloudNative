package com.example.redNorte.kafkaadmin.dto;

import java.util.List;

/** Estado de un consumer group: miembros, particiones asignadas y lag por particion. */
public record GrupoResponse(String grupo, String estado, String asignador, Integer coordinador,
                            List<Miembro> miembros, List<OffsetParticion> offsets, long lagTotal) {

    public record Miembro(String consumerId, String clientId, String host, List<String> particiones) {
    }

    public record OffsetParticion(String topico, int particion, long offsetConfirmado, long offsetFinal, long lag) {
    }
}
