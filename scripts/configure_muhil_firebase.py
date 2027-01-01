#!/usr/bin/env python3
"""Materialize the owner Firebase client config for the Muhil Music CI build."""
import base64
import json
import os
import sys
from pathlib import Path


def main():
    target = Path("muhilmusic/google-services.json")
    encoded = os.environ.get("MUHIL_MUSIC_CONFIG_B64", "")
    required = os.environ.get("REQUIRE_FIREBASE_CONFIG", "false").lower() == "true"
    if not encoded:
        if required:
            print("Firebase configuration missing for the owner build.", file=sys.stderr)
            return 1
        target.unlink(missing_ok=True)
        print("No owner configuration available; building a login-locked app.")
        return 0
    try:
        raw = base64.b64decode(encoded, validate=True)
        data = json.loads(raw)
        project = data["project_info"]
        if project["project_id"] != "muhil-music" or project["project_number"] != "1001420448808":
            raise ValueError("Unexpected Firebase project")
        client = next(c for c in data["client"] if c["client_info"]["android_client_info"]["package_name"] == "com.muhil.music")
        if client["client_info"]["mobilesdk_app_id"] != "1:1001420448808:android:5ee0ff66ea67ba3db9011d" or not client["api_key"][0]["current_key"]:
            raise ValueError("Invalid app registration")
        if "private_key" in data:
            raise ValueError("Unexpected service-account key")
    except (ValueError, KeyError, TypeError, StopIteration, IndexError):
        print("Invalid Music App Firebase client configuration.", file=sys.stderr)
        return 1
    target.write_bytes(raw)
    print("Verified Firebase Android configuration for muhil-music / com.muhil.music.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
