from datetime import datetime, timedelta, timezone

from sqlalchemy import delete
from sqlalchemy.orm import Session

from app.core.config import get_settings
from app.models.models import Location


def purge_expired_locations(db: Session, now: datetime | None = None) -> int:
    current_time = now or datetime.now(timezone.utc)
    cutoff = current_time - timedelta(days=get_settings().location_retention_days)
    result = db.execute(delete(Location).where(Location.recorded_at < cutoff))
    db.commit()
    return result.rowcount or 0
