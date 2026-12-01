package com.fitfactory.services;

import com.fitfactory.dto.response.ClaseNoShowResumenResponse;
import com.fitfactory.dto.response.ClienteNoShowDetalleResponse;
import com.fitfactory.models.Clase;
import com.fitfactory.models.PrediccionNoShow;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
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
