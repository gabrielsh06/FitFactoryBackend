package com.fitfactory.services;

import com.fitfactory.dto.ml.NoShowPredictionRequest;
import com.fitfactory.dto.ml.NoShowPredictionResponse;
import com.fitfactory.models.Clase;
import com.fitfactory.models.PrediccionNoShow;
import com.fitfactory.models.Reserva;
import com.fitfactory.models.Usuario;
import com.fitfactory.repositories.PrediccionNoShowRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

@Service
public class NoShowPredictionService {

    @Autowired
    private PrediccionNoShowRepository prediccionRepository;

    @Autowired
    private NoShowPredictionClient predictionClient;

    @Transactional
    public PrediccionNoShow obtenerOCrear(Reserva reserva) {
        Optional<PrediccionNoShow> existente = prediccionRepository
                .findFirstByReserva_IdOrderByFechaPrediccionDesc(reserva.getId());
        if (existente.isPresent()) {
            return existente.get();
        }

        return predecirYGuardar(reserva);
    }

    @Transactional
    public PrediccionNoShow predecirYGuardar(Reserva reserva) {
        LocalDateTime ahora = LocalDateTime.now();
        NoShowPredictionRequest request = crearRequest(reserva, ahora);
        NoShowPredictionResponse response = predictionClient.predecir(request);
        return prediccionRepository.save(PrediccionNoShow.builder()
                .reserva(reserva)
                .diaSemana(response.diaSemana())
                .horaClase(response.horaClase())
                .tipoClase(response.tipoClase())
                .antiguedadCliente(response.antiguedadCliente())
                .horasAnticipacion(response.horasAnticipacion())
                .esHorarioCritico(response.esHorarioCritico())
                .reservaAnticipada24h(response.reservaAnticipada24h())
                .prediccionAsistio(response.prediccionAsistio())
                .probNoshow(response.probNoshow())
                .nivelRiesgo(response.nivelRiesgo())
                .versionModelo(response.versionModelo())
                .fallback(response.esFallback())
                .fechaPrediccion(ahora)
                .build());
    }

    private NoShowPredictionRequest crearRequest(Reserva reserva, LocalDateTime ahora) {
        Clase clase = reserva.getClase();
        Usuario usuario = reserva.getUsuario();
        LocalDateTime inicioClase = clase.getFechaHoraInicio();

        int antiguedadDias = usuario.getFechaCreacion() == null
                ? 0
                : Math.toIntExact(Math.max(0, ChronoUnit.DAYS.between(
                        usuario.getFechaCreacion().toLocalDate(), ahora.toLocalDate())));
        int horasAnticipacion = Math.toIntExact(Math.max(0, Duration.between(ahora, inicioClase).toHours()));

        return new NoShowPredictionRequest(
                reserva.getId(),
                nombreDia(inicioClase.getDayOfWeek()),
                inicioClase.getHour(),
                tipoClaseModelo(clase.getCategoria()),
                antiguedadDias,
                horasAnticipacion);
    }

    private String tipoClaseModelo(String categoria) {
        return switch (categoria) {
            case "Funcional" -> "Funcional / HIIT";
            case "Cardio" -> "Spinning";
            case "Fuerza" -> "Cross Training";
            case "Mente" -> "Yoga Flow";
            default -> categoria;
        };
    }

    private String nombreDia(DayOfWeek dia) {
        return switch (dia) {
            case MONDAY -> "Lunes";
            case TUESDAY -> "Martes";
            case WEDNESDAY -> "Miercoles";
            case THURSDAY -> "Jueves";
            case FRIDAY -> "Viernes";
            case SATURDAY -> "Sabado";
            case SUNDAY -> "Domingo";
        };
    }
}
