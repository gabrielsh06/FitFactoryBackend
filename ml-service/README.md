# Microservicio de predicción no-show

El servicio carga `modelo_fitfactory.joblib` desde la raíz del proyecto y expone
`POST /predict` en el puerto `8000`.

## Ejecutar localmente

Desde la raíz del repositorio:

```powershell
py -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r ml-service\requirements.txt
Set-Location ml-service
uvicorn main:app --host 0.0.0.0 --port 8000
```

La versión de scikit-learn debe coincidir con la usada para serializar el modelo.
Si el entorno de entrenamiento usó otra versión, ajusta `ml-service\requirements.txt`
para evitar incompatibilidades de `joblib`.

## Ejecutar en Docker

Desde la raíz (el contexto de build debe incluir el archivo del modelo):

```powershell
docker build -f ml-service\Dockerfile -t fitfactory-ml .
docker run --rm -p 8000:8000 fitfactory-ml
```

Configura `NO_SHOW_ML_URL` en Spring Boot con la URL accesible desde el backend
(por ejemplo `http://localhost:8000` en local o `http://fitfactory-ml:8000`
si ambos contenedores comparten una red Docker).

Las categorías de clase deben coincidir con las cuatro etiquetas que espera el
modelo. El backend traduce las categorías del formulario antes de consultar el
modelo: `Funcional` a `Funcional / HIIT`, `Cardio` a `Spinning`, `Fuerza` a
`Cross Training` y `Mente` a `Yoga Flow`. Si el servicio no está disponible o
rechaza los datos, el backend guarda un resultado de contingencia con riesgo
`MEDIO` y `prediccionFallback: true`.
En esa contingencia `prob_noshow` se guarda como `0.43` (el umbral, no una
probabilidad calculada) y `prediccion_asistio` como `0`.

El backend calcula `antiguedad_cliente` en días desde `usuarios.fecha_creacion`.
Confirma que esta unidad coincide con la usada al entrenar el modelo.
