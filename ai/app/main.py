import logging

from fastapi import FastAPI, Request
from app.api.v1.router import router as v1_router

app = FastAPI(title="Loggy AI")
app.include_router(v1_router)

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("loggy.ai")


@app.middleware("http")
async def log_request_body(request: Request, call_next):
    if request.method == "POST" and request.url.path.endswith("/decision-records/generate"):
        body = await request.body()
        if body:
            text = body.decode("utf-8", errors="replace")
            if len(text) > 2000:
                text = text[:2000] + "...(truncated)"
            logger.info("FastAPI request body: %s", text)
            print(f"FastAPI request body: {text}", flush=True)
        else:
            logger.info("FastAPI request body: <empty>")
            print("FastAPI request body: <empty>", flush=True)
    return await call_next(request)
