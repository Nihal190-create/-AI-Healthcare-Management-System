# AI Screening Service (FastAPI)

Standalone Python service for medical image screening.
Runs on port 8000. Consumed by the Spring Boot healthcare app.

**This is a decision-support service. It is not a diagnostic tool and must never be
presented as a replacement for a qualified medical professional.**

## Stack

- Python 3.10+
- FastAPI, Uvicorn
- Pillow (image validation)
- python-multipart (file uploads)

## Layout
