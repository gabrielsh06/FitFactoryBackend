package com.fitfactory.dto.ml;

import com.fasterxml.jackson.annotation.JsonProperty;

public record NoShowPredictionResponse(
        @JsonProperty("id_reserva") Long idReserva,
        @JsonProperty("dia_semana") String diaSemana,
        @JsonProperty("hora_clase") int horaClase,
        @JsonProperty("tipo_clase") String tipoClase,
        @JsonProperty("antiguedad_cliente") int antiguedadCliente,
        @JsonProperty("horas_anticipacion") int horasAnticipacion,
        @JsonProperty("es_horario_critico") int esHorarioCritico,
        @JsonProperty("reserva_anticipada_24h") int reservaAnticipada24h,
        @JsonProperty("prob_noshow") double probNoshow,
        @JsonProperty("prediccion_asistio") int prediccionAsistio,
        @JsonProperty("nivel_riesgo") String nivelRiesgo,
        @JsonProperty("version_modelo") String versionModelo,
        @JsonProperty("es_fallback") boolean esFallback) {
}
