package com.fitfactory.services;

import com.fitfactory.dto.request.ClaseRequest;
import com.fitfactory.dto.response.ClaseNoShowResumenResponse;
import com.fitfactory.dto.response.ClienteNoShowDetalleResponse;
import com.fitfactory.dto.response.ClaseResponse;
import com.fitfactory.models.Clase;
import com.fitfactory.models.ERol;
import com.fitfactory.models.PrediccionNoShow;
import com.fitfactory.models.Reserva;
import com.fitfactory.models.Usuario;
import com.fitfactory.repositories.ClaseRepository;
import com.fitfactory.repositories.PrediccionNoShowRepository;
import com.fitfactory.repositories.ReservaRepository;
import com.fitfactory.repositories.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ClaseService {

    @Autowired
    private ClaseRepository claseRepository;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private ReservaRepository reservaRepository;
    @Autowired
    private PrediccionNoShowRepository prediccionNoShowRepository;

    public ClaseResponse crearClase(ClaseRequest request, Long entrenadorId) {
        Usuario entrenador = obtenerEntrenador(entrenadorId);

        if (request.getFechaHoraInicio().isAfter(request.getFechaHoraFin())) {
            throw new IllegalArgumentException("La fecha de inicio debe ser anterior a la fecha de fin");
        }

        Clase clase = Clase.builder()
                .titulo(request.getTitulo())
                .categoria(request.getCategoria())
                .fechaHoraInicio(request.getFechaHoraInicio())
                .fechaHoraFin(request.getFechaHoraFin())
                .sala(request.getSala())
                .cuposTotales(request.getCuposTotales())
                .cuposOcupados(0)
                .entrenador(entrenador)
                .build();

        claseRepository.save(clase);
        return mapToClaseResponse(clase, false);
    }

    @Transactional
    public ClaseResponse actualizarClase(Long claseId, ClaseRequest request, Long entrenadorId) {
        Clase clase = claseRepository.findById(claseId)
                .orElseThrow(() -> new IllegalArgumentException("Clase no encontrada"));

        if (reservaRepository.countByClase_IdAndEstado(claseId, "CONFIRMADA") > 0) {
            throw new IllegalArgumentException("No se puede editar una clase que ya tiene clientes inscritos.");
        }

        if (request.getFechaHoraInicio().isAfter(request.getFechaHoraFin())) {
            throw new IllegalArgumentException("La fecha de inicio debe ser anterior a la fecha de fin");
        }

        clase.setTitulo(request.getTitulo());
        clase.setCategoria(request.getCategoria());
        clase.setFechaHoraInicio(request.getFechaHoraInicio());
        clase.setFechaHoraFin(request.getFechaHoraFin());
        clase.setSala(request.getSala());
        clase.setCuposTotales(request.getCuposTotales());
        if (entrenadorId != null) {
            clase.setEntrenador(obtenerEntrenador(entrenadorId));
        }

        claseRepository.save(clase);
        return mapToClaseResponse(clase, false);
    }

    private Usuario obtenerEntrenador(Long entrenadorId) {
        Usuario entrenador = usuarioRepository.findById(entrenadorId)
                .orElseThrow(() -> new IllegalArgumentException("Entrenador no encontrado"));

        boolean esEntrenadorOAdmin = entrenador.getRoles().stream()
                .anyMatch(rol -> rol.getNombre() == ERol.ROLE_ENTRENADOR || rol.getNombre() == ERol.ROLE_ADMIN);
        if (!esEntrenadorOAdmin) {
            throw new IllegalArgumentException("El usuario seleccionado no es entrenador ni administrador");
        }
        return entrenador;
    }

    @Transactional
    public void eliminarClase(Long claseId) {
        Clase clase = claseRepository.findById(claseId)
                .orElseThrow(() -> new IllegalArgumentException("Clase no encontrada"));

        if (reservaRepository.countByClase_IdAndEstado(claseId, "CONFIRMADA") > 0) {
            throw new IllegalArgumentException("No se puede eliminar una clase que ya tiene clientes inscritos.");
        }

        prediccionNoShowRepository.deleteByClaseId(claseId);
        reservaRepository.deleteByClaseId(claseId);
        claseRepository.delete(clase);
    }

    public ClaseNoShowResumenResponse obtenerResumenNoShow(Long claseId) {
        Clase clase = claseRepository.findById(claseId)
                .orElseThrow(() -> new IllegalArgumentException("Clase no encontrada"));

        long inscritos = reservaRepository.countByClase_IdAndEstado(claseId, "CONFIRMADA");
        List<PrediccionNoShow> predicciones = prediccionNoShowRepository
                .findLatestByClaseIdForConfirmedReservations(claseId);

        long alto = predicciones.stream()
                .filter(prediccion -> "ALTO".equals(prediccion.getNivelRiesgo()))
                .count();
        long medio = predicciones.stream()
                .filter(prediccion -> "MEDIO".equals(prediccion.getNivelRiesgo()))
                .count();
        long bajo = predicciones.stream()
                .filter(prediccion -> "BAJO".equals(prediccion.getNivelRiesgo()))
                .count();
        long fallback = predicciones.stream()
                .filter(PrediccionNoShow::isFallback)
                .count();
        long pendientes = Math.max(0, inscritos - predicciones.size());

        return ClaseNoShowResumenResponse.builder()
                .claseId(clase.getId())
                .tituloClase(clase.getTitulo())
                .categoria(clase.getCategoria())
                .fechaHoraInicio(clase.getFechaHoraInicio())
                .cuposTotales(clase.getCuposTotales())
                .inscritosConfirmados(inscritos)
                .cuposDisponibles(Math.max(0, clase.getCuposTotales() - inscritos))
                .faltasProbables(alto)
                .riesgoMedio(medio)
                .riesgoBajo(bajo)
                .prediccionesFallback(fallback)
                .prediccionesPendientes(pendientes)
                .build();
    }

    public List<ClienteNoShowDetalleResponse> obtenerClientesNoShow(Long claseId) {
        claseRepository.findById(claseId)
                .orElseThrow(() -> new IllegalArgumentException("Clase no encontrada"));

        List<Reserva> reservas = reservaRepository.findConfirmadasByClaseIdWithUsuario(claseId);
        Map<Long, PrediccionNoShow> prediccionesPorReserva = prediccionNoShowRepository
                .findLatestByClaseIdForConfirmedReservations(claseId)
                .stream()
                .collect(Collectors.toMap(
                        prediccion -> prediccion.getReserva().getId(),
                        Function.identity()
                ));

        return reservas.stream()
                .map(reserva -> {
                    PrediccionNoShow prediccion = prediccionesPorReserva.get(reserva.getId());
                    return ClienteNoShowDetalleResponse.builder()
                            .reservaId(reserva.getId())
                            .nombreCliente(reserva.getUsuario().getNombre())
                            .probNoshow(prediccion != null ? prediccion.getProbNoshow() : null)
                            .nivelRiesgo(prediccion != null ? prediccion.getNivelRiesgo() : null)
                            .prediccionFallback(prediccion != null ? prediccion.isFallback() : null)
                            .fechaPrediccion(prediccion != null ? prediccion.getFechaPrediccion() : null)
                            .build();
                })
                .sorted(Comparator.comparing(
                        ClienteNoShowDetalleResponse::getNombreCliente,
                        String.CASE_INSENSITIVE_ORDER
                ))
                .collect(Collectors.toList());
    }

    public List<ClaseResponse> obtenerClasesSemana(LocalDateTime fechaInicio, LocalDateTime fechaFin, Long usuarioId) {
        List<Clase> clases = claseRepository.findClasesDisponibles(fechaInicio != null ? fechaInicio : LocalDateTime.now());

        return clases.stream().map(clase -> {
            boolean reservadaPorMi = false;
            if (usuarioId != null) {
                reservadaPorMi = reservaRepository.existsByUsuarioIdAndClaseIdAndEstado(usuarioId, clase.getId(), "CONFIRMADA");
            }
            return mapToClaseResponse(clase, reservadaPorMi);
        }).collect(Collectors.toList());
    }

    public Page<ClaseResponse> obtenerClasesPaginadas(LocalDateTime fechaInicio, Long usuarioId, Pageable pageable) {
        Page<Clase> clases = claseRepository.findClasesDisponibles(
                fechaInicio != null ? fechaInicio : LocalDateTime.now(), pageable);

        return clases.map(clase -> {
            boolean reservadaPorMi = false;
            if (usuarioId != null) {
                reservadaPorMi = reservaRepository.existsByUsuarioIdAndClaseIdAndEstado(usuarioId, clase.getId(), "CONFIRMADA");
            }
            return mapToClaseResponse(clase, reservadaPorMi);
        });
    }

    private ClaseResponse mapToClaseResponse(Clase clase, boolean reservadaPorMi) {
        return ClaseResponse.builder()
                .id(clase.getId())
                .titulo(clase.getTitulo())
                .categoria(clase.getCategoria())
                .fechaHoraInicio(clase.getFechaHoraInicio())
                .fechaHoraFin(clase.getFechaHoraFin())
                .sala(clase.getSala())
                .cuposTotales(clase.getCuposTotales())
                .cuposOcupados(clase.getCuposOcupados())
                .cuposDisponibles(clase.getCuposTotales() - clase.getCuposOcupados())
                .entrenadorId(clase.getEntrenador().getId())
                .nombreEntrenador(clase.getEntrenador().getNombre())
                .reservadaPorMi(reservadaPorMi)
                .build();
    }
}
