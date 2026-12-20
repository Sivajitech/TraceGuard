import httpx
import jwt
from fastapi import HTTPException, Request

from app.core.config import get_settings


JWKS_CACHE: dict[str, dict] = {}


async def fetch_jwks(url: str, *, refresh: bool = False) -> dict:
    if not refresh and url in JWKS_CACHE:
        return JWKS_CACHE[url]
    try:
        async with httpx.AsyncClient(timeout=5) as client:
            response = await client.get(url)
            response.raise_for_status()
            jwks = response.json()
    except (httpx.HTTPError, ValueError) as exc:
        raise HTTPException(status_code=503, detail="AUTH_PROVIDER_UNAVAILABLE") from exc

    if not isinstance(jwks, dict) or not isinstance(jwks.get("keys"), list):
        raise HTTPException(status_code=503, detail="AUTH_PROVIDER_UNAVAILABLE")
    JWKS_CACHE[url] = jwks
    return jwks


async def get_current_subject(request: Request) -> str:
    authorization = request.headers.get("Authorization", "")
    if not authorization.startswith("Bearer "):
        raise HTTPException(status_code=401, detail="MISSING_TOKEN")

    token = authorization.removeprefix("Bearer ").strip()
    settings = get_settings()

    if settings.cognito_region and settings.cognito_user_pool_id and settings.cognito_app_client_id:
        issuer = f"https://cognito-idp.{settings.cognito_region}.amazonaws.com/{settings.cognito_user_pool_id}"
        jwks_url = f"{issuer}/.well-known/jwks.json"
        try:
            header = jwt.get_unverified_header(token)
            jwks = await fetch_jwks(jwks_url)
            key_data = next((key for key in jwks["keys"] if key.get("kid") == header.get("kid")), None)
            if key_data is None:
                jwks = await fetch_jwks(jwks_url, refresh=True)
                key_data = next((key for key in jwks["keys"] if key.get("kid") == header.get("kid")), None)
            if key_data is None:
                raise jwt.InvalidTokenError("Unknown signing key")

            claims = jwt.decode(
                token,
                jwt.PyJWK(key_data).key,
                algorithms=["RS256"],
                issuer=issuer,
                options={
                    "verify_aud": False,
                    "require": ["exp", "iat", "sub", "token_use", "client_id"],
                },
            )
        except HTTPException:
            raise
        except jwt.PyJWTError as exc:
            raise HTTPException(status_code=401, detail="INVALID_TOKEN") from exc

        if claims.get("token_use") != "access" or claims.get("client_id") != settings.cognito_app_client_id:
            raise HTTPException(status_code=401, detail="INVALID_TOKEN")
        return claims["sub"]

    if settings.app_env.lower() != "development":
        raise HTTPException(status_code=401, detail="INVALID_TOKEN")
    if not token or token == "invalid":
        raise HTTPException(status_code=401, detail="INVALID_TOKEN")
    return token
