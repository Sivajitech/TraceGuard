from fastapi import Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from fastapi import HTTPException


def api_error(code: str, message: str, status_code: int) -> JSONResponse:
    return JSONResponse(status_code=status_code, content={"error": {"code": code, "message": message}})


async def validation_exception_handler(request: Request, exc: RequestValidationError) -> JSONResponse:
    return api_error("VALIDATION_ERROR", "The request contains invalid fields.", 422)


async def http_exception_handler(request: Request, exc: HTTPException) -> JSONResponse:
    codes = {
        400: ("BAD_REQUEST", "The request could not be completed."),
        401: ("UNAUTHORIZED", "A valid account token is required."),
        403: ("FORBIDDEN", "The requested device is not owned by this account."),
        404: ("DEVICE_NOT_FOUND", "The requested device was not found."),
        409: ("CONFLICT", "The resource state conflicts with the requested operation."),
        429: ("RATE_LIMITED", "Too many requests. Please try again later."),
        503: ("AUTH_PROVIDER_UNAVAILABLE", "Authentication is temporarily unavailable."),
    }
    code, message = codes.get(exc.status_code, ("REQUEST_FAILED", str(exc.detail)))
    return api_error(code, message, exc.status_code)
