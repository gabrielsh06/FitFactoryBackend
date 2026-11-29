FROM python:3.11-slim

WORKDIR /app

COPY ml-service/requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY modelo_fitfactory.joblib /app/modelo_fitfactory.joblib
COPY ml-service/main.py /app/main.py

ENV MODEL_PATH=/app/modelo_fitfactory.joblib
EXPOSE 8000

CMD ["uvicorn", "main:app", "--host", "0.0.0.0", "--port", "8000"]
