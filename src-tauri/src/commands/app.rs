const SITE_URL: &str = "https://yaranekhomeini.modabberonline.com";

#[tauri::command]
pub fn app_version() -> String {
    env!("CARGO_PKG_VERSION").to_owned()
}

#[tauri::command]
pub fn site_url() -> String {
    SITE_URL.to_owned()
}
