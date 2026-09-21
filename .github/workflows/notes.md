# CI Notes — Nerdgram (ریپوی پرایوت horizonpaz-create/Nerdgram)

## Secrets لازم (Settings → Secrets and variables → Actions)

| نام Secret | محتوا | چطور بسازیم |
|---|---|---|
| `NERDGRAM_KEYSTORE_B64` | فایل `release.keystore` به base64 | `base64 -w0 release.keystore` |
| `NERDGRAM_LOCAL_PROPERTIES` | محتوای local.properties به base64 | `printf 'KEYSTORE_PASS=...\nALIAS_NAME=nerdgram\nALIAS_PASS=...' | base64 -w0` |

### ساخت local.properties
```
KEYSTORE_PASS=<رمز keystore>
ALIAS_NAME=<نام alias>
ALIAS_PASS=<رمز alias>
```
(همان متغیرهایی که `TMessagesProj/build.gradle` از LOCAL_PROPERTIES می‌خواند؛
`TELEGRAM_APP_ID`/`TELEGRAM_APP_HASH` اختیاری‌اند — فعلاً کلید عمومی Nagram بیلد می‌شود.)

### ساخت keystore (بدون JDK محلی — در هر جایی که جاوا داریم یا با Docker)
```
keytool -genkeypair -v -keystore release.keystore -alias nerdgram \
  -keyalg RSA -keysize 4096 -validity 10950 \
  -storepass <STORE_PASS> -keypass <KEY_PASS> \
  -dname "CN=Nerdgram, OU=Personal, O=Pouya, L=Tabriz, C=IR"
```
⚠️ keystore را هرگز داخل ریپو کامیت نکن؛ فقط در Secret. اگر یک‌بار پاک شود،
آپدیت نصب‌شده روی گوشی دیگر با همان APK امضا نمی‌شود (باید حذف/نصب مجدد).

## ورژن کد
- `gradle.properties` → `APP_VERSION_CODE=7038`, `APP_VERSION_NAME=12.10.1`
- `TMessagesProj/build.gradle` خط 26 → `def verCode = 1248` (کد APK ما؛ هر ریلیس +1)
- اسم خروجی: `Nerdgram-v12.10.1(1248)-release_arm64-v8a.apk`

## Workflows
- `release-nerdgram.yml` — trigger: push به `main` (بدون فایل‌های md) یا دستی؛ آرتیفکت `Nerdgram-release`
- `debug-nerdgram.yml` — trigger: push به `dev` یا دستی؛ سریع‌تر (assembleDebug)؛ آرتیفکت `Nerdgram-debug`
- هر دو: keystore را از secret دیکود می‌کنند و debug هم با کلید release امضا می‌شود (تا آپدیت روی هم نصب شوند)
- **بدون آپلود تلگرامی/بات** (جاب upload.py حذف شد) — فقط artifact از خود صفحه Actions دانلود می‌شود

## نکته ریپوی پرایوت
Actions روی ریپوی پرایوت از سهمیه 2000 دقیقه/ماه استفاده می‌کند. بیلد کامل ~35-45 دقیقه،
اما بیلدهای بعدی با کش native خیلی سریع‌ترند. اولین بیلد و بیلد بعد از تغییر JNI سنگین‌ترین است.
