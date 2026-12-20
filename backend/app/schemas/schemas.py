from datetime import datetime
from typing import Literal

from pydantic import BaseModel, Field


class DeviceCreate(BaseModel):
    device_name: str = Field(min_length=1, max_length=40)
    platform: Literal["android"] = "android"
    device_model: str = Field(min_length=1, max_length=100)
    app_version: str = Field(min_length=1, max_length=30)


class DeviceResponse(BaseModel):
    id: str
    device_name: str
    status: str
    created_at: datetime


class DeviceListItem(BaseModel):
    id: str
    device_name: str
    status: str
    last_seen_at: datetime | None


class LocationCreate(BaseModel):
    latitude: float = Field(ge=-90, le=90)
    longitude: float = Field(ge=-180, le=180)
    accuracy: float = Field(ge=0)
    battery_level: int | None = Field(default=None, ge=0, le=100)
    source: str = Field(default="fused", max_length=20)
    recorded_at: datetime


class LocationResponse(BaseModel):
    success: bool
    location_id: str
    received_at: datetime


class LocationDeleteResponse(BaseModel):
    deleted_count: int


class LatestLocationResponse(BaseModel):
    device_id: str
    latitude: float
    longitude: float
    accuracy: float
    recorded_at: datetime
    age_seconds: int
    source: str


class IncidentCreate(BaseModel):
    incident_type: Literal["stolen"] = "stolen"
    description: str | None = Field(default=None, max_length=500)


class IncidentResponse(BaseModel):
    incident_id: str
    status: str
    device_status: str
    reported_at: datetime


class IncidentResolve(BaseModel):
    status: Literal["resolved"]
