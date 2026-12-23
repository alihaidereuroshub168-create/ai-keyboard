from fastapi import APIRouter, Header, HTTPException
from pydantic import BaseModel, Field

from app.core.config import APP_TOKEN, DAILY_LIMIT
from app.core.db import get_count, increment, init_db
from app.services.gemini import ask_gemini

router = APIRouter(prefix="/ai", tags=["ai"])

init_db()


class AskRequest(BaseModel):
    prompt: str = Field(min_length=1, max_length=4000)
    user_id: str = "anonymous"


@router.post("/ask")
async def ask(req: AskRequest, x_app_token: str = Header(default="")):
    # Token set hi na ho to bhi reject karo (khula darwaza nahi)
    if not APP_TOKEN or x_app_token != APP_TOKEN:
        raise HTTPException(status_code=401, detail="Ghalat app token")
    if get_count(req.user_id) >= DAILY_LIMIT:
        raise HTTPException(status_code=429, detail="Aaj ki limit khatam")
    try:
        reply = await ask_gemini(req.prompt)
    except Exception:
        raise HTTPException(status_code=502, detail="AI se jawab nahi aya")
    used = increment(req.user_id)
    return {"reply": reply, "used": used, "limit": DAILY_LIMIT}