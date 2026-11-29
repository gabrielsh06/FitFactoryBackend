package com.fitfactory.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "predicciones_no_show", indexes = {
        @Index(name = "idx_prediccion_no_show_reserva_fecha", columnList = "reserva_id, fecha_prediccion")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrediccionNoShow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reserva_id", nullable = false)
    private Reserva reserva;

    @Column(name = "dia_semana", nullable = false, length = 20)
    private String diaSemana;

    @Column(name = "hora_clase", nullable = false)
    private Integer horaClase;

    @Column(name = "tipo_clase", nullable = false, length = 80)
    private String tipoClase;

    @Column(name = "antiguedad_cliente", nullable = false)
    private Integer antiguedadCliente;

    @Column(name = "horas_anticipacion", nullable = false)
    private Integer horasAnticipacion;

    @Column(name = "es_horario_critico", nullable = false)
    private Integer esHorarioCritico;

    @Column(name = "reserva_anticipada_24h", nullable = false)
    private Integer reservaAnticipada24h;

    @Column(name = "prediccion_asistio", nullable = false)
    private Integer prediccionAsistio;

    @Column(name = "prob_noshow", nullable = false)
    private Double probNoshow;

    @Column(name = "nivel_riesgo", nullable = false, length = 10)
    private String nivelRiesgo;

    @Column(name = "version_modelo", nullable = false, length = 30)
    private String versionModelo;

    @Column(name = "es_fallback", nullable = false)
    private boolean fallback;

    @Column(name = "fecha_prediccion", nullable = false)
    private LocalDateTime fechaPrediccion;
}
