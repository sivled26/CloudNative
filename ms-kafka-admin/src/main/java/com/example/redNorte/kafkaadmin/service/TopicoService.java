package com.example.redNorte.kafkaadmin.service;

import com.example.redNorte.kafkaadmin.dto.TopicoRequest;
import com.example.redNorte.kafkaadmin.dto.TopicoResponse;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.Config;
import org.apache.kafka.clients.admin.NewPartitions;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.common.KafkaFuture;
import org.apache.kafka.common.Node;
import org.apache.kafka.common.config.ConfigResource;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

@Service
public class TopicoService {

    private final Admin admin;

    public TopicoService(Admin admin) {
        this.admin = admin;
    }

    public List<String> listar() {
        return esperar(admin.listTopics().names()).stream().sorted().toList();
    }

    public TopicoResponse obtener(String nombre) {
        TopicDescription descripcion = esperar(admin.describeTopics(List.of(nombre)).allTopicNames()).get(nombre);
        ConfigResource recurso = new ConfigResource(ConfigResource.Type.TOPIC, nombre);
        Config config = esperar(admin.describeConfigs(List.of(recurso)).all()).get(recurso);

        Map<String, String> valores = new LinkedHashMap<>();
        for (String clave : List.of("cleanup.policy", "retention.ms", "min.insync.replicas")) {
            if (config.get(clave) != null) {
                valores.put(clave, config.get(clave).value());
            }
        }
        List<TopicoResponse.Particion> particiones = descripcion.partitions().stream()
                .map(p -> new TopicoResponse.Particion(
                        p.partition(),
                        p.leader() == null ? null : p.leader().id(),
                        p.replicas().stream().map(Node::id).toList(),
                        p.isr().stream().map(Node::id).toList()))
                .toList();
        return new TopicoResponse(nombre, particiones, valores);
    }

    public void crear(TopicoRequest req) {
        Map<String, String> config = new HashMap<>();
        if (req.retentionMs() != null) {
            config.put("retention.ms", String.valueOf(req.retentionMs()));
        }
        if (req.cleanupPolicy() != null) {
            config.put("cleanup.policy", req.cleanupPolicy());
        }
        NewTopic topico = new NewTopic(req.nombre(), req.particiones().intValue(), req.replicas().shortValue())
                .configs(config);
        esperar(admin.createTopics(List.of(topico)).all());
    }

    /** Kafka solo permite aumentar particiones, nunca reducirlas. */
    public void aumentarParticiones(String nombre, int total) {
        esperar(admin.createPartitions(Map.of(nombre, NewPartitions.increaseTo(total))).all());
    }

    public void eliminar(String nombre) {
        esperar(admin.deleteTopics(List.of(nombre)).all());
    }

    public List<String> brokers() {
        return esperar(admin.describeCluster().nodes()).stream()
                .map(n -> n.id() + " - " + n.host() + ":" + n.port())
                .sorted()
                .toList();
    }

    private <T> T esperar(KafkaFuture<T> futuro) {
        try {
            return futuro.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Operacion interrumpida", e);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException causa) {
                throw causa;
            }
            throw new IllegalStateException(e.getCause());
        }
    }
}
