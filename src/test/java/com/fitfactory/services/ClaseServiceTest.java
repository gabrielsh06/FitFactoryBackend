package com.fitfactory.services;

import com.fitfactory.dto.request.ClaseRequest;
import com.fitfactory.dto.response.ClaseNoShowResumenResponse;
import com.fitfactory.dto.response.ClienteNoShowDetalleResponse;
import com.fitfactory.models.Clase;
import com.fitfactory.models.ERol;
import com.fitfactory.models.PrediccionNoShow;
import com.fitfactory.models.Rol;
import com.fitfactory.models.Reserva;
import com.fitfactory.models.Usuario;
import com.fitfactory.repositories.ClaseRepository;
import com.fitfactory.repositories.PrediccionNoShowRepository;
import com.fitfactory.repositories.ReservaRepository;
import com.fitfactory.repositories.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClaseServiceTest {

    @Mock
    private ClaseRepository claseRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ReservaRepository reservaRepository;

    @Mock
    private PrediccionNoShowRepository prediccionNoShowRepository;

    @InjectMocks
    private ClaseService claseService;

    @Test
    void creaClaseConElEntrenadorSeleccionado() {
        Usuario entrenador = Usuario.builder()
                .id(30L)
                .nombre("Entrenador")
                .roles(Set.of(Rol.builder().nombre(ERol.ROLE_ENTRENADOR).build()))
                .build();
        ClaseRequest request = new ClaseRequest();
        request.setTitulo("Yoga");
        request.setCategoria("Mente");
        request.setFechaHoraInicio(LocalDateTime.now().plusDays(1));
        request.setFechaHoraFin(LocalDateTime.now().plusDays(1).plusHours(1));
        request.setCuposTotales(10);

        when(usuarioRepository.findById(30L)).thenReturn(Optional.of(entrenador));

        var response = claseService.crearClase(request, 30L);

        assertEquals(30L, response.getEntrenadorId());
        assertEquals("Entrenador", response.getNombreEntrenador());
        verify(claseRepository).save(org.mockito.ArgumentMatchers.any(Clase.class));
    }

    @Test
    void rechazaAsignarUnaClaseAUnUsuarioSinRolDeEntrenadorNiAdmin() {
        Usuario cliente = Usuario.builder()
                .id(31L)
                .nombre("Cliente")
                .roles(Set.of(Rol.builder().nombre(ERol.ROLE_CLIENTE).build()))
                .build();
        ClaseRequest request = new ClaseRequest();
        request.setFechaHoraInicio(LocalDateTime.now().plusDays(1));
        request.setFechaHoraFin(LocalDateTime.now().plusDays(1).plusHours(1));

        when(usuarioRepository.findById(31L)).thenReturn(Optional.of(cliente));

        assertThrows(IllegalArgumentException.class, () -> claseService.crearClase(request, 31L));
        verify(claseRepository, never()).save(org.mockito.ArgumentMatchers.any(Clase.class));
    }

    @Test
    void actualizaClaseSinReservasConfirmadas() {
        Usuario entrenador = Usuario.builder().id(1L).nombre("Entrenador").build();
        Clase clase = Clase.builder()
                .id(20L)
                .titulo("Yoga")
                .categoria("Mente")
                .fechaHoraInicio(LocalDateTime.now().plusDays(2))
                .fechaHoraFin(LocalDateTime.now().plusDays(2).plusHours(1))
                .sala("Sala A")
                .cuposTotales(10)
                .cuposOcupados(0)
                .entrenador(entrenador)
                .build();
        ClaseRequest request = new ClaseRequest();
        request.setTitulo("Yoga avanzado");
        request.setCategoria("Mente");
        request.setFechaHoraInicio(LocalDateTime.now().plusDays(3).withHour(13).withMinute(30));
        request.setFechaHoraFin(LocalDateTime.now().plusDays(3).withHour(14).withMinute(30));
        request.setSala("Sala B");
        request.setCuposTotales(12);

        when(claseRepository.findById(20L)).thenReturn(Optional.of(clase));
        when(reservaRepository.countByClase_IdAndEstado(20L, "CONFIRMADA")).thenReturn(0L);

        var response = claseService.actualizarClase(20L, request, null);

        assertEquals("Yoga avanzado", response.getTitulo());
        assertEquals(request.getFechaHoraInicio(), response.getFechaHoraInicio());
        assertEquals(request.getFechaHoraFin(), response.getFechaHoraFin());
        assertEquals("Sala B", response.getSala());
        assertEquals(12, response.getCuposTotales());
        verify(claseRepository).save(clase);
    }

    @Test
    void rechazaActualizarClaseConReservasConfirmadas() {
        Clase clase = Clase.builder().id(21L).build();
        ClaseRequest request = new ClaseRequest();
        request.setTitulo("Yoga");
        request.setCategoria("Mente");
        request.setFechaHoraInicio(LocalDateTime.now().plusDays(3));
        request.setFechaHoraFin(LocalDateTime.now().plusDays(3).plusHours(1));
        request.setCuposTotales(10);

        when(claseRepository.findById(21L)).thenReturn(Optional.of(clase));
        when(reservaRepository.countByClase_IdAndEstado(21L, "CONFIRMADA")).thenReturn(1L);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> claseService.actualizarClase(21L, request, null));

        assertTrue(error.getMessage().contains("clientes inscritos"));
        verify(claseRepository, never()).save(clase);
    }

    @Test
    void eliminaClaseSinReservasConfirmadasYLimpiaElHistorialAsociado() {
        Clase clase = Clase.builder().id(22L).build();
        when(claseRepository.findById(22L)).thenReturn(Optional.of(clase));
        when(reservaRepository.countByClase_IdAndEstado(22L, "CONFIRMADA")).thenReturn(0L);

        claseService.eliminarClase(22L);

        var orden = inOrder(prediccionNoShowRepository, reservaRepository, claseRepository);
        orden.verify(prediccionNoShowRepository).deleteByClaseId(22L);
        orden.verify(reservaRepository).deleteByClaseId(22L);
        orden.verify(claseRepository).delete(clase);
    }

    @Test
    void rechazaEliminarClaseConReservasConfirmadas() {
        Clase clase = Clase.builder().id(23L).build();
        when(claseRepository.findById(23L)).thenReturn(Optional.of(clase));
        when(reservaRepository.countByClase_IdAndEstado(23L, "CONFIRMADA")).thenReturn(1L);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> claseService.eliminarClase(23L));

        assertTrue(error.getMessage().contains("clientes inscritos"));
        verify(prediccionNoShowRepository, never()).deleteByClaseId(23L);
        verify(reservaRepository, never()).deleteByClaseId(23L);
        verify(claseRepository, never()).delete(clase);
    }

    @Test
    void resumeInscritosYCuentaComoFaltaProbableSoloElRiesgoAlto() {
        Clase clase = Clase.builder()
                .id(8L)
                .titulo("Yoga Flow")
                .categoria("Yoga Flow")
                .fechaHoraInicio(LocalDateTime.now().plusDays(1))
                .cuposTotales(10)
                .build();
        when(claseRepository.findById(8L)).thenReturn(Optional.of(clase));
        when(reservaRepository.countByClase_IdAndEstado(8L, "CONFIRMADA")).thenReturn(5L);
        when(prediccionNoShowRepository.findLatestByClaseIdForConfirmedReservations(8L))
                .thenReturn(List.of(
                        prediction(1L, clase, "ALTO", false),
                        prediction(2L, clase, "ALTO", false),
                        prediction(3L, clase, "MEDIO", true),
                        prediction(4L, clase, "BAJO", false)));

        ClaseNoShowResumenResponse resumen = claseService.obtenerResumenNoShow(8L);

        assertEquals(5L, resumen.getInscritosConfirmados());
        assertEquals(10L, resumen.getCuposDisponibles() + resumen.getInscritosConfirmados());
        assertEquals(2L, resumen.getFaltasProbables());
        assertEquals(1L, resumen.getRiesgoMedio());
        assertEquals(1L, resumen.getRiesgoBajo());
        assertEquals(1L, resumen.getPrediccionesFallback());
        assertEquals(1L, resumen.getPrediccionesPendientes());
        verify(prediccionNoShowRepository).findLatestByClaseIdForConfirmedReservations(8L);
    }

    @Test
    void obtieneClientesConfirmadosOrdenadosYConPrediccionOpcional() {
        Clase clase = Clase.builder().id(10L).build();
        Usuario ana = Usuario.builder().id(1L).nombre("Ana").build();
        Usuario bruno = Usuario.builder().id(2L).nombre("Bruno").build();
        Reserva reservaAna = Reserva.builder()
                .id(100L).usuario(ana).clase(clase).estado("CONFIRMADA").build();
        Reserva reservaBruno = Reserva.builder()
                .id(101L).usuario(bruno).clase(clase).estado("CONFIRMADA").build();
        PrediccionNoShow prediccionBruno = PrediccionNoShow.builder()
                .id(200L)
                .reserva(reservaBruno)
                .probNoshow(0.35)
                .nivelRiesgo("MEDIO")
                .fallback(false)
                .fechaPrediccion(LocalDateTime.now())
                .build();

        when(claseRepository.findById(10L)).thenReturn(Optional.of(clase));
        when(reservaRepository.findConfirmadasByClaseIdWithUsuario(10L))
                .thenReturn(List.of(reservaBruno, reservaAna));
        when(prediccionNoShowRepository.findLatestByClaseIdForConfirmedReservations(10L))
                .thenReturn(List.of(prediccionBruno));

        List<ClienteNoShowDetalleResponse> clientes = claseService.obtenerClientesNoShow(10L);

        assertEquals(2, clientes.size());
        assertEquals("Ana", clientes.get(0).getNombreCliente());
        assertNull(clientes.get(0).getProbNoshow());
        assertEquals("Bruno", clientes.get(1).getNombreCliente());
        assertEquals(0.35, clientes.get(1).getProbNoshow(), 0.0001);
        assertEquals("MEDIO", clientes.get(1).getNivelRiesgo());
    }

    @Test
    void fallaSiLaClaseDeClientesNoShowNoExiste() {
        when(claseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> claseService.obtenerClientesNoShow(99L));
    }

    @Test
    void fallaConClaseInexistente() {
        when(claseRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> claseService.obtenerResumenNoShow(999L));
    }

    private PrediccionNoShow prediction(Long reservaId, Clase clase, String riesgo, boolean fallback) {
        Reserva reserva = Reserva.builder()
                .id(reservaId)
                .clase(clase)
                .estado("CONFIRMADA")
                .build();
        return PrediccionNoShow.builder()
                .id(reservaId)
                .reserva(reserva)
                .nivelRiesgo(riesgo)
                .fallback(fallback)
                .build();
    }
}
