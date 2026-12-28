FROM python:3.12-slim
WORKDIR /app
COPY requirements.txt .
# Le cache garde les paquets déjà téléchargés si le réseau coupe
RUN --mount=type=cache,target=/root/.cache/pip pip install --retries 10 --timeout 60 -r requirements.txt
COPY main.py .
CMD ["python", "main.py"]
