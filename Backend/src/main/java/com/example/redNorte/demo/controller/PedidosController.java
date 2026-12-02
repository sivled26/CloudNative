package com.example.redNorte.demo.controller;

import com.example.redNorte.demo.config.RolesPermisos;
import com.example.redNorte.demo.dto.PedidoDtos.CambiarEstadoRequest;
import com.example.redNorte.demo.dto.PedidoDtos.CrearPedidoRequest;
import com.example.redNorte.demo.dto.PedidoDtos.PedidoDto;
import com.example.redNorte.demo.dto.PedidoDtos.ResumenDto;
import com.example.redNorte.demo.service.PedidoPublisher;
import com.example.redNorte.demo.service.PedidoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pedidos y seguimiento.
 *
 * POST  /api/pedidos               cliente: compra lo que hay en su carrito
 * GET   /api/pedidos/mios          cliente: sus pedidos con su seguimiento
 * GET   /api/pedidos/{id}          dueño, ADMIN o SUPERVISOR: un pedido
 * GET   /api/pedidos               ADMIN o SUPERVISOR: todos los pedidos
 * GET   /api/pedidos/resumen       ADMIN o SUPERVISOR: métricas de ventas y stock
 * PATCH /api/pedidos/{id}/estado   ADMIN: avanza el estado (en preparación, enviado, en camino...)
 *
 * Las reglas de rol están en SecurityConfig.
 */
@RestController
@RequestMapping("/api/pedidos")
@RequiredArgsConstructor
public class PedidosController {

    private final PedidoService pedidoService;
    private final PedidoPublisher pedidoPublisher;


    @PostMapping
    public ResponseEntity<PedidoDto> crear(@Valid @RequestBody CrearPedidoRequest request,
                                           @AuthenticationPrincipal Jwt jwt) {
        PedidoDto creado = pedidoService.crear(clienteId(jwt), nombre(jwt), email(jwt), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @GetMapping("/mios")
    public List<PedidoDto> misPedidos(@AuthenticationPrincipal Jwt jwt) {
        return pedidoService.misPedidos(clienteId(jwt));
    }

    @GetMapping("/resumen")
    public ResumenDto resumen() {
        return pedidoService.resumen();
    }

    @GetMapping
    public List<PedidoDto> listarTodos() {
        return pedidoService.listarTodos();
    }

    @GetMapping("/{id}")
    public PedidoDto obtener(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt, Authentication auth) {
        return pedidoService.obtener(id, clienteId(jwt), tieneRol(auth, RolesPermisos.ADMIN)
                || tieneRol(auth, RolesPermisos.SUPERVISOR));
    }

    @PatchMapping("/{id}/estado")
    public PedidoDto cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambiarEstadoRequest request) {
        return pedidoService.cambiarEstado(id, request);
    }

    // ---------- Errores como { "message": "..." }, que es lo que muestra el frontend ----------

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> error(ResponseStatusException e) {
        String mensaje = e.getReason() != null ? e.getReason() : "Ocurrió un error inesperado.";
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", mensaje));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> datosInvalidos(MethodArgumentNotValidException e) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (FieldError campo : e.getBindingResult().getFieldErrors()) {
            errores.putIfAbsent(campo.getField(), String.valueOf(campo.getDefaultMessage()));
        }
        String primero = errores.isEmpty() ? "Los datos del pedido no son válidos" : errores.values().iterator().next();
        return ResponseEntity.badRequest().body(Map.of("message", primero, "errores", errores));
    }

    // ---------- Datos del usuario desde el token de Azure ----------

    private static String clienteId(Jwt jwt) {
        String oid = jwt.getClaimAsString("oid");
        return oid != null ? oid : jwt.getSubject();
    }

    private static String nombre(Jwt jwt) {
        String name = jwt.getClaimAsString("name");
        return name != null ? name : email(jwt);
    }

    private static String email(Jwt jwt) {
        String upn = jwt.getClaimAsString("preferred_username");
        return upn != null ? upn : jwt.getClaimAsString("upn");
    }

    private static boolean tieneRol(Authentication auth, String rol) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> ("ROLE_" + rol).equals(a.getAuthority()));
    }
}
