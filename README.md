# مدبر | Modabber

نسخه‌های دسکتاپ و اندروید مدبر، سامانه را مستقیماً در پنجرهٔ برنامه نمایش می‌دهند.

## معماری

- Linux و Windows: Electron همراه Chromium و بارگذاری مستقیم سایت در پنجرهٔ اصلی.
- Android: برنامهٔ بومی Kotlin با AndroidX AppCompat و Android System WebView؛ ساختار WebView، مدیریت مجوزها، فایل‌ها و دانلودها بر اساس الگوی برنامهٔ Yaraniha است.
- همهٔ مسیرهای HTTP/HTTPS از جمله ریدایرکت‌های ورود و میزبان‌های وابسته داخل WebView باز می‌شوند؛ لینک‌های تلفن، ایمیل و پیامک به برنامهٔ مناسب سیستم سپرده می‌شوند.
- ورود و نشست کاربر توسط خود سامانه مدیریت می‌شود؛ برنامه رمز عبور، کوکی یا توکن نشست را استخراج یا به سرویس دیگری ارسال نمی‌کند.

## نشانی سامانه

`https://yaranekhomeini.modabberonline.com`

## بسته‌ها

| پلتفرم | خروجی |
| --- | --- |
| Linux | `.deb`, `.rpm`, `.AppImage` |
| Windows | `.msi` |
| Android | فایل `.apk` برای نصب و آزمایش |

## اجرای دسکتاپ

نیازمند Node.js 24 یا جدیدتر:

```bash
npm install
node scripts/generate-icons.js
npm start
```

## ساخت Android

نیازمندی‌ها: JDK 17، Android SDK Platform 35 و Gradle 8.9 یا جدیدتر.

```bash
cd android
gradle --no-daemon :app:assembleDebug
```

APK در مسیر `android/app/build/outputs/apk/debug/app-debug.apk` ساخته می‌شود. خروجی CI از نوع Debug و با کلید توسعهٔ Android امضا می‌شود؛ برای انتشار رسمی باید نسخهٔ Release با کلید امضای اختصاصی پروژه ساخته شود.

## شبکه و امنیت

- خطاهای گواهی SSL هرگز نادیده گرفته نمی‌شوند.
- حالت Mixed Content روی Compatibility قرار گرفته تا منابع قدیمی HTTP در کنار HTTPS مانند WebView مرجع رفتار کنند.
- مجوزهای دوربین و میکروفون فقط در صورت درخواست خود سایت و پس از تأیید کاربر اندروید اعمال می‌شوند.
- ریدایرکت‌های HTTP/HTTPS به مرورگر خارجی منتقل نمی‌شوند.

## مجوز

GPL-3.0؛ متن مجوز در فایل `LICENSE` قرار دارد.


## انتشار نسخهٔ جدید

برای انتشار نسخه، مقدار `version` در `package.json` و مقدار `versionName` در `android/app/build.gradle` را یکسان به‌روزرسانی کن، سپس commit را روی `main` بفرست و تگ متناظر بساز. برای مثال، وقتی هر دو نسخه `0.1.3` هستند:

```bash
git tag v0.1.3
git push origin v0.1.3
```

گردش‌کار `Publish Release` به‌صورت خودکار بسته‌های Linux، Windows و Android را می‌سازد و پس از موفقیت همهٔ ساخت‌ها، آن‌ها را به GitHub Release همان تگ پیوست می‌کند. فایل Android فعلاً Preview/Debug است و در یادداشت انتشار با همین وضعیت مشخص می‌شود؛ برای APK پایدار و قابل‌به‌روزرسانی باید کلید امضای Release پروژه در GitHub Secrets تنظیم شود.
