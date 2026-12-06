# Sandhya Seekho API

FastAPI backend for the Sandhya Seekho Android app.

## Endpoints
- `GET /` service information
- `GET /health` health check
- `POST /api/chat` Hindi/English maths tutor
- `POST /api/question` generate practice questions
- `POST /api/check` check an answer and return an explanation

## Local run
```bash
pip install -r backend/requirements.txt
uvicorn backend.main:app --host 0.0.0.0 --port 8000
```

No user account or personal information is required. This initial API does not store chat messages or scores.
