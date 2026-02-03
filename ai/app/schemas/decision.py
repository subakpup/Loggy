from __future__ import annotations

from datetime import datetime
from typing import List, Optional

from pydantic import BaseModel, Field, field_validator


class CommitChat(BaseModel):
    id: Optional[int] = None
    scopeType: Optional[str] = None
    scopeId: Optional[int] = None
    userId: int
    chatType: Optional[str] = None
    content: str
    seq: Optional[int] = None
    sendAt: Optional[datetime] = None
    refChatId: Optional[int] = None

    @field_validator("sendAt", mode="before")
    @classmethod
    def _parse_send_at(cls, v):
        if v is None:
            return None
        if isinstance(v, datetime):
            return v
        if isinstance(v, list):
            try:
                parts = list(v)
                if len(parts) < 6:
                    return None
                year, month, day, hour, minute, second = parts[:6]
                nanos = parts[6] if len(parts) >= 7 else 0
                micros = int(nanos // 1000) if nanos else 0
                return datetime(year, month, day, hour, minute, second, micros)
            except Exception:
                return None
        return v


class AiDecisionRequest(BaseModel):
    commitChats: List[CommitChat] = Field(default_factory=list)
    issueName: str
    branches: List[str] = Field(default_factory=list)


class AiDecisionResponse(BaseModel):
    aiCommitSummary: str
