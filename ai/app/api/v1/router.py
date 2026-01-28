from fastapi import APIRouter
from app.services.llm import get_llm



router = APIRouter(prefix="/api/v1")

@router.get("/health")
def health():
    return {"ok": True}

# gms 연동 확인용 
@router.get("/gms-ping")
async def gms_ping():
    llm = get_llm()
    res = await llm.ainvoke("pong만 출력해줘")
    return {"content":res.content}

