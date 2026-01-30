# syntax=docker/dockerfile:1
FROM python:3.11-slim

WORKDIR /app

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1

# 의존성 먼저 복사 → 캐시 최적화
COPY requirements.txt .

# 필요 시 컴파일 도구(패키지 빌드 에러 날 때만 주석 해제)
# RUN apt-get update && apt-get install -y --no-install-recommends \
#     build-essential \
#   && rm -rf /var/lib/apt/lists/*

RUN pip install --no-cache-dir -r requirements.txt

# 소스 복사
COPY . .

EXPOSE 8000

# ✅ app/main.py 안의 FastAPI 인스턴스 이름이 app 이면 그대로 OK
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
