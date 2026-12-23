from fastapi import FastAPI
from app.routers import ai

app = FastAPI(title="AI Keyboard Backend", version="0.1.0")
app.include_router(ai.router)


@app.get("/health")
def health():
    return {"status": "ok"}