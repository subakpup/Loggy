from fastapi import APIRouter, HTTPException
from app.schemas.decision import AiDecisionRequest, AiDecisionResponse
from app.services.decision import generate_decision_summary
from app.services.llm import get_llm


router = APIRouter(prefix="/api/v1")

@router.get("/health")
def health():
    return {"ok": True}

# gms connectivity check
@router.get("/gms-ping")
async def gms_ping():
    llm = get_llm()
    res = await llm.ainvoke("respond only with 'pong'")
    return {"content": res.content}

@router.post("/decision-records/generate", response_model=AiDecisionResponse)
async def generate_decision(request: AiDecisionRequest):
    if not request.issueName.strip():
        raise HTTPException(status_code=400, detail="issueName is required")
    if not request.branches:
        raise HTTPException(status_code=400, detail="branches is required")

    summary = await generate_decision_summary(request)
    return AiDecisionResponse(aiCommitSummary=summary)
