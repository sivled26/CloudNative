package com.example.redNorte.notificaciones.kafka;

/** Mensaje que nunca se podra procesar: va directo a la DLT, sin reintentos. */
public class EventoInvalidoException extends RuntimeException {

    public EventoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
