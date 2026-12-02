package com.example.redNorte.kafkaadmin.service;

import com.example.redNorte.kafkaadmin.dto.ConfiguracionRequest;
import com.example.redNorte.kafkaadmin.dto.TopicoRequest;
import com.example.redNorte.kafkaadmin.dto.TopicoResponse;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AlterConfigOp;
import org.apache.kafka.clients.admin.ConfigEntry;
import org.apache.kafka.clients.admin.Config;
import org.apache.kafka.clients.admin.NewPartitions;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.common.Node;
import org.apache.kafka.common.config.ConfigResource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.example.redNorte.kafkaadmin.service.KafkaFutures.esperar;

@Service
public class TopicoService {

    /** Configuraciones de topico que se pueden consultar y modificar desde la API. */
    public static final List<String> CLAVES_PERMITIDAS = List.of(
            "cleanup.policy", "retention.ms", "retention.bytes", "min.insync.replicas",
            "segment.ms", "max.message.bytes", "min.cleanable.dirty.ratio", "delete.retention.ms");

    private static final Set<String> POLITICAS = Set.of("delete", "compact", "compact,delete", "delete,compact");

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
        for (String clave : CLAVES_PERMITIDAS) {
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

    /**
     * Modifica la configuracion de un topico existente con incrementalAlterConfigs:
     * SET para las claves de "establecer" y DELETE (volver al default) para "restablecer".
     */
    public TopicoResponse modificarConfiguracion(String nombre, ConfiguracionRequest req) {
        Map<String, String> establecer = req.establecer() == null ? Map.of() : req.establecer();
        List<String> restablecer = req.restablecer() == null ? List.of() : req.restablecer();
        if (establecer.isEmpty() && restablecer.isEmpty()) {
            throw new IllegalArgumentException("Indica al menos una clave en establecer o restablecer");
        }

        Collection<AlterConfigOp> operaciones = new ArrayList<>();
        establecer.forEach((clave, valor) -> {
            validarClave(clave);
            validarValor(clave, valor);
            operaciones.add(new AlterConfigOp(new ConfigEntry(clave, valor), AlterConfigOp.OpType.SET));
        });
        for (String clave : restablecer) {
            validarClave(clave);
            operaciones.add(new AlterConfigOp(new ConfigEntry(clave, ""), AlterConfigOp.OpType.DELETE));
        }

        // describeTopics primero: si el topico no existe, Kafka responde UnknownTopicOrPartitionException (404)
        esperar(admin.describeTopics(List.of(nombre)).allTopicNames());
        ConfigResource recurso = new ConfigResource(ConfigResource.Type.TOPIC, nombre);
        esperar(admin.incrementalAlterConfigs(Map.of(recurso, operaciones)).all());
        return obtener(nombre);
    }

    private void validarClave(String clave) {
        if (!CLAVES_PERMITIDAS.contains(clave)) {
            throw new IllegalArgumentException("Clave no permitida: " + clave + ". Permitidas: " + CLAVES_PERMITIDAS);
        }
    }

    private void validarValor(String clave, String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El valor de " + clave + " no puede estar vacio");
        }
        if (clave.equals("cleanup.policy")) {
            if (!POLITICAS.contains(valor)) {
                throw new IllegalArgumentException("cleanup.policy debe ser delete, compact o compact,delete");
            }
            return;
        }
        try {
            double numero = Double.parseDouble(valor);
            if (numero < -1) {
                throw new IllegalArgumentException(clave + " no puede ser menor que -1");
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(clave + " debe ser numerico");
        }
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
}
