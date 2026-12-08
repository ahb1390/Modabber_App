# مدبر | Modabber

نسخه‌های دسکتاپ و اندروید مدبر، سایت را مستقیماً داخل پنجرهٔ برنامه نمایش می‌دهند؛ هیچ صفحهٔ واسط یا iframe برای باز کردن سامانه وجود ندارد.

## معماری

- Linux و Windows: برنامه با Electron اجرا می‌شود و Chromium همراه Electron، سایت مدبر را مستقیماً در پنجرهٔ اصلی باز می‌کند.
- Android: برنامهٔ بومی Java از Android System WebView استفاده می‌کند و همان نشانی را مستقیماً بارگذاری می‌کند. موتور WebView در دستگاه‌های اندرویدی مبتنی بر Chromium است و از مؤلفهٔ WebView نصب‌شده روی خود دستگاه استفاده می‌کند.
- هر دو نسخه در صورت قطع اتصال، صفحهٔ آفلاین فارسی و امکان تلاش مجدد دارند.
- ورود و نشست کاربر توسط خود سامانه مدیریت می‌شود؛ برنامه رمز عبور، کوکی یا توکن نشست را استخراج یا به سرویس دیگری ارسال نمی‌کند.

## نشانی سامانه

`https://yaranekhome.modabberonline.com`

## بسته‌ها

| پلتفرم | خروجی |
| --- | --- |
| Linux | `.deb`, `.rpm`, `.AppImage` |
| Windows | `.msi` |
| Android | یک فایل `.apk` برای نصب و آزمایش |

## اجرای دسکتاپ

نیازمند Node.js 24 یا جدیدتر:

```bash
npm install
node scripts/generate-icons.js
npm start
```

ساخت بسته‌های Linux:

```bash
npm run dist:linux -- --publish never
```

ساخت بستهٔ Windows (با WiX Toolset نصب‌شده):

```powershell
npm run dist:win -- --publish never
```

فایل‌های دسکتاپ در پوشهٔ `release/` قرار می‌گیرند.

## ساخت Android

نیازمندی‌ها: JDK 17، Android SDK Platform 35 و Gradle 8.9 یا جدیدتر.

```bash
cd android
gradle :app:assembleDebug
```

APK نصب‌پذیر در مسیر زیر ساخته می‌شود:

```
android/app/build/outputs/apk/debug/app-debug.apk
```

خروجی فعلی CI از نوع Debug و با کلید توسعهٔ Android امضا می‌شود؛ برای انتشار رسمی در فروشگاه، باید نسخهٔ Release با کلید امضای اختصاصی پروژه ساخته شود.

## مجوز

GPL-3.0؛ متن مجوز در فایل `LICENSE` قرار دارد.
