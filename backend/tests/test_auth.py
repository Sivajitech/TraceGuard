import asyncio
import json
import time
from unittest.mock import patch

import jwt
import pytest
from cryptography.hazmat.primitives.asymmetric import rsa
from fastapi import HTTPException
from starlette.requests import Request

from app.core import auth
from app.core.config import Settings


ISSUER = "https://cognito-idp.us-east-1.amazonaws.com/us-east-1_testpool"
JWKS_URL = f"{ISSUER}/.well-known/jwks.json"
CLIENT_ID = "expected-client"


def request_with_token(token: str) -> Request:
    return Request(
        {
            "type": "http",
            "headers": [(b"authorization", f"Bearer {token}".encode())],
        }
    )


@pytest.fixture
def cognito_keys():
    private_key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
    public_jwk = json.loads(jwt.algorithms.RSAAlgorithm.to_jwk(private_key.public_key()))
    public_jwk.update({"kid": "test-key", "alg": "RS256", "use": "sig"})
    settings = Settings(
        app_env="production",
        database_url="postgresql+psycopg://user:pass@localhost/db",
        cognito_region="us-east-1",
        cognito_user_pool_id="us-east-1_testpool",
        cognito_app_client_id=CLIENT_ID,
    )
    auth.JWKS_CACHE.clear()
    auth.JWKS_CACHE[JWKS_URL] = {"keys": [public_jwk]}
    with patch.object(auth, "get_settings", return_value=settings):
        yield private_key, settings
    auth.JWKS_CACHE.clear()


def make_token(private_key, **overrides) -> str:
    now = int(time.time())
    claims = {
        "iss": ISSUER,
        "sub": "cognito-user",
        "client_id": CLIENT_ID,
        "token_use": "access",
        "iat": now,
        "exp": now + 300,
    }
    claims.update(overrides)
    return jwt.encode(claims, private_key, algorithm="RS256", headers={"kid": "test-key"})


def test_accepts_valid_cognito_access_token(cognito_keys):
    private_key, _ = cognito_keys
    subject = asyncio.run(auth.get_current_subject(request_with_token(make_token(private_key))))
    assert subject == "cognito-user"


@pytest.mark.parametrize(
    "overrides",
    [
        {"token_use": "id"},
        {"client_id": "different-client"},
        {"iss": "https://wrong-issuer.example"},
        {"exp": int(time.time()) - 10},
        {"exp": None},
    ],
)
def test_rejects_invalid_access_token_claims(cognito_keys, overrides):
    private_key, _ = cognito_keys
    token = make_token(private_key, **overrides)
    with pytest.raises(HTTPException) as exc_info:
        asyncio.run(auth.get_current_subject(request_with_token(token)))
    assert exc_info.value.status_code == 401


def test_rejects_invalid_signature(cognito_keys):
    private_key, _ = cognito_keys
    other_key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
    token = make_token(other_key)
    with pytest.raises(HTTPException) as exc_info:
        asyncio.run(auth.get_current_subject(request_with_token(token)))
    assert exc_info.value.status_code == 401


def test_rejects_non_cognito_tokens_outside_development():
    settings = Settings(
        app_env="production",
        database_url="postgresql+psycopg://user:pass@localhost/db",
    )
    with patch.object(auth, "get_settings", return_value=settings):
        with pytest.raises(HTTPException) as exc_info:
            asyncio.run(auth.get_current_subject(request_with_token("development-subject")))
    assert exc_info.value.status_code == 401


def test_production_settings_require_cognito_and_postgres():
    settings = Settings(app_env="production", database_url="sqlite:///./traceguard.db")
    with pytest.raises(RuntimeError, match="COGNITO_APP_CLIENT_ID"):
        settings.validate_runtime_configuration()

    configured = Settings(
        app_env="production",
        database_url="postgresql+psycopg://user:pass@localhost/db",
        cognito_region="us-east-1",
        cognito_user_pool_id="us-east-1_testpool",
        cognito_app_client_id=CLIENT_ID,
    )
    configured.validate_runtime_configuration()


def test_default_settings_fail_closed(monkeypatch):
    monkeypatch.delenv("APP_ENV", raising=False)
    settings = Settings(_env_file=None)
    assert settings.app_env == "production"
    with pytest.raises(RuntimeError, match="COGNITO_REGION"):
        settings.validate_runtime_configuration()
