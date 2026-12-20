# Database Schema

The MVP uses UUID identifiers and UTC timestamps.

- `users`: Cognito subject, email, creation time
- `devices`: owner, name, platform, model, app version, status, last seen
- `locations`: device, coordinates, accuracy, battery, source, reported and received times
- `incidents`: device, type, description, status, report and resolution times

Indexes protect device ownership and location/incident history queries. Location submissions are also de-duplicated by device, coordinates, and reported timestamp.
