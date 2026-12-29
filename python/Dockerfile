FROM python:3.13-slim
WORKDIR /app
COPY pyproject.toml ./
COPY src ./src
RUN pip install --no-cache-dir .
USER nobody
ENV PORT=8080
CMD ["sh", "-c", "exec uvicorn quasar.api:app --host 0.0.0.0 --port $PORT"]
