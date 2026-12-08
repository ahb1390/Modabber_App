use dioxus::prelude::*;
use wasm_bindgen::JsCast;
use web_sys::{HtmlIFrameElement, Window};

const SITE_URL: &str = "https://yaranekhomeini.modabberonline.com";

fn device_is_online() -> bool {
    web_sys::window()
        .map(|window| window.navigator().on_line())
        .unwrap_or(false)
}

fn site_window() -> Option<Window> {
    let document = web_sys::window()?.document()?;
    let frame = document
        .get_element_by_id("modabber-site")?
        .dyn_into::<HtmlIFrameElement>()
        .ok()?;

    frame.content_window()
}

fn navigate_back() {
    if let Some(window) = site_window() {
        if let Ok(history) = window.history() {
            let _ = history.back();
        }
    }
}

fn navigate_home() {
    if let Some(window) = site_window() {
        let _ = window.location().set_href(SITE_URL);
    }
}

fn reload_site() {
    if let Some(window) = site_window() {
        let _ = window.location().reload();
    }
}

fn copy_site_link() {
    if let Some(window) = web_sys::window() {
        // Clipboard access is subject to the platform's secure-context permissions.
        let _ = window.navigator().clipboard().write_text(SITE_URL);
    }
}

#[component]
fn App() -> Element {
    let mut online = use_signal(device_is_online);
    let mut downloads_open = use_signal(|| false);
    let mut upload_help_open = use_signal(|| false);

    rsx! {
        document::Title { "مدبر" }

        main {
            class: "app-shell",
            header {
                class: "toolbar",
                div {
                    class: "brand",
                    div { class: "brand-mark", "M" }
                    div {
                        class: "brand-copy",
                        h1 { "مدبر" }
                        p { "همراه سامانه مدبر" }
                    }
                }

                nav {
                    class: "toolbar-actions",
                    aria_label: "ابزارهای پیمایش و سامانه",
                    button {
                        class: "toolbar-button",
                        title: "بازگشت",
                        aria_label: "بازگشت",
                        onclick: move |_| navigate_back(),
                        span { class: "button-icon", "←" }
                        span { class: "button-label", "بازگشت" }
                    }
                    button {
                        class: "toolbar-button",
                        title: "صفحه اصلی سامانه",
                        aria_label: "خانه",
                        onclick: move |_| navigate_home(),
                        span { class: "button-icon", "⌂" }
                        span { class: "button-label", "خانه" }
                    }
                    button {
                        class: "toolbar-button",
                        title: "بارگذاری مجدد",
                        aria_label: "بارگذاری مجدد",
                        onclick: move |_| reload_site(),
                        span { class: "button-icon", "↻" }
                        span { class: "button-label", "تازه‌سازی" }
                    }
                    button {
                        class: if downloads_open() { "toolbar-button active" } else { "toolbar-button" },
                        title: "راهنمای دانلودها",
                        aria_label: "دانلودها",
                        onclick: move |_| {
                            downloads_open.set(!downloads_open());
                            upload_help_open.set(false);
                        },
                        span { class: "button-icon", "↓" }
                        span { class: "button-label", "دانلودها" }
                    }
                    button {
                        class: if upload_help_open() { "toolbar-button active" } else { "toolbar-button" },
                        title: "راهنمای بارگذاری فایل",
                        aria_label: "بارگذاری فایل",
                        onclick: move |_| {
                            upload_help_open.set(!upload_help_open());
                            downloads_open.set(false);
                        },
                        span { class: "button-icon", "↑" }
                        span { class: "button-label", "بارگذاری" }
                    }
                    button {
                        class: "toolbar-button share-button",
                        title: "کپی پیوند سامانه",
                        aria_label: "اشتراک‌گذاری",
                        onclick: move |_| copy_site_link(),
                        span { class: "button-icon", "↗" }
                        span { class: "button-label", "اشتراک‌گذاری" }
                    }
                }

                div {
                    class: "connection-status",
                    span {
                        class: if online() { "status-dot online" } else { "status-dot offline" }
                    }
                    span {
                        class: "status-label",
                        if online() { "دستگاه آنلاین" } else { "بدون اتصال" }
                    }
                    button {
                        class: "status-refresh",
                        title: "بررسی دوباره اتصال دستگاه",
                        aria_label: "بررسی اتصال",
                        onclick: move |_| online.set(device_is_online()),
                        "بررسی"
                    }
                }
            }

            if !online() {
                aside {
                    class: "offline-banner",
                    span { class: "offline-symbol", "!" }
                    div {
                        strong { "اتصال شبکه در دسترس نیست" }
                        p { "اتصال دستگاه را بررسی کنید و سپس دوباره تلاش کنید." }
                    }
                    button {
                        class: "retry-button",
                        onclick: move |_| {
                            online.set(device_is_online());
                            reload_site();
                        },
                        "تلاش مجدد"
                    }
                }
            }

            if downloads_open() {
                aside {
                    class: "action-panel",
                    strong { "دانلودهای سامانه" }
                    p {
                        "در این نسخه، دریافت فایل از طریق پیوندها و کنترل‌های خود سامانه انجام می‌شود. مدیریت صف دانلود و انتخاب مسیر ذخیره در مرحله بعد تکمیل خواهد شد."
                    }
                    button {
                        class: "panel-close",
                        onclick: move |_| downloads_open.set(false),
                        "بستن"
                    }
                }
            }

            if upload_help_open() {
                aside {
                    class: "action-panel",
                    strong { "بارگذاری فایل" }
                    p {
                        "برای ارسال فایل، فرم بارگذاری مربوط را در سامانه باز کنید و فایل را از انتخاب‌گر دستگاه برگزینید. اتصال مستقیم به فرم‌های بارگذاری در حال بررسی است."
                    }
                    button {
                        class: "panel-close",
                        onclick: move |_| upload_help_open.set(false),
                        "بستن"
                    }
                }
            }

            section {
                class: "site-container",
                iframe {
                    id: "modabber-site",
                    class: "site-frame",
                    src: SITE_URL,
                    title: "سامانه مدبر",
                    allow: "clipboard-read; clipboard-write"
                }
            }
        }
    }
}

fn main() {
    dioxus::launch(App);
}
