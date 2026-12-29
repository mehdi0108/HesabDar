# راهنمای ساخت و خروجی گرفتن از فایل APK برنامه حسابدار

سازنده: مهدی رهنما

پروژه برای ساخت فایل APK (نسخه آزمایشی Debug و نسخه نهایی Release) کاملاً آماده است. می‌توانید از هر یک از روش‌های زیر خروجی بگیرید:

---

## روش ۱: خروجی مستقیم از AI Studio (ساده‌ترین روش)
از منوی تنظیمات (Settings / Export) در AI Studio گزینه ساخت یا دریافت **APK / AAB** را انتخاب کنید تا فایل نصبی به‌صورت مستقیم آماده دانلود شود.

---

## روش ۲: ساخت خودکار با GitHub Actions (بدون نیاز به نصب ابزار)
فایل گردش‌کار آماده در مسیر `.github/workflows/build-apk.yml` اضافه شده است:
1. پروژه را در یک مخزن GitHub قرار دهید (Push).
2. در تب **Actions** روی اجرای **Build Android APK** کلیک کنید.
3. پس از پایان ساخت، فایل نصبی را از بخش **Artifacts** با نام `Hesabdar-debug-apk` دانلود کنید.

> برای ساخت نسخه **Release** در GitHub Actions، سه مقدار زیر را در `Settings > Secrets and variables > Actions` مخزن خود تعریف کنید:
> - `RELEASE_KEYSTORE_BASE64` (محتوای Base64 فایل keystore با alias به نام `upload`)
> - `STORE_PASSWORD`
> - `KEY_PASSWORD`

---

## روش ۳: ساخت با Android Studio
1. پروژه را دانلود (ZIP) و استخراج کنید و در **Android Studio** باز کنید.
2. صبر کنید تا Gradle Sync کامل شود.
3. از منوی بالا مسیر زیر را انتخاب کنید:
   - نسخه آزمایشی (Debug): **Build > Build Bundle(s) / APK(s) > Build APK(s)**
   - نسخه نهایی امضاشده (Release): **Build > Generate Signed App Bundle or APK > APK**

---

## روش ۴: ساخت از خط فرمان (Gradle CLI)
نیازمند **JDK 21** و **Android SDK** است (فایل `local.properties` را در سیستم شخصی خود فقط با مسیر SDK بسازید یا متغیر `ANDROID_SDK_ROOT` را تنظیم کنید).

### ساخت نسخه Debug:
```bash
chmod +x gradlew
./gradlew :app:assembleDebug
```
مسیر فایل خروجی:
```
app/build/outputs/apk/debug/app-debug.apk
```

### ساخت نسخه Release (امضاشده):
```bash
KEYSTORE_PATH=/path/to/my-upload-key.jks \
STORE_PASSWORD=your_store_password \
KEY_PASSWORD=your_key_password \
./gradlew :app:assembleRelease
```
مسیر فایل خروجی:
```
app/build/outputs/apk/release/app-release.apk
```

---

## نکات مهم پیش از خروجی
- فایل‌های `app/google-services.json` و `app/src/main/res/values/firebase_applet_config.xml` را حذف یا جابه‌جا نکنید؛ این فایل‌ها برای عملکرد همگام‌سازی ابری (Firestore)، ورود با گوگل و دستیار هوش مصنوعی ضروری هستند.
- قوانین حفظ کلاس‌ها برای Release/R8 در `app/proguard-rules.pro` تنظیم شده‌اند.
- نام بسته (Application ID): `com.aistudio.hesabdar.qmtvxb`
- نسخه: `1.0` (`versionCode = 1`)
- حداقل اندروید پشتیبانی‌شده: Android 7.0 (API 24) و هدف: API 37
