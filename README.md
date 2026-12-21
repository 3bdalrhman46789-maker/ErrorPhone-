# ErrorPhone

ErrorPhone is a self-hosted cloud Android controller for Android 11 instances.
It provides a native Android UI, live screenshots, touch input, text input,
Android key controls, package launching, and direct APK installation.

The app automatically starts a cloud phone when opened after connection details are
configured. Sessions have no idle shutdown timer and remain active until stopped.

## Run the cloud server

Requirements:
- Linux host with Docker and the Docker daemon
- Android 11 support on the host kernel
- Enough CPU and RAM for each Redroid instance

```bash
cp .env.example .env
docker compose up -d --build
curl http://127.0.0.1:8080/api/status
```

Set `API_TOKEN` in `.env`, then enter the server URL and the same token in the app.
The server starts Android instances with Redroid and removes them when stopped.

The number of simultaneous phones is controlled by `MAX_SESSIONS`; it is not unlimited.
It is limited by CPU, RAM, storage, bandwidth, Docker host capacity, and licensing rules.

## Build APK

Push to `main` or run **Build ErrorPhone APK** in GitHub Actions.
Download `ErrorPhone-debug-apk` from the completed workflow artifacts.
