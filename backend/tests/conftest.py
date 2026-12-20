import os

os.environ["APP_ENV"] = "development"
os.environ.setdefault("DATABASE_URL", os.environ.get("TEST_DATABASE_URL", "sqlite:///./test_traceguard.db"))

import pytest
from fastapi.testclient import TestClient
from sqlalchemy import create_engine
from sqlalchemy.engine import make_url
from sqlalchemy.orm import sessionmaker

from app.core.database import Base, get_db
from app.main import app, request_buckets


configured_database_url = os.environ.get("DATABASE_URL")
test_database_url = os.environ.get("TEST_DATABASE_URL")
if test_database_url is None:
    if configured_database_url and not configured_database_url.startswith("sqlite"):
        raise RuntimeError("Set TEST_DATABASE_URL to an isolated PostgreSQL test database before running tests.")
    test_database_url = "sqlite:///./test_traceguard.db"
if not test_database_url.startswith("sqlite"):
    database_name = make_url(test_database_url).database or ""
    if "test" not in database_name.lower().replace("-", "_").split("_"):
        raise RuntimeError("TEST_DATABASE_URL must point to a database with 'test' in its name.")
engine_args = {"connect_args": {"check_same_thread": False}} if test_database_url.startswith("sqlite") else {}
engine = create_engine(test_database_url, **engine_args)
TestingSessionLocal = sessionmaker(bind=engine, autoflush=False, autocommit=False)


def override_get_db():
    db = TestingSessionLocal()
    try:
        yield db
    finally:
        db.close()


@pytest.fixture
def db_session():
    db = TestingSessionLocal()
    try:
        yield db
    finally:
        db.close()


@pytest.fixture(autouse=True)
def clean_database():
    request_buckets.clear()
    Base.metadata.drop_all(bind=engine)
    Base.metadata.create_all(bind=engine)
    yield
    Base.metadata.drop_all(bind=engine)


@pytest.fixture
def client():
    app.dependency_overrides[get_db] = override_get_db
    with TestClient(app) as test_client:
        yield test_client
    app.dependency_overrides.clear()


def auth(subject: str = "test-user") -> dict[str, str]:
    return {"Authorization": f"Bearer {subject}"}
