from datetime import datetime, timedelta, timezone
from uuid import uuid4

from app.core import retention
from app.core.config import Settings
from app.models.models import Device, Location, User


def test_purge_expired_location_records(db_session, monkeypatch):
    now = datetime.now(timezone.utc)
    monkeypatch.setattr(
        retention,
        "get_settings",
        lambda: Settings(location_retention_days=30),
    )
    user = User(cognito_sub="retention-user")
    db_session.add(user)
    db_session.flush()
    device = Device(
        owner_id=user.id,
        device_name="Retention phone",
        platform="android",
        device_model="Pixel",
        app_version="1",
    )
    db_session.add(device)
    db_session.flush()
    db_session.add_all(
        [
            Location(
                device_id=device.id,
                latitude=1,
                longitude=1,
                accuracy=5,
                source="fused",
                idempotency_key=str(uuid4()),
                recorded_at=now - timedelta(days=31),
            ),
            Location(
                device_id=device.id,
                latitude=2,
                longitude=2,
                accuracy=5,
                source="fused",
                idempotency_key=str(uuid4()),
                recorded_at=now - timedelta(days=1),
            ),
        ]
    )
    db_session.commit()

    deleted = retention.purge_expired_locations(db_session, now)

    assert deleted == 1
    assert db_session.query(Location).count() == 1
