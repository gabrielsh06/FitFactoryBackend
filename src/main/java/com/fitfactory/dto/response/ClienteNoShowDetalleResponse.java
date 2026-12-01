package com.fitfactory.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ClienteNoShowDetalleResponse {
    private Long reservaId;
    private String nombreCliente;
    private Double probNoshow;
    private String nivelRiesgo;
    private Boolean prediccionFallback;
    private LocalDateTime fechaPrediccion;
}
