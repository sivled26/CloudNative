package com.example.redNorte.kafkaadmin.service;

import com.example.redNorte.kafkaadmin.dto.GrupoResponse;
import com.example.redNorte.kafkaadmin.exception.RecursoNoEncontradoException;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.ConsumerGroupDescription;
import org.apache.kafka.clients.admin.ListOffsetsResult.ListOffsetsResultInfo;
import org.apache.kafka.clients.admin.OffsetSpec;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.example.redNorte.kafkaadmin.service.KafkaFutures.esperar;

/** Inspeccion y mantenimiento de consumer groups. */
@Service
public class ConsumerGroupService {

    private final Admin admin;

    public ConsumerGroupService(Admin admin) {
        this.admin = admin;
    }

    public List<String> listar() {
        return esperar(admin.listConsumerGroups().all()).stream()
                .map(g -> g.groupId())
                .sorted()
                .toList();
    }

    public GrupoResponse obtener(String grupo) {
        ConsumerGroupDescription d = esperar(admin.describeConsumerGroups(List.of(grupo)).all()).get(grupo);
        Map<TopicPartition, OffsetAndMetadata> confirmados = offsetsConfirmados(grupo);

        if (d.members().isEmpty() && confirmados.isEmpty()) {
            throw new RecursoNoEncontradoException("El consumer group " + grupo + " no existe");
        }

        List<GrupoResponse.Miembro> miembros = d.members().stream()
                .map(m -> new GrupoResponse.Miembro(m.consumerId(), m.clientId(), m.host(),
                        m.assignment().topicPartitions().stream()
                                .map(tp -> tp.topic() + "-" + tp.partition())
                                .sorted()
                                .toList()))
                .toList();

        Map<TopicPartition, ListOffsetsResultInfo> finales = confirmados.isEmpty() ? Map.of()
                : esperar(admin.listOffsets(confirmados.keySet().stream()
                        .collect(Collectors.toMap(tp -> tp, tp -> OffsetSpec.latest()))).all());

        List<GrupoResponse.OffsetParticion> offsets = confirmados.entrySet().stream()
                .map(e -> {
                    long confirmado = e.getValue().offset();
                    long fin = finales.get(e.getKey()).offset();
                    return new GrupoResponse.OffsetParticion(e.getKey().topic(), e.getKey().partition(),
                            confirmado, fin, Math.max(0, fin - confirmado));
                })
                .sorted(Comparator.comparing(GrupoResponse.OffsetParticion::topico)
                        .thenComparingInt(GrupoResponse.OffsetParticion::particion))
                .toList();

        long lagTotal = offsets.stream().mapToLong(GrupoResponse.OffsetParticion::lag).sum();
        return new GrupoResponse(grupo, String.valueOf(d.groupState()), d.partitionAssignor(),
                d.coordinator() == null ? null : d.coordinator().id(), miembros, offsets, lagTotal);
    }

    /**
     * Reinicia los offsets de un grupo en un topico. Kafka solo lo permite si el grupo
     * no tiene consumidores conectados, por eso se valida antes.
     */
    public void reiniciarOffsets(String grupo, String topico, String posicion) {
        ConsumerGroupDescription d = esperar(admin.describeConsumerGroups(List.of(grupo)).all()).get(grupo);
        if (!d.members().isEmpty()) {
            throw new IllegalStateException("El grupo " + grupo + " tiene " + d.members().size()
                    + " consumidores activos: detenlos antes de reiniciar offsets");
        }
        TopicDescription t = esperar(admin.describeTopics(List.of(topico)).allTopicNames()).get(topico);
        OffsetSpec spec = "earliest".equals(posicion) ? OffsetSpec.earliest() : OffsetSpec.latest();

        Map<TopicPartition, OffsetSpec> pedir = new HashMap<>();
        t.partitions().forEach(p -> pedir.put(new TopicPartition(topico, p.partition()), spec));
        Map<TopicPartition, ListOffsetsResultInfo> destino = esperar(admin.listOffsets(pedir).all());

        Map<TopicPartition, OffsetAndMetadata> nuevos = destino.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> new OffsetAndMetadata(e.getValue().offset())));
        esperar(admin.alterConsumerGroupOffsets(grupo, nuevos).all());
    }

    /** Elimina un grupo vacio (Kafka rechaza con GroupNotEmptyException si tiene consumidores). */
    public void eliminar(String grupo) {
        esperar(admin.deleteConsumerGroups(List.of(grupo)).all());
    }

    private Map<TopicPartition, OffsetAndMetadata> offsetsConfirmados(String grupo) {
        Map<TopicPartition, OffsetAndMetadata> offsets =
                esperar(admin.listConsumerGroupOffsets(grupo).partitionsToOffsetAndMetadata());
        Map<TopicPartition, OffsetAndMetadata> limpios = new HashMap<>();
        offsets.forEach((tp, om) -> {
            if (om != null) {
                limpios.put(tp, om);
            }
        });
        return limpios;
    }
}
