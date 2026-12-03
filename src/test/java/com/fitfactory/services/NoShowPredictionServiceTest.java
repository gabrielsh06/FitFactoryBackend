package com.fitfactory.services;

import com.fitfactory.dto.ml.NoShowPredictionRequest;
import com.fitfactory.dto.ml.NoShowPredictionResponse;
import com.fitfactory.models.Clase;
import com.fitfactory.models.PrediccionNoShow;
import com.fitfactory.models.Reserva;
import com.fitfactory.models.Usuario;
import com.fitfactory.repositories.PrediccionNoShowRepository;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NoShowPredictionServiceTest {

    @Mock
    private PrediccionNoShowRepository prediccionRepository;

    @Mock
    private NoShowPredictionClient predictionClient;

    @InjectMocks
    private NoShowPredictionService service;

    @ParameterizedTest
    @CsvSource({
            "Funcional, 'Funcional / HIIT'",
            "Cardio, Spinning",
            "Fuerza, 'Cross Training'",
            "Mente, 'Yoga Flow'"
    })
    void traduceCategoriaDelFormularioAlContratoDelModelo(String categoria, String tipoClaseModelo) {
        LocalDateTime fechaViernes = LocalDateTime.of(2026, 12, 4, 13, 30);
        Usuario usuario = Usuario.builder()
                .id(1L)
                .fechaCreacion(LocalDateTime.of(2026, 10, 1, 0, 0))
                .build();
        Clase clase = Clase.builder()
                .categoria(categoria)
                .fechaHoraInicio(fechaViernes)
                .build();
        Reserva reserva = Reserva.builder()
                .id(7L)
                .usuario(usuario)
                .clase(clase)
                .build();

        when(predictionClient.predecir(any(NoShowPredictionRequest.class))).thenAnswer(invocation -> {
            NoShowPredictionRequest request = invocation.getArgument(0);
            return new NoShowPredictionResponse(
                    request.idReserva(),
                    request.diaSemana(),
                    request.horaClase(),
                    request.tipoClase(),
                    request.antiguedadCliente(),
                    request.horasAnticipacion(),
                    0,
                    0,
                    0.2,
                    1,
                    "BAJO",
                    "v1.0-PROY",
                    false);
        });
        when(prediccionRepository.save(any(PrediccionNoShow.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.predecirYGuardar(reserva);

        ArgumentCaptor<NoShowPredictionRequest> requestCaptor =
                ArgumentCaptor.forClass(NoShowPredictionRequest.class);
        verify(predictionClient).predecir(requestCaptor.capture());
        assertEquals("Viernes", requestCaptor.getValue().diaSemana());
        assertEquals(tipoClaseModelo, requestCaptor.getValue().tipoClase());
    }
}
