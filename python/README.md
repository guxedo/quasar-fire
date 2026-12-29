# Python

FastAPI. Requires Python 3.11 or later. Run every command from this folder.

```bash
python3 -m venv .venv
source .venv/bin/activate      # Windows: .venv\Scripts\activate
pip install -e ".[dev]"

uvicorn quasar.api:app --port 8080
pytest
```

Interactive API documentation: <http://localhost:8080/docs>.
