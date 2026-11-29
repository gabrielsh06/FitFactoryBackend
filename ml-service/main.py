import math
import os
from pathlib import Path
from typing import Any, Literal

import joblib
import pandas as pd
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel


MODEL_PATH = Path(
    os.getenv(
        "MODEL_PATH",
        str(Path(__file__).resolve().parent.parent / "modelo_fitfactory.joblib"),
    )
)
MODEL_VERSION = os.getenv("MODEL_VERSION", "v1.0-PROY")
FEATURE_COLUMNS = [
    "dia_semana",
    "hora_clase",
    "tipo_clase",
    "antiguedad_cliente",
    "horas_anticipacion",
    "es_horario_critico",
    "reserva_anticipada_24h",
]

pipeline: Any = None
threshold = 0.43
app = FastAPI(title="FitFactory No-Show Predictor", version=MODEL_VERSION)


class PredictionRequest(BaseModel):
    id_reserva: int
    dia_semana: Literal["Lunes", "Martes", "Miercoles", "Jueves", "Viernes", "Sabado"]
    hora_clase: int
    tipo_clase: Literal[
        "Funcional / HIIT",
        "Cross Training",
        "Spinning",
        "Yoga Flow",
    ]
    antiguedad_cliente: int
    horas_anticipacion: int


class PredictionResponse(BaseModel):
    id_reserva: int
    dia_semana: str
    hora_clase: int
    tipo_clase: str
    antiguedad_cliente: int
    horas_anticipacion: int
    es_horario_critico: int
    reserva_anticipada_24h: int
    prob_noshow: float
    prediccion_asistio: int
    nivel_riesgo: Literal["ALTO", "MEDIO", "BAJO"]
    version_modelo: str
    es_fallback: bool = False


@app.on_event("startup")
def load_model() -> None:
    global pipeline, threshold

    if not MODEL_PATH.is_file():
        raise RuntimeError(f"No se encontró el archivo del modelo: {MODEL_PATH}")

    bundle = joblib.load(MODEL_PATH)
    if not isinstance(bundle, dict) or "pipeline" not in bundle:
        raise RuntimeError("El archivo joblib debe contener la clave 'pipeline'")

    pipeline = bundle["pipeline"]
    threshold = float(bundle.get("umbral_noshow", 0.43))
    if not 0.0 <= threshold <= 1.0:
        raise RuntimeError("umbral_noshow debe estar entre 0 y 1")


@app.post("/predict", response_model=PredictionResponse)
def predict(request: PredictionRequest) -> PredictionResponse:
    if pipeline is None:
        raise HTTPException(status_code=503, detail="El modelo todavía no está cargado")

    es_horario_critico = int(
        request.hora_clase in (6, 7)
        or (request.dia_semana == "Viernes" and request.hora_clase >= 20)
    )
    reserva_anticipada_24h = int(request.horas_anticipacion > 24)

    features = pd.DataFrame(
        [
            {
                "dia_semana": request.dia_semana,
                "hora_clase": request.hora_clase,
                "tipo_clase": request.tipo_clase,
                "antiguedad_cliente": request.antiguedad_cliente,
                "horas_anticipacion": request.horas_anticipacion,
                "es_horario_critico": es_horario_critico,
                "reserva_anticipada_24h": reserva_anticipada_24h,
            }
        ],
        columns=FEATURE_COLUMNS,
    )

    prob_noshow = float(pipeline.predict_proba(features)[0, 0])
    if not math.isfinite(prob_noshow) or not 0.0 <= prob_noshow <= 1.0:
        raise RuntimeError("El modelo devolvió una probabilidad inválida")

    prediccion_asistio = 0 if prob_noshow >= threshold else 1
    nivel_riesgo = (
        "ALTO"
        if prob_noshow >= 0.60
        else "MEDIO"
        if prob_noshow >= threshold
        else "BAJO"
    )

    return PredictionResponse(
        id_reserva=request.id_reserva,
        dia_semana=request.dia_semana,
        hora_clase=request.hora_clase,
        tipo_clase=request.tipo_clase,
        antiguedad_cliente=request.antiguedad_cliente,
        horas_anticipacion=request.horas_anticipacion,
        es_horario_critico=es_horario_critico,
        reserva_anticipada_24h=reserva_anticipada_24h,
        prob_noshow=prob_noshow,
        prediccion_asistio=prediccion_asistio,
        nivel_riesgo=nivel_riesgo,
        version_modelo=MODEL_VERSION,
    )
