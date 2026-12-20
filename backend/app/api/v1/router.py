from datetime import datetime, timedelta, timezone
from uuid import UUID

from fastapi import APIRouter, Depends, Header, HTTPException, Query
from sqlalchemy import delete, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.core.auth import get_current_subject
from app.core.database import get_db
from app.models.models import Device, Incident, Location, User
from app.schemas.schemas import (
    DeviceCreate,
    DeviceListItem,
    DeviceResponse,
    IncidentCreate,
    IncidentResolve,
    IncidentResponse,
    LocationDeleteResponse,
    LatestLocationResponse,
    LocationCreate,
    LocationResponse,
)

router = APIRouter(prefix="/api/v1")


def normalized_utc(value: datetime) -> datetime:
    if value.tzinfo is None:
        return value.replace(tzinfo=timezone.utc)
    return value.astimezone(timezone.utc)


def get_or_create_user(
    db: Session,
    subject: str,
) -> User:
    user = db.scalar(select(User).where(User.cognito_sub == subject))
    if user is None:
        user = User(cognito_sub=subject)
        db.add(user)
        db.flush()
    return user


def owned_device(db: Session, device_id: str, user: User) -> Device:
    device = db.scalar(select(Device).where(Device.id == device_id, Device.owner_id == user.id))
    if device is None:
        raise HTTPException(status_code=404)
    return device


@router.post("/devices", response_model=DeviceResponse, status_code=201)
def register_device(
    payload: DeviceCreate,
    db: Session = Depends(get_db),
    subject: str = Depends(get_current_subject),
):
    user = get_or_create_user(db, subject)
    device = Device(owner_id=user.id, **payload.model_dump())
    db.add(device)
    db.commit()
    db.refresh(device)
    return device


@router.get("/devices")
def list_devices(
    db: Session = Depends(get_db),
    subject: str = Depends(get_current_subject),
) -> dict:
    user = get_or_create_user(db, subject)
    devices = db.scalars(select(Device).where(Device.owner_id == user.id).order_by(Device.created_at.desc()))
    return {"devices": [DeviceListItem.model_validate(device, from_attributes=True) for device in devices]}


@router.post("/devices/{device_id}/locations", response_model=LocationResponse)
def submit_location(
    device_id: str,
    payload: LocationCreate,
    idempotency_key: UUID = Header(..., alias="Idempotency-Key"),
    db: Session = Depends(get_db),
    subject: str = Depends(get_current_subject),
):
    user = get_or_create_user(db, subject)
    device = owned_device(db, device_id, user)

    recorded_at = normalized_utc(payload.recorded_at)

    existing = db.scalar(
        select(Location).where(
            Location.device_id == device_id,
            Location.idempotency_key == str(idempotency_key),
        )
    )
    if existing is not None:
        same_submission = (
            existing.latitude == payload.latitude
            and existing.longitude == payload.longitude
            and existing.accuracy == payload.accuracy
            and existing.battery_level == payload.battery_level
            and existing.source == payload.source
            and normalized_utc(existing.recorded_at) == recorded_at
        )
        if not same_submission:
            raise HTTPException(status_code=409)
        return LocationResponse(success=True, location_id=existing.id, received_at=existing.received_at)

    now = datetime.now(timezone.utc)
    if recorded_at > now + timedelta(minutes=5) or recorded_at < now - timedelta(hours=24):
        raise HTTPException(status_code=400, detail="STALE_TIMESTAMP")

    replay = db.scalar(
        select(Location).where(
            Location.device_id == device_id,
            Location.recorded_at == recorded_at,
        )
    )
    if replay is not None:
        raise HTTPException(status_code=409)

    received_at = now
    location = Location(
        device_id=device.id,
        latitude=payload.latitude,
        longitude=payload.longitude,
        accuracy=payload.accuracy,
        battery_level=payload.battery_level,
        source=payload.source,
        idempotency_key=str(idempotency_key),
        recorded_at=recorded_at,
        received_at=received_at,
    )
    device.last_seen_at = received_at
    db.add(location)
    try:
        db.commit()
    except IntegrityError as exc:
        db.rollback()
        raise HTTPException(status_code=409) from exc
    db.refresh(location)
    return LocationResponse(success=True, location_id=location.id, received_at=received_at)


@router.delete("/devices/{device_id}/locations", response_model=LocationDeleteResponse)
def delete_location_history(
    device_id: str,
    db: Session = Depends(get_db),
    subject: str = Depends(get_current_subject),
):
    user = get_or_create_user(db, subject)
    owned_device(db, device_id, user)
    result = db.execute(delete(Location).where(Location.device_id == device_id))
    db.commit()
    return LocationDeleteResponse(deleted_count=result.rowcount or 0)


@router.get("/devices/{device_id}/locations/latest", response_model=LatestLocationResponse)
def latest_location(
    device_id: str,
    db: Session = Depends(get_db),
    subject: str = Depends(get_current_subject),
):
    user = get_or_create_user(db, subject)
    owned_device(db, device_id, user)
    location = db.scalar(
        select(Location).where(Location.device_id == device_id).order_by(Location.recorded_at.desc())
    )
    if location is None:
        raise HTTPException(status_code=404)

    now = datetime.now(timezone.utc)
    recorded_at = location.recorded_at
    if recorded_at.tzinfo is None:
        recorded_at = recorded_at.replace(tzinfo=timezone.utc)
    return LatestLocationResponse(
        device_id=device_id,
        latitude=location.latitude,
        longitude=location.longitude,
        accuracy=location.accuracy,
        recorded_at=recorded_at,
        age_seconds=max(0, int((now - recorded_at).total_seconds())),
        source=location.source,
    )


@router.get("/devices/{device_id}/locations")
def location_history(
    device_id: str,
    limit: int = Query(default=50, ge=1, le=200),
    db: Session = Depends(get_db),
    subject: str = Depends(get_current_subject),
) -> dict:
    user = get_or_create_user(db, subject)
    owned_device(db, device_id, user)
    locations = db.scalars(
        select(Location).where(Location.device_id == device_id).order_by(Location.recorded_at.desc()).limit(limit)
    )
    return {
        "locations": [
            {
                "id": location.id,
                "latitude": location.latitude,
                "longitude": location.longitude,
                "accuracy": location.accuracy,
                "battery_level": location.battery_level,
                "source": location.source,
                "recorded_at": location.recorded_at,
                "received_at": location.received_at,
            }
            for location in locations
        ]
    }


@router.post("/devices/{device_id}/incidents", response_model=IncidentResponse, status_code=201)
def create_incident(
    device_id: str,
    payload: IncidentCreate,
    db: Session = Depends(get_db),
    subject: str = Depends(get_current_subject),
):
    user = get_or_create_user(db, subject)
    device = owned_device(db, device_id, user)
    existing = db.scalar(
        select(Incident).where(
            Incident.device_id == device_id,
            Incident.status == "open",
        )
    )
    if existing is not None:
        raise HTTPException(status_code=409)

    incident = Incident(
        device_id=device.id,
        incident_type=payload.incident_type,
        description=payload.description,
    )
    device.status = "lost"
    db.add(incident)
    db.commit()
    db.refresh(incident)
    return IncidentResponse(
        incident_id=incident.id,
        status=incident.status,
        device_status=device.status,
        reported_at=incident.reported_at,
    )


@router.patch("/incidents/{incident_id}")
def resolve_incident(
    incident_id: str,
    payload: IncidentResolve,
    confirmation: str = Header(..., alias="X-Confirmation"),
    db: Session = Depends(get_db),
    subject: str = Depends(get_current_subject),
) -> dict:
    if confirmation != "resolved":
        raise HTTPException(status_code=400, detail="CONFIRMATION_REQUIRED")

    user = get_or_create_user(db, subject)
    incident = db.scalar(select(Incident).where(Incident.id == incident_id))
    if incident is None:
        raise HTTPException(status_code=404)
    device = owned_device(db, incident.device_id, user)

    incident.status = "resolved"
    incident.resolved_at = datetime.now(timezone.utc)
    device.status = "active"
    db.commit()
    return {"incident_id": incident.id, "status": incident.status, "device_status": device.status}
