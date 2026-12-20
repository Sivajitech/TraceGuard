# TraceGuard API Contracts

All API routes use `/api/v1` and require `Authorization: Bearer <token>`.

- `POST /devices` registers a device for the authenticated account.
- `GET /devices` lists devices owned by the authenticated account.
- `POST /devices/{device_id}/locations` submits a location. Requires a UUID `Idempotency-Key` header; identical retries return the original result, while altered or timestamp-replayed submissions are rejected.
- `DELETE /devices/{device_id}/locations` deletes the owner's complete location history.
- `GET /devices/{device_id}/locations/latest` returns the latest location.
- `GET /devices/{device_id}/locations?limit=50` returns location history.
- `POST /devices/{device_id}/incidents` opens a stolen-device incident.
- `PATCH /incidents/{incident_id}` resolves an incident.

Incident resolution requires `X-Confirmation: resolved`.

Location history is retained for 90 days by default. Override with `LOCATION_RETENTION_DAYS` and run `python -m app.tasks.cleanup_locations` on a daily schedule. The owner can also delete a device's full history immediately.

Errors use:

```json
{"error":{"code":"DEVICE_NOT_FOUND","message":"The requested device was not found."}}
```
