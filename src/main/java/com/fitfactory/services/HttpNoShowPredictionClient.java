package com.fitfactory.services;

import com.fitfactory.dto.ml.NoShowPredictionRequest;
import com.fitfactory.dto.ml.NoShowPredictionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class HttpNoShowPredictionClient implements NoShowPredictionClient {

    private static final Logger logger = LoggerFactory.getLogger(HttpNoShowPredictionClient.class);
    private static final double FALLBACK_PROBABILITY = 0.43;

    private final RestClient restClient;
    private final String modelVersion;

    public HttpNoShowPredictionClient(
            RestClient noShowRestClient,
            @Value("${fitfactory.ml.model-version:v1.0-PROY}") String modelVersion) {
        this.restClient = noShowRestClient;
        this.modelVersion = modelVersion;
    }

    @Override
    public NoShowPredictionResponse predecir(NoShowPredictionRequest request) {
        try {
            NoShowPredictionResponse response = restClient.post()
                    .uri("/predict")
                    .body(request)
                    .retrieve()
                    .body(NoShowPredictionResponse.class);

            if (!esRespuestaValida(response, request)) {
                throw new IllegalStateException("El microservicio devolvió una predicción incompleta o inválida");
            }
            return response;
        } catch (RestClientException | IllegalStateException exception) {
            logger.warn("No se pudo consultar el modelo no-show para la reserva {}. Se usará riesgo MEDIO: {}",
                    request.idReserva(), exception.toString());
            return crearFallback(request);
        }
    }

    private boolean esRespuestaValida(NoShowPredictionResponse response, NoShowPredictionRequest request) {
        return response != null
                && request.idReserva().equals(response.idReserva())
                && Double.isFinite(response.probNoshow())
                && response.probNoshow() >= 0.0
                && response.probNoshow() <= 1.0
                && (response.prediccionAsistio() == 0 || response.prediccionAsistio() == 1)
                && ("ALTO".equals(response.nivelRiesgo())
                    || "MEDIO".equals(response.nivelRiesgo())
                    || "BAJO".equals(response.nivelRiesgo()))
                && response.versionModelo() != null
                && !response.versionModelo().isBlank();
    }

    private NoShowPredictionResponse crearFallback(NoShowPredictionRequest request) {
        int horarioCritico = request.horaClase() == 6 || request.horaClase() == 7
                || ("Viernes".equals(request.diaSemana()) && request.horaClase() >= 20) ? 1 : 0;
        int anticipada24h = request.horasAnticipacion() > 24 ? 1 : 0;
        return new NoShowPredictionResponse(
                request.idReserva(),
                request.diaSemana(),
                request.horaClase(),
                request.tipoClase(),
                request.antiguedadCliente(),
                request.horasAnticipacion(),
                horarioCritico,
                anticipada24h,
                FALLBACK_PROBABILITY,
                0,
                "MEDIO",
                modelVersion,
                true);
    }
}
