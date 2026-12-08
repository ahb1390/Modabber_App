# Modabber

A polished cross-platform companion for the Modabber platform, built with Rust, Tauri 2 and Dioxus.

## Target platforms and packages

| Platform | Release artifact |
| --- | --- |
| Linux | `.deb`, `.rpm`, `.AppImage` |
| Windows | `.msi` installer only |
| Android | One universal `.apk` |

The Android build intentionally does **not** use `--split-per-abi`, so the APK contains the supported Android ABIs in one package.

## Current implementation

This repository is at the foundation stage:

- A Rust/Dioxus application shell with a responsive toolbar.
- An embedded frame for the Modabber portal.
- Back, Home and Reload controls.
- A basic device-online indicator.
- A copy-link action for sharing the portal address.
- Information panels explaining that file selection and portal downloads currently use the portal's own controls.

Native download tracking, a managed upload flow, and a server-reachability monitor are not complete yet.

## Important embedding check

The first implementation loads the portal inside an embedded frame. This requires the portal server to permit framing by the application. Before treating this as production-ready, verify the portal's `Content-Security-Policy` (`frame-ancestors`) and `X-Frame-Options` response headers and test the login, upload and download flows.

If the portal blocks framing, the site container must be replaced with a platform-appropriate embedded-WebView integration; changing the application's own CSP cannot override the portal's framing policy.

## Development requirements

- Rust stable (Tauri 2.13 requires Rust 1.92 or newer).
- Dioxus CLI 0.7.11.
- Tauri CLI 2.13.0.
- The platform prerequisites from the [Tauri v2 prerequisites guide](https://v2.tauri.app/start/prerequisites/).

Install the CLIs:

```bash
cargo install dioxus-cli --version 0.7.11 --locked
cargo install tauri-cli --version 2.13.0 --locked
rustup target add wasm32-unknown-unknown
```

Run the desktop development build from the Tauri project directory:

```bash
cd src-tauri
cargo tauri dev
```

## Build packages locally

Run the command for the platform you are building on.

### Linux

```bash
cd src-tauri
cargo tauri build --bundles deb,rpm,appimage
```

### Windows

```powershell
cd src-tauri
cargo tauri build --bundles msi
```

### Android

After installing the Android SDK, NDK and Java prerequisites:

```bash
cd src-tauri
cargo tauri android init
cargo tauri android build --apk
```

Tauri creates a universal APK by default. Do not add `--split-per-abi`.

## Continuous integration

The GitHub Actions workflow builds the requested packages on their native runners and uploads them as workflow artifacts. Android signing credentials still need to be configured before publishing a production-signed APK.

## License

See [LICENSE](LICENSE).
