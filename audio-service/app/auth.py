import json

import jwt
from fastapi import HTTPException, status

from app.config import INTERNAL_SECRET, JWT_SECRET
from app.storage import metadata_path


def require_internal_secret(header_value: str | None) -> None:
    if header_value != INTERNAL_SECRET:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Forbidden")


def require_audio_access(authorization: str | None, file_id: str) -> None:
    if not authorization or not authorization.startswith("Bearer "):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Unauthorized")

    token = authorization.removeprefix("Bearer ").strip()

    try:
        payload = jwt.decode(token, JWT_SECRET, algorithms=["HS256"])
    except jwt.PyJWTError as exc:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid token") from exc

    user_id = payload.get("userId")
    if user_id is None:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid token")

    metadata = _read_metadata(file_id)
    allowed_user_ids = metadata.get("allowedUserIds", [])

    if int(user_id) not in {int(value) for value in allowed_user_ids}:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Forbidden")


def _read_metadata(file_id: str) -> dict:
    path = metadata_path(file_id)
    if not path.exists():
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Audio not found")

    return json.loads(path.read_text(encoding="utf-8"))
