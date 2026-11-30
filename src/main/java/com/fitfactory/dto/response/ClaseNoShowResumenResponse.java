package com.fitfactory.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ClaseNoShowResumenResponse {
    private Long claseId;
    private String tituloClase;
    private String categoria;
    private LocalDateTime fechaHoraInicio;
    private Integer cuposTotales;
    private Long inscritosConfirmados;
    private Long cuposDisponibles;
    private Long faltasProbables;
    private Long riesgoMedio;
    private Long riesgoBajo;
    private Long prediccionesFallback;
    private Long prediccionesPendientes;
}
