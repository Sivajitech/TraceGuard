# TraceGuard Architecture

TraceGuard starts as a modular monolith. FastAPI exposes versioned device, location, and incident APIs backed by SQLAlchemy and PostgreSQL. Alembic migrations are applied before the API starts.

The Android app will use MVVM, repositories, Room/DataStore, WorkManager, and the Fused Location Provider. Cognito will provide account authentication. AWS ECS Fargate and RDS PostgreSQL are deployment targets for a later milestone.

Local Docker Compose provides PostgreSQL for integration testing. Production startup requires Cognito pool/client configuration and a PostgreSQL URL; development bearer subjects are enabled only in development mode.
