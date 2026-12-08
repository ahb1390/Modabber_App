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

## Authentication and sessions

Authentication is delegated to the Modabber portal. The application does not implement a separate username/password form, does not send credentials to an app-owned endpoint, and does not issue, read, or persist portal access or refresh tokens. Users enter credentials only in the portal's own login page; the portal server remains responsible for validating them and creating or expiring the session.

The current client embeds the portal in a cross-origin `iframe`. That makes the portal's session cookies subject to the WebView's third-party-cookie and tracking-prevention policies. The app cannot reliably repair a server-side cookie configuration or override a WebView's third-party-cookie policy. For an embedded cross-site login, the portal normally needs secure cookies with appropriate `SameSite` settings (for example, `SameSite=None; Secure` where supported), and the target WebView must permit the required cookie behavior.

The portal backend is not part of this repository, so implementing an independent token flow here would require a documented authentication API and server-side changes. Do not add password scraping, JavaScript injection to read portal storage, or app-side copying of session cookies.

## Important embedding check

The first implementation loads the portal inside an embedded frame. This requires the portal server to permit framing by the application. Before treating this as production-ready, verify the portal's `Content-Security-Policy` (`frame-ancestors`) and `X-Frame-Options` response headers and test the login, session persistence, upload and download flows on each target platform.

If the portal blocks framing, the site container must be replaced with a platform-appropriate top-level WebView integration; changing the application's own CSP cannot override the portal's framing policy.

## Development requirements

- Rust stable (Tauri 2.13 requires Rust 1.92 or newer).
- Dioxus CLI 0.7.10.
- Tauri CLI 2.13.0.
- The platform prerequisites from the [Tauri v2 prerequisites guide](https://v2.tauri.app/start/prerequisites/).

Install the CLIs:

```bash
cargo install dioxus-cli --version 0.7.10 --locked
npm install --global @tauri-apps/cli@2.13.0
rustup target add wasm32-unknown-unknown
```

Generate the platform icons from the checked-in SVG source, then run the desktop development build from the Tauri project directory:

```bash
cd src-tauri
tauri icon icons/icon.svg
tauri dev
```

## Build packages locally

Run the command for the platform you are building on.

### Linux

```bash
cd src-tauri
tauri icon icons/icon.svg
tauri build --bundles deb,rpm,appimage
```

### Windows

```powershell
cd src-tauri
tauri icon icons/icon.svg
tauri build --bundles msi
```

### Android

After installing the Android SDK, NDK and Java prerequisites:

```bash
cd src-tauri
tauri android init
tauri icon icons/icon.svg
tauri android build --apk
```

Tauri creates a universal APK by default. Do not add `--split-per-abi`.

## Continuous integration

The GitHub Actions workflow builds the requested packages on their native runners and uploads them as workflow artifacts. Android signing credentials still need to be configured before publishing a production-signed APK.

## License

See [LICENSE](LICENSE).
