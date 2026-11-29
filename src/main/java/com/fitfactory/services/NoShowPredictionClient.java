package com.fitfactory.services;

import com.fitfactory.dto.ml.NoShowPredictionRequest;
import com.fitfactory.dto.ml.NoShowPredictionResponse;

public interface NoShowPredictionClient {

    NoShowPredictionResponse predecir(NoShowPredictionRequest request);
}
