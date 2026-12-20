# Security

The API never trusts a client-supplied owner identifier. Ownership is derived from the JWT subject.

Outside `APP_ENV=development`, startup requires Cognito region, user-pool ID, app-client ID, and a PostgreSQL URL using psycopg. Cognito access tokens must have a valid RS256 signature, issuer, expiration, `token_use=access`, and the configured `client_id`. ID tokens and development bearer subjects are rejected.

Location responses and deletion are restricted to the owning account. Each location submission requires an idempotency key; reuse with changed data and duplicate device timestamps are rejected. API requests are rate limited per client IP in each application process. Location history is automatically eligible for deletion after the configured retention period; a scheduled cleanup command performs deletion.
