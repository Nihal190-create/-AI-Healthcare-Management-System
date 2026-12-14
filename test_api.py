"""
Smoke test for the AI screening service.
Run from the ai-service/ folder with the service already running on port 8000:

    python test_api.py

Uses only the standard library (urllib) so it needs no extra installs.
Exit code 0 = all tests passed; non-zero = at least one test failed.
"""
import json
import os
import sys
import urllib.error
import urllib.request
from pathlib import Path

BASE_URL = os.getenv("AI_SERVICE_URL", "http://localhost:8000")
DEV_KEY = "dev-only-key-change-me"
TEST_IMAGE = None  # filled in by main()


def http(method, path, headers=None, body=None, timeout=10):
    req = urllib.request.Request(
        BASE_URL + path,
        data=body,
        headers=headers or {},
        method=method,
    )
    try:
        with urllib.request.urlopen(req, timeout=timeout) as r:
            return r.status, r.read().decode("utf-8", errors="replace")
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf-8", errors="replace")


def test_health():
    code, body = http("GET", "/health")
    ok = code == 200 and '"status":"ok"' in body
    print(f"[{'PASS' if ok else 'FAIL'}] GET /health -> {code}")
    return ok


def test_screen_without_key():
    # Minimal multipart with a dummy file
    boundary = "----smoke-boundary"
    body = (
        f"--{boundary}\r\n"
        'Content-Disposition: form-data; name="file"; filename="x.jpg"\r\n'
        "Content-Type: image/jpeg\r\n\r\n"
    ).encode() + b"\x00" + f"\r\n--{boundary}--\r\n".encode()
    code, _ = http(
        "POST", "/api/ai/screen",
        headers={"Content-Type": f"multipart/form-data; boundary={boundary}"},
        body=body,
    )
    ok = code == 401
    print(f"[{'PASS' if ok else 'FAIL'}] POST /api/ai/screen (no key) -> {code} (expected 401)")
    return ok


def test_screen_with_wrong_key():
    boundary = "----smoke-boundary"
    body = (
        f"--{boundary}\r\n"
        'Content-Disposition: form-data; name="file"; filename="x.jpg"\r\n'
        "Content-Type: image/jpeg\r\n\r\n"
    ).encode() + b"\x00" + f"\r\n--{boundary}--\r\n".encode()
    code, _ = http(
        "POST", "/api/ai/screen",
        headers={
            "Content-Type": f"multipart/form-data; boundary={boundary}",
            "X-API-Key": "wrong-key",
        },
        body=body,
    )
    ok = code == 401
    print(f"[{'PASS' if ok else 'FAIL'}] POST /api/ai/screen (wrong key) -> {code} (expected 401)")
    return ok


def test_screen_with_valid_image():
    if not TEST_IMAGE:
        print("[SKIP] No test image found on disk — create or set AI_TEST_IMAGE env var.")
        return None

    data = Path(TEST_IMAGE).read_bytes()
    boundary = "----smoke-boundary"
    filename = Path(TEST_IMAGE).name
    body = (
        f"--{boundary}\r\n"
        f'Content-Disposition: form-data; name="file"; filename="{filename}"\r\n'
        "Content-Type: image/jpeg\r\n\r\n"
    ).encode() + data + f"\r\n--{boundary}--\r\n".encode()

    code, resp = http(
        "POST", "/api/ai/screen",
        headers={
            "Content-Type": f"multipart/form-data; boundary={boundary}",
            "X-API-Key": os.getenv("AI_API_KEY", DEV_KEY),
        },
        body=body,
        timeout=30,
    )
    try:
        payload = json.loads(resp)
    except Exception:
        print(f"[FAIL] POST /api/ai/screen -> {code} (non-JSON response)")
        print(resp[:200])
        return False

    ok = (
        code == 200
        and payload.get("status") == "SUCCESS"
        and payload.get("prediction") is not None
        and payload.get("confidence") is not None
        and payload.get("disclaimer")
    )
    print(f"[{'PASS' if ok else 'FAIL'}] POST /api/ai/screen (valid image) -> {code} "
          f"status={payload.get('status')} prediction={payload.get('prediction')} "
          f"confidence={payload.get('confidence')}")
    if not ok:
        print(resp[:500])
    return ok


def find_test_image():
    # Prefer env var; else try the healthcare uploads folder
    env = os.getenv("AI_TEST_IMAGE")
    if env and Path(env).exists():
        return env
    uploads = Path("../uploads/medical-images")
    if uploads.exists():
        for p in uploads.glob("*.jpg"):
            return str(p)
        for p in uploads.glob("*.png"):
            return str(p)
    return None


def main():
    global TEST_IMAGE
    TEST_IMAGE = find_test_image()
    print(f"Testing AI service at {BASE_URL}")
    print(f"Test image: {TEST_IMAGE or '(none found)'}")
    print("-" * 60)

    results = [
        test_health(),
        test_screen_without_key(),
        test_screen_with_wrong_key(),
        test_screen_with_valid_image(),
    ]
    applicable = [r for r in results if r is not None]
    failed = [r for r in applicable if not r]
    passed = len(applicable) - len(failed)

    print("-" * 60)
    print(f"{passed}/{len(applicable)} tests passed")
    return 0 if not failed else 1


if __name__ == "__main__":
    sys.exit(main())