from collections import defaultdict, deque
from contextlib import asynccontextmanager
from time import monotonic

from fastapi import FastAPI, HTTPException, Request
from fastapi.exceptions import RequestValidationError
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse

from app.api.v1.router import router
from app.core.config import get_settings
from app.core.errors import api_error, http_exception_handler, validation_exception_handler


@asynccontextmanager
async def lifespan(app: FastAPI):
    get_settings().validate_runtime_configuration()
    yield


app = FastAPI(title="TraceGuard API", version="1.0", lifespan=lifespan)
app.add_middleware(
    CORSMiddleware,
    allow_origins=["http://localhost:8000"],
    allow_credentials=False,
    allow_methods=["GET", "POST", "PATCH", "DELETE"],
    allow_headers=["Authorization", "Content-Type", "Idempotency-Key", "X-Confirmation"],
)

request_buckets: dict[str, deque[float]] = defaultdict(deque)
RATE_LIMIT_PER_MINUTE = 120
MAX_RATE_LIMIT_CLIENTS = 10_000


@app.middleware("http")
async def rate_limit(request: Request, call_next):
    if not request.url.path.startswith("/api/v1/"):
        return await call_next(request)

    key = request.client.host if request.client else "unknown"
    now = monotonic()
    bucket = request_buckets.get(key)
    if bucket is not None:
        while bucket and now - bucket[0] > 60:
            bucket.popleft()
        if not bucket:
            request_buckets.pop(key, None)
            bucket = None

    if bucket is None:
        if len(request_buckets) >= MAX_RATE_LIMIT_CLIENTS:
            for client_key, client_bucket in tuple(request_buckets.items()):
                while client_bucket and now - client_bucket[0] > 60:
                    client_bucket.popleft()
                if not client_bucket:
                    request_buckets.pop(client_key, None)
            if len(request_buckets) >= MAX_RATE_LIMIT_CLIENTS:
                return api_error("RATE_LIMITED", "Too many requests. Please try again later.", 429)
        bucket = request_buckets[key]

    if len(bucket) >= RATE_LIMIT_PER_MINUTE:
        return api_error("RATE_LIMITED", "Too many requests. Please try again later.", 429)
    bucket.append(now)
    return await call_next(request)


app.add_exception_handler(HTTPException, http_exception_handler)
app.add_exception_handler(RequestValidationError, validation_exception_handler)


app.include_router(router)


@app.get("/health")
def health() -> dict:
    return {"status": "ok"}
