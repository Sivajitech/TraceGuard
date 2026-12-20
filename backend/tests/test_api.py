from datetime import datetime, timedelta, timezone
from time import monotonic
from uuid import uuid4

from conftest import auth
from app.main import RATE_LIMIT_PER_MINUTE, request_buckets


def register_device(client, subject="test-user"):
    response = client.post(
        "/api/v1/devices",
        headers=auth(subject),
        json={
            "device_name": "My Android",
            "platform": "android",
            "device_model": "Pixel",
            "app_version": "1.0.0",
        },
    )
    assert response.status_code == 201
    return response.json()


def location_payload(recorded_at=None):
    return {
        "latitude": 17.4401,
        "longitude": 78.3489,
        "accuracy": 12.5,
        "battery_level": 78,
        "source": "fused",
        "recorded_at": (recorded_at or datetime.now(timezone.utc)).isoformat(),
    }


def submit_location(client, device_id, *, key=None, subject="test-user", payload=None):
    return client.post(
        f"/api/v1/devices/{device_id}/locations",
        headers={**auth(subject), "Idempotency-Key": str(key or uuid4())},
        json=payload or location_payload(),
    )


def test_every_endpoint_requires_authentication(client):
    location = location_payload()
    requests = [
        ("get", "/api/v1/devices", {}),
        (
            "post",
            "/api/v1/devices",
            {"json": {"device_name": "Phone", "platform": "android", "device_model": "Pixel", "app_version": "1"}},
        ),
        (
            "post",
            "/api/v1/devices/not-owned/locations",
            {"headers": {"Idempotency-Key": str(uuid4())}, "json": location},
        ),
        ("delete", "/api/v1/devices/not-owned/locations", {}),
        ("get", "/api/v1/devices/not-owned/locations/latest", {}),
        ("get", "/api/v1/devices/not-owned/locations?limit=1", {}),
        ("post", "/api/v1/devices/not-owned/incidents", {"json": {"incident_type": "stolen"}}),
        (
            "patch",
            "/api/v1/incidents/not-owned",
            {"headers": {"X-Confirmation": "resolved"}, "json": {"status": "resolved"}},
        ),
    ]

    for method, path, kwargs in requests:
        response = getattr(client, method)(path, **kwargs)
        assert response.status_code == 401, (method, path, response.text)


def test_device_registration_listing_and_owner_isolation(client):
    device = register_device(client, "owner")
    assert device["status"] == "active"

    own_devices = client.get("/api/v1/devices", headers=auth("owner"))
    other_devices = client.get("/api/v1/devices", headers=auth("other"))
    assert [entry["id"] for entry in own_devices.json()["devices"]] == [device["id"]]
    assert other_devices.json()["devices"] == []


def test_location_validation_stale_time_idempotency_and_latest(client):
    device = register_device(client)
    missing_key = client.post(
        f"/api/v1/devices/{device['id']}/locations",
        headers=auth(),
        json=location_payload(),
    )
    assert missing_key.status_code == 422

    invalid = submit_location(client, device["id"], payload={**location_payload(), "latitude": 91})
    assert invalid.status_code == 422

    stale = submit_location(
        client,
        device["id"],
        payload=location_payload(datetime.now(timezone.utc) - timedelta(days=2)),
    )
    assert stale.status_code == 400

    key = uuid4()
    payload = location_payload(datetime.now(timezone.utc) - timedelta(seconds=30))
    submitted = submit_location(client, device["id"], key=key, payload=payload)
    replay = submit_location(client, device["id"], key=key, payload=payload)
    assert submitted.status_code == 200
    assert replay.status_code == 200
    assert replay.json()["location_id"] == submitted.json()["location_id"]

    altered_replay = submit_location(
        client,
        device["id"],
        key=key,
        payload={**payload, "latitude": 18},
    )
    assert altered_replay.status_code == 409

    repeated_timestamp = submit_location(
        client,
        device["id"],
        key=uuid4(),
        payload=payload,
    )
    assert repeated_timestamp.status_code == 409

    latest = client.get(
        f"/api/v1/devices/{device['id']}/locations/latest",
        headers=auth(),
    )
    assert latest.status_code == 200
    assert latest.json()["latitude"] == 17.4401
    assert latest.json()["age_seconds"] >= 0


def test_location_history_limit_and_delete(client):
    device = register_device(client)
    submit_location(client, device["id"])

    history = client.get(f"/api/v1/devices/{device['id']}/locations?limit=1", headers=auth())
    assert history.status_code == 200
    assert len(history.json()["locations"]) == 1

    invalid_limit = client.get(f"/api/v1/devices/{device['id']}/locations?limit=201", headers=auth())
    assert invalid_limit.status_code == 422

    deleted = client.delete(f"/api/v1/devices/{device['id']}/locations", headers=auth())
    assert deleted.status_code == 200
    assert deleted.json()["deleted_count"] == 1
    latest = client.get(f"/api/v1/devices/{device['id']}/locations/latest", headers=auth())
    assert latest.status_code == 404


def test_incident_create_duplicate_confirmation_and_resolve(client):
    device = register_device(client)
    incident_path = f"/api/v1/devices/{device['id']}/incidents"
    opened = client.post(
        incident_path,
        headers=auth(),
        json={"incident_type": "stolen", "description": "Phone reported stolen"},
    )
    assert opened.status_code == 201
    assert opened.json()["device_status"] == "lost"

    duplicate = client.post(incident_path, headers=auth(), json={"incident_type": "stolen"})
    assert duplicate.status_code == 409

    incident_id = opened.json()["incident_id"]
    missing_confirmation = client.patch(
        f"/api/v1/incidents/{incident_id}",
        headers=auth(),
        json={"status": "resolved"},
    )
    assert missing_confirmation.status_code == 422

    wrong_confirmation = client.patch(
        f"/api/v1/incidents/{incident_id}",
        headers={**auth(), "X-Confirmation": "no"},
        json={"status": "resolved"},
    )
    assert wrong_confirmation.status_code == 400

    resolved = client.patch(
        f"/api/v1/incidents/{incident_id}",
        headers={**auth(), "X-Confirmation": "resolved"},
        json={"status": "resolved"},
    )
    assert resolved.status_code == 200
    assert resolved.json()["device_status"] == "active"


def test_non_owner_cannot_submit_or_delete_location_or_manage_incidents(client):
    device = register_device(client, "owner")
    location = submit_location(client, device["id"], subject="owner")
    incident = client.post(
        f"/api/v1/devices/{device['id']}/incidents",
        headers=auth("owner"),
        json={"incident_type": "stolen"},
    )
    assert location.status_code == 200
    assert incident.status_code == 201

    headers = auth("other")
    assert submit_location(client, device["id"], subject="other").status_code == 404
    assert client.delete(f"/api/v1/devices/{device['id']}/locations", headers=headers).status_code == 404
    assert client.get(f"/api/v1/devices/{device['id']}/locations/latest", headers=headers).status_code == 404
    assert client.get(f"/api/v1/devices/{device['id']}/locations", headers=headers).status_code == 404
    assert client.post(
        f"/api/v1/devices/{device['id']}/incidents",
        headers=headers,
        json={"incident_type": "stolen"},
    ).status_code == 404
    assert client.patch(
        f"/api/v1/incidents/{incident.json()['incident_id']}",
        headers={**headers, "X-Confirmation": "resolved"},
        json={"status": "resolved"},
    ).status_code == 404


def test_rate_limit_returns_standard_error(client):
    request_buckets["testclient"].extend([monotonic()] * RATE_LIMIT_PER_MINUTE)
    response = client.get("/api/v1/devices", headers=auth())
    assert response.status_code == 429
    assert response.json()["error"]["code"] == "RATE_LIMITED"
