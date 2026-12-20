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
uvicorn app.main:app --reload --port 8080
```

Open `http://localhost:8080/docs`.

Development mode accepts a bearer subject for local API testing:

```text
Authorization: Bearer test-user
```

Do not use development authentication in production. Configure Cognito values from `.env.example` to enable JWT verification.

## Run tests

```sh
cd backend
python3 -m pytest -q
```

## Docker

```sh
docker compose up --build
```

The API will be available on `http://localhost:8080`.
