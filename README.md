# TraceGuard

TraceGuard is a lost-and-stolen phone recovery application. The MVP is a modular monolith:

- Browser prototype in `prototype/`
- FastAPI backend in `backend/`
- Planned React dashboard in `dashboard/`
- Planned native Android app in `android/`
- AWS/Terraform deployment assets in `infrastructure/`

## Current MVP journey

1. Register an authenticated device.
2. Submit an owned device location.
3. View the latest location and history.
4. Report a stolen-device incident.
5. Resolve the incident with explicit confirmation.

## Run the browser prototype

```sh
python3 -m http.server 8000
```

Open `http://localhost:8000/prototype/`.

## Run the backend locally

```sh
cd backend
python3 -m pip install -r requirements.txt
alembic upgrade head
APP_ENV=development uvicorn app.main:app --reload --port 8080
```

Open `http://localhost:8080/docs`.

Development mode accepts a bearer subject for local API testing:

```text
Authorization: Bearer test-user
```

Development mode accepts simple bearer subjects for local API testing only. Outside development, startup requires Cognito region, user-pool ID, app-client ID, and a PostgreSQL connection using psycopg.

## Run tests

```sh
cd backend
python3 -m pytest -q
```

The test suite uses SQLite by default. To exercise PostgreSQL locally, start the database with `docker compose up -d db`, create an isolated test database, then run:

```sh
docker compose exec -T db createdb -U traceguard traceguard_test
cd backend
DATABASE_URL=postgresql+psycopg://traceguard:local-development-only@localhost:5432/traceguard_test alembic upgrade head
DATABASE_URL=postgresql+psycopg://traceguard:local-development-only@localhost:5432/traceguard_test alembic check
DATABASE_URL=postgresql+psycopg://traceguard:local-development-only@localhost:5432/traceguard_test TEST_DATABASE_URL=postgresql+psycopg://traceguard:local-development-only@localhost:5432/traceguard_test python3 -m pytest -q
```

GitHub Actions runs migrations, checks model/schema parity, and runs tests against PostgreSQL.

## Docker

```sh
docker compose up --build
```

Docker Compose starts PostgreSQL, runs Alembic migrations, and starts the API on `http://localhost:8080`.

Location history is retained for 90 days by default. Run `python -m app.tasks.cleanup_locations` daily to delete expired records; `LOCATION_RETENTION_DAYS` configures the retention window. Owners can also delete a device's full location history through the API.
