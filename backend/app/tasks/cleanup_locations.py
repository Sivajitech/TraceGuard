from app.core.database import SessionLocal
from app.core.retention import purge_expired_locations


def main() -> None:
    with SessionLocal() as db:
        deleted_count = purge_expired_locations(db)
    print(f"Deleted {deleted_count} expired location records.")


if __name__ == "__main__":
    main()
