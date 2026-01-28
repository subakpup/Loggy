from langchain_openai import ChatOpenAI
from app.core.config import settings

def get_llm():
    # temperature 낮추면 결과가 더 “형식적으로” 나옴
    return ChatOpenAI(
        model=settings.GMS_MODEL,
        api_key=settings.GMS_API_KEY,
        base_url=settings.GMS_BASE_URL,
        temperature=0.2,
    )