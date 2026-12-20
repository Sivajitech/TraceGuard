# TraceGuard API Contracts

All API routes use `/api/v1` and require `Authorization: Bearer <token>`.

- `POST /devices` registers a device for the authenticated account.
- `GET /devices` lists devices owned by the authenticated account.
- `POST /devices/{device_id}/locations` submits a location.
- `GET /devices/{device_id}/locations/latest` returns the latest location.
- `GET /devices/{device_id}/locations?limit=50` returns location history.
- `POST /devices/{device_id}/incidents` opens a stolen-device incident.
- `PATCH /incidents/{incident_id}` resolves an incident.

Incident resolution requires `X-Confirmation: resolved`.

Errors use:

```json
{"error":{"code":"DEVICE_NOT_FOUND","message":"The requested device was not found."}}
```
