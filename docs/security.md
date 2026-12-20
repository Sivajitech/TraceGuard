# Security

The API never trusts a client-supplied owner identifier. Ownership is derived from the JWT subject.

With Cognito configured, the API validates the Cognito issuer and RS256 signing key, enforces the configured app client, and rejects invalid or expired tokens. Development mode accepts simple bearer subjects only and must not be used in production.

Location responses are restricted to the owning account. Incident resolution requires an explicit confirmation header.
