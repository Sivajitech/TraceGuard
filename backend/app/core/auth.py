import httpx
import jwt
from fastapi import HTTPException, Request

from app.core.config import get_settings


JWKS_CACHE: dict[str, dict] = {}


async def get_current_subject(request: Request) -> str:
    authorization = request.headers.get("Authorization", "")
    if not authorization.startswith("Bearer "):
        raise HTTPException(status_code=401, detail="MISSING_TOKEN")

    token = authorization.removeprefix("Bearer ").strip()
    settings = get_settings()

    if settings.cognito_region and settings.cognito_user_pool_id:
        issuer = f"https://cognito-idp.{settings.cognito_region}.amazonaws.com/{settings.cognito_user_pool_id}"
        jwks_url = f"{issuer}/.well-known/jwks.json"
        try:
            if "keys" not in JWKS_CACHE:
                async with httpx.AsyncClient(timeout=5) as client:
                    response = await client.get(jwks_url)
                    response.raise_for_status()
                    JWKS_CACHE["keys"] = response.json()

            header = jwt.get_unverified_header(token)
            key_data = next(
                (key for key in JWKS_CACHE["keys"].get("keys", []) if key.get("kid") == header.get("kid")),
                None,
            )
            if key_data is None:
                raise HTTPException(status_code=401, detail="INVALID_TOKEN")

            public_key = jwt.PyJWK(key_data).key
            claims = jwt.decode(
                token,
                public_key,
                algorithms=["RS256"],
                issuer=issuer,
                options={"verify_aud": False},
            )
            if settings.cognito_app_client_id and claims.get("client_id") != settings.cognito_app_client_id:
                raise HTTPException(status_code=401, detail="INVALID_TOKEN")
            subject = claims.get("sub")
            if not subject:
                raise HTTPException(status_code=401, detail="INVALID_TOKEN")
            return subject
        except HTTPException:
            raise
        except Exception:
            raise HTTPException(status_code=401, detail="INVALID_TOKEN")

    if settings.app_env != "development":
        raise HTTPException(status_code=401, detail="INVALID_TOKEN")
    if not token or token == "invalid":
        raise HTTPException(status_code=401, detail="INVALID_TOKEN")
    return token
