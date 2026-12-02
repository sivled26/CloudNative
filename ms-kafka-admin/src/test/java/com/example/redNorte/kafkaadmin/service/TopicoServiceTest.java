package com.example.redNorte.kafkaadmin.service;

import com.example.redNorte.kafkaadmin.dto.ConfiguracionRequest;
import com.example.redNorte.kafkaadmin.dto.TopicoRequest;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.CreateTopicsResult;
import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TopicoServiceTest {

    private final Admin admin = mock(Admin.class);
    private final TopicoService service = new TopicoService(admin);

    @Test
    @SuppressWarnings("unchecked")
    void crearEnviaParticionesReplicasYConfiguracion() {
        CreateTopicsResult resultado = mock(CreateTopicsResult.class, RETURNS_DEEP_STUBS);
        when(admin.createTopics(any(Collection.class))).thenReturn(resultado);
        when(resultado.all()).thenReturn(org.apache.kafka.common.KafkaFuture.completedFuture(null));

        service.crear(new TopicoRequest("pagos.eventos", 3, (short) 2, 86400000L, "delete"));

        ArgumentCaptor<Collection<NewTopic>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(admin).createTopics(captor.capture());
        NewTopic topico = captor.getValue().iterator().next();
        assertThat(topico.name()).isEqualTo("pagos.eventos");
        assertThat(topico.numPartitions()).isEqualTo(3);
        assertThat(topico.replicationFactor()).isEqualTo((short) 2);
        assertThat(topico.configs()).containsEntry("retention.ms", "86400000")
                .containsEntry("cleanup.policy", "delete");
    }

    @Test
    void modificarConfiguracionRechazaClavesNoPermitidas() {
        assertThatThrownBy(() -> service.modificarConfiguracion("pedidos.eventos",
                new ConfiguracionRequest(Map.of("unclean.leader.election.enable", "true"), null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no permitida");
        verifyNoInteractions(admin);
    }

    @Test
    void modificarConfiguracionRechazaCleanupPolicyInvalida() {
        assertThatThrownBy(() -> service.modificarConfiguracion("pedidos.eventos",
                new ConfiguracionRequest(Map.of("cleanup.policy", "borrar"), null)))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(admin);
    }

    @Test
    void modificarConfiguracionRechazaPeticionVacia() {
        assertThatThrownBy(() -> service.modificarConfiguracion("pedidos.eventos",
                new ConfiguracionRequest(Map.of(), List.of())))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(admin);
    }
}
