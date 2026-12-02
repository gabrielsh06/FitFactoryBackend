package com.fitfactory.controllers;

import com.fitfactory.dto.request.ClaseRequest;
import com.fitfactory.dto.response.ClaseNoShowResumenResponse;
import com.fitfactory.dto.response.ClienteNoShowDetalleResponse;
import com.fitfactory.dto.response.ClaseResponse;
import com.fitfactory.security.services.UserDetailsImpl;
import com.fitfactory.services.ClaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Tag(name = "Clases", description = "Gestión del catálogo y programación de clases grupales")
@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/clases")
public class ClaseController {

    @Autowired
    private ClaseService claseService;

    @Operation(summary = "Listar clases disponibles", description = "Retorna el catálogo de clases con cupos disponibles de forma paginada.")
    @GetMapping
    public ResponseEntity<Page<ClaseResponse>> obtenerClases(
            @PageableDefault(size = 10, sort = "fechaHoraInicio", direction = Sort.Direction.ASC) Pageable pageable) {
        Long usuarioId = null;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserDetailsImpl) {
            usuarioId = ((UserDetailsImpl) auth.getPrincipal()).getId();
        }

        Page<ClaseResponse> clases = claseService.obtenerClasesPaginadas(LocalDateTime.now(), usuarioId, pageable);
        return ResponseEntity.ok(clases);
    }

    @Operation(summary = "Crear nueva clase grupal", description = "Permite a administradores y entrenadores programar una nueva clase.")
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENTRENADOR')")
    public ResponseEntity<ClaseResponse> crearClase(@Valid @RequestBody ClaseRequest request) {
        UserDetailsImpl userDetails = (UserDetailsImpl) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        ClaseResponse response = claseService.crearClase(request, userDetails.getId());
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Actualizar clase sin inscritos",
            description = "Permite editar una clase únicamente cuando no tiene reservas confirmadas.")
    @PutMapping("/{claseId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENTRENADOR')")
    public ResponseEntity<ClaseResponse> actualizarClase(
            @PathVariable Long claseId,
            @Valid @RequestBody ClaseRequest request) {
        return ResponseEntity.ok(claseService.actualizarClase(claseId, request));
    }

    @Operation(summary = "Eliminar clase sin inscritos",
            description = "Elimina la clase y su historial de reservas únicamente si no tiene reservas confirmadas.")
    @DeleteMapping("/{claseId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENTRENADOR')")
    public ResponseEntity<Void> eliminarClase(@PathVariable Long claseId) {
        claseService.eliminarClase(claseId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Resumen de riesgo no-show por clase",
            description = "Retorna inscritos confirmados y el conteo por riesgo para el panel administrativo.")
    @GetMapping("/{claseId}/resumen-no-show")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ClaseNoShowResumenResponse> obtenerResumenNoShow(@PathVariable Long claseId) {
        return ResponseEntity.ok(claseService.obtenerResumenNoShow(claseId));
    }

    @Operation(summary = "Clientes y riesgo no-show por clase",
            description = "Retorna los clientes confirmados y su predicción de riesgo para el panel administrativo.")
    @GetMapping("/{claseId}/clientes-no-show")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ClienteNoShowDetalleResponse>> obtenerClientesNoShow(@PathVariable Long claseId) {
        return ResponseEntity.ok(claseService.obtenerClientesNoShow(claseId));
    }
}
