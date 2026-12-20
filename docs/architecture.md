# TraceGuard Architecture

TraceGuard starts as a modular monolith. FastAPI exposes versioned device, location, and incident APIs backed by SQLAlchemy and PostgreSQL-compatible persistence.

The Android app will use MVVM, repositories, Room/DataStore, WorkManager, and the Fused Location Provider. Cognito will provide account authentication. AWS ECS Fargate and RDS PostgreSQL are deployment targets for a later milestone.
