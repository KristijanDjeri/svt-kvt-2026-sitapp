import re

from fastapi import FastAPI, File, Form, Header, HTTPException, Request, UploadFile, status
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import FileResponse, Response

from app.auth import require_audio_access, require_internal_secret
from app.config import ALLOWED_ORIGINS
from app.storage import audio_path, delete_audio, save_audio_upload

app = FastAPI(title="SitApp Audio Service", version="1.0.0")

_BYTE_RANGE_PATTERN = re.compile(r"^\d*-\d*$")


def _parse_byte_range(range_spec: str, file_size: int) -> tuple[int, int]:
    if not _BYTE_RANGE_PATTERN.fullmatch(range_spec.strip()):
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Invalid Range header")

    start_text, _, end_text = range_spec.strip().partition("-")
    try:
        if start_text == "" and end_text != "":
            suffix_length = int(end_text)
            if suffix_length <= 0:
                raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Invalid Range header")
            start = max(0, file_size - suffix_length)
            end = file_size - 1
        elif start_text != "" and end_text == "":
            start = int(start_text)
            end = file_size - 1
        elif start_text != "" and end_text != "":
            start = int(start_text)
            end = min(int(end_text), file_size - 1)
        else:
            start = 0
            end = file_size - 1
    except ValueError as exc:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Invalid Range header",
        ) from exc

    if start < 0 or end < 0:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Invalid Range header")

    return start, end


app.add_middleware(
    CORSMiddleware,
    allow_origins=ALLOWED_ORIGINS,
    allow_credentials=True,
    allow_methods=["GET", "POST", "DELETE", "OPTIONS"],
    allow_headers=["*"],
)


@app.get("/api/health")
def health() -> dict:
    return {"status": "UP", "service": "sitapp-audio-service"}


@app.post("/api/audio/upload", status_code=201)
async def upload_audio(
    file: UploadFile = File(...),
    duration_seconds: int = Form(...),
    conversation_id: int = Form(...),
    allowed_user_ids: str = Form(...),
    x_internal_secret: str | None = Header(default=None),
) -> dict:
    require_internal_secret(x_internal_secret)

    user_ids = [int(value.strip()) for value in allowed_user_ids.split(",") if value.strip()]
    if not user_ids:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="allowed_user_ids is required")

    return await save_audio_upload(file, duration_seconds, conversation_id, user_ids)


@app.get("/api/audio/{file_id}")
def stream_audio(
    file_id: str,
    request: Request,
    authorization: str | None = Header(default=None),
) -> Response:
    require_audio_access(authorization, file_id)
    path = audio_path(file_id)
    file_size = path.stat().st_size
    range_header = request.headers.get("range")

    if not range_header:
        return FileResponse(path, media_type="audio/webm", filename=f"{file_id}.webm")

    units, _, range_spec = range_header.partition("=")
    if units.strip() != "bytes":
        return FileResponse(path, media_type="audio/webm", filename=f"{file_id}.webm")

    start, end = _parse_byte_range(range_spec, file_size)

    if start > end or start >= file_size:
        return Response(status_code=416, headers={"Content-Range": f"bytes */{file_size}"})

    chunk_size = end - start + 1
    with path.open("rb") as audio_file:
        audio_file.seek(start)
        data = audio_file.read(chunk_size)

    headers = {
        "Content-Range": f"bytes {start}-{end}/{file_size}",
        "Accept-Ranges": "bytes",
        "Content-Length": str(len(data)),
        "Content-Type": "audio/webm",
    }
    return Response(content=data, status_code=206, headers=headers)


@app.delete("/api/audio/{file_id}", status_code=204)
def remove_audio(
    file_id: str,
    x_internal_secret: str | None = Header(default=None),
) -> Response:
    require_internal_secret(x_internal_secret)
    delete_audio(file_id)
    return Response(status_code=204)


@app.get("/api/audio/{file_id}/internal")
def download_audio_internal(
    file_id: str,
    x_internal_secret: str | None = Header(default=None),
) -> FileResponse:
    require_internal_secret(x_internal_secret)
    path = audio_path(file_id)
    return FileResponse(path, media_type="audio/webm", filename=f"{file_id}.webm")
