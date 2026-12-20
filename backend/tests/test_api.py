from datetime import datetime, timedelta, timezone

from conftest import auth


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


def test_requires_authentication(client):
    response = client.post("/api/v1/devices", json={"device_name": "Phone", "device_model": "Pixel", "app_version": "1"})
    assert response.status_code == 401
    assert response.json()["error"]["code"] == "UNAUTHORIZED"


def test_owner_cannot_access_another_users_device(client):
    device = register_device(client, "owner")
    response = client.get(
        f"/api/v1/devices/{device['id']}/locations/latest",
        headers=auth("other"),
    )
    assert response.status_code == 404


def test_location_validation_and_latest_location(client):
    device = register_device(client)
    invalid = client.post(
        f"/api/v1/devices/{device['id']}/locations",
        headers=auth(),
        json={
            "latitude": 91,
            "longitude": 20,
            "accuracy": 10,
            "recorded_at": datetime.now(timezone.utc).isoformat(),
        },
    )
    assert invalid.status_code == 422

    recorded_at = datetime.now(timezone.utc) - timedelta(seconds=30)
    submitted = client.post(
        f"/api/v1/devices/{device['id']}/locations",
        headers=auth(),
        json={
            "latitude": 17.4401,
            "longitude": 78.3489,
            "accuracy": 12.5,
            "battery_level": 78,
            "source": "fused",
            "recorded_at": recorded_at.isoformat(),
        },
    )
    assert submitted.status_code == 200

    latest = client.get(
        f"/api/v1/devices/{device['id']}/locations/latest",
        headers=auth(),
    )
    assert latest.status_code == 200
    assert latest.json()["latitude"] == 17.4401
    assert latest.json()["age_seconds"] >= 0


def test_stolen_incident_and_resolution(client):
    device = register_device(client)
    opened = client.post(
        f"/api/v1/devices/{device['id']}/incidents",
        headers=auth(),
        json={"incident_type": "stolen", "description": "Phone reported stolen"},
    )
    assert opened.status_code == 201
    assert opened.json()["device_status"] == "lost"

    resolved = client.patch(
        f"/api/v1/incidents/{opened.json()['incident_id']}",
        headers={**auth(), "X-Confirmation": "resolved"},
        json={"status": "resolved"},
    )
    assert resolved.status_code == 200
    assert resolved.json()["device_status"] == "active"
