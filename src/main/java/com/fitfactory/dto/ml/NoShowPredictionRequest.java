package com.fitfactory.dto.ml;

import com.fasterxml.jackson.annotation.JsonProperty;

public record NoShowPredictionRequest(
        @JsonProperty("id_reserva") Long idReserva,
        @JsonProperty("dia_semana") String diaSemana,
        @JsonProperty("hora_clase") int horaClase,
        @JsonProperty("tipo_clase") String tipoClase,
        @JsonProperty("antiguedad_cliente") int antiguedadCliente,
        @JsonProperty("horas_anticipacion") int horasAnticipacion) {
}
