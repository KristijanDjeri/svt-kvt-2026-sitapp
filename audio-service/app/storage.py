import json
import re
import uuid
from pathlib import Path

from fastapi import HTTPException, UploadFile, status

from app.config import STORAGE_DIR

FILE_ID_PATTERN = re.compile(r"^[a-f0-9]{32}$")
ALLOWED_CONTENT_TYPES = {
    "audio/webm",
    "audio/ogg",
    "audio/mpeg",
    "audio/mp4",
    "application/octet-stream",
}


def ensure_storage_dir() -> Path:
    storage_dir = Path(STORAGE_DIR)
    storage_dir.mkdir(parents=True, exist_ok=True)
    return storage_dir


def validate_file_id(file_id: str) -> str:
    if not FILE_ID_PATTERN.match(file_id):
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Invalid file id")
    return file_id


def audio_path(file_id: str) -> Path:
    validate_file_id(file_id)
    path = ensure_storage_dir() / f"{file_id}.webm"
    if not path.exists():
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Audio not found")
    return path


def metadata_path(file_id: str) -> Path:
    validate_file_id(file_id)
    return ensure_storage_dir() / f"{file_id}.meta.json"


async def save_audio_upload(
    upload: UploadFile,
    duration_seconds: int,
    conversation_id: int,
    allowed_user_ids: list[int],
) -> dict:
    content_type = (upload.content_type or "application/octet-stream").split(";", 1)[0].strip().lower()
    if content_type not in ALLOWED_CONTENT_TYPES:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Unsupported audio format",
        )

    file_id = uuid.uuid4().hex
    storage_dir = ensure_storage_dir()
    audio_file = storage_dir / f"{file_id}.webm"
    metadata_file = storage_dir / f"{file_id}.meta.json"

    data = await upload.read()
    if not data:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Empty audio file")

    audio_file.write_bytes(data)
    metadata = {
        "fileId": file_id,
        "conversationId": conversation_id,
        "durationSeconds": duration_seconds,
        "contentType": content_type,
        "allowedUserIds": allowed_user_ids,
    }
    metadata_file.write_text(json.dumps(metadata), encoding="utf-8")

    return {
        "fileId": file_id,
        "durationSeconds": duration_seconds,
        "contentType": content_type,
    }


def delete_audio(file_id: str) -> None:
    audio_file = audio_path(file_id)
    metadata_file = metadata_path(file_id)

    audio_file.unlink(missing_ok=True)
    metadata_file.unlink(missing_ok=True)
