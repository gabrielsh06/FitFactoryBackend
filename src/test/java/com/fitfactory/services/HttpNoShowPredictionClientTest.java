package com.fitfactory.services;

import com.fitfactory.dto.ml.NoShowPredictionRequest;
import com.fitfactory.dto.ml.NoShowPredictionResponse;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HttpNoShowPredictionClientTest {

    @Test
    void usaRiesgoMedioDeContingenciaCuandoElMicroservicioFalla() {
        RestClient restClient = mock(RestClient.class);
        RestClient.RequestBodyUriSpec post = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec body = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec response = mock(RestClient.ResponseSpec.class);

        when(restClient.post()).thenReturn(post);
        when(post.uri("/predict")).thenReturn(body);
        when(body.body(any(NoShowPredictionRequest.class))).thenReturn(body);
        when(body.retrieve()).thenReturn(response);
        when(response.body(NoShowPredictionResponse.class))
                .thenThrow(new ResourceAccessException("timeout"));

        HttpNoShowPredictionClient client = new HttpNoShowPredictionClient(restClient, "v1.0-PROY");
        NoShowPredictionRequest request = new NoShowPredictionRequest(
                17L, "Viernes", 20, "Spinning", 12, 25);

        NoShowPredictionResponse prediction = client.predecir(request);

        assertEquals("MEDIO", prediction.nivelRiesgo());
        assertEquals(0.43, prediction.probNoshow());
        assertEquals(0, prediction.prediccionAsistio());
        assertEquals(1, prediction.esHorarioCritico());
        assertEquals(1, prediction.reservaAnticipada24h());
        assertEquals("v1.0-PROY", prediction.versionModelo());
        assertTrue(prediction.esFallback());
    }
}
