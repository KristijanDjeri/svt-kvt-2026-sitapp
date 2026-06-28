import os

STORAGE_DIR = os.getenv("STORAGE_DIR", "storage")
INTERNAL_SECRET = os.getenv("INTERNAL_SECRET", "sitapp-audio-internal-secret")
JWT_SECRET = os.getenv("JWT_SECRET", "sitapp-dev-jwt-secret-key-min-32-chars!")
ALLOWED_ORIGINS = os.getenv("ALLOWED_ORIGINS", "http://localhost:4200").split(",")
