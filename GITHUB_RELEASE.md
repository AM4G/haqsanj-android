# انتشار نسخه Release از طریق GitHub Actions

گردش‌کار `.github/workflows/android-release.yml` برای اجرای خودکار آزمون‌ها، بررسی Lint و ساخت و انتشار **`app-release.apk`** و **`app-release.aab`** پیکربندی شده است.

---

## رفتار گردش‌کار CI/CD

1. **در هر `push` (شاخه‌های `main` / `master`) و `pull_request`:**
   - اجرای `./gradlew --no-daemon --max-workers=2 :app:testDebugUnitTest :app:lintDebug :app:compileDebugAndroidTestKotlin`
   - آزمون‌های واحد به‌صورت آفلاین با `MockWebServer` اجرا می‌شوند و به شبکهٔ تولید وابسته نیستند.
   - گزارش Lint (`lint-results-debug.html` و `lint-results-debug.xml`) به‌عنوان Artifact ذخیره می‌شود.
2. **اجرای دستی (`workflow_dispatch`):**
   - دارای ورودی اختیاری `run_live_api_tests` (پیش‌فرض: `false`). با فعال کردن آن، آزمون‌های دود زنده (`-PrunLiveApiTests=true`) علیه `https://hsai.ir/api/v1/` نیز اجرا می‌شوند.
   - خروجی‌های `app-release.apk` و `app-release.aab` ساخته و در Artifacts بارگذاری می‌شوند.
3. **در زمان انتشار تگ نسخه (`v*` مانند `v0.2.1`):**
   - پس از عبور موفق آزمون‌ها و Lint، بسته‌های **`app-release.apk`** و **`app-release.aab`** (با R8 minify و resource shrinking) ساخته می‌شوند.
   - یک GitHub Release ایجاد شده و هر دو فایل `app-release.apk` و `app-release.aab` ضمیمه می‌شوند.

---

## تنظیم GitHub Secrets برای امضای رسمی Release

برای اینکه بیلدهای تگ `v*` با کلید انتشار رسمی امضا شوند، چهار Secret زیر را در تنظیمات مخزن (`Settings > Secrets and variables > Actions`) اضافه کنید:

| نام Secret | توضیح |
|---|---|
| `HSAI_KEYSTORE_BASE64` | خروجی Base64 فایل keystore (بدون فاصله یا خط اضافه: `base64 -w 0 release.jks`) |
| `HSAI_KEYSTORE_PASSWORD` | رمز فایل keystore (`storePassword`) |
| `HSAI_KEY_ALIAS` | نام مستعار کلید (`keyAlias`) |
| `HSAI_KEY_PASSWORD` | رمز کلید (`keyPassword`) |

> در حین اجرا، keystore به‌صورت موقت در پوشهٔ موقت Runner رمزگشایی می‌شود و پس از پایان بیلد در مرحلهٔ `if: always()` فوراً حذف می‌گردد. اگر این Secretها تنظیم نشده باشند، `assembleRelease` و `bundleRelease` با کلید `debug` امضا می‌شوند (مناسب آزمایش داخلی، نه انتشار در مارکت‌ها).

---

## نمونهٔ دستورات انتشار نسخه جدید

```bash
git checkout main
git pull
git tag v0.2.1
git push origin v0.2.1
```

> **توصیهٔ امنیتی:** هیچ‌گاه فایل `.jks`/`.keystore`، رمزها یا Personal Access Token (PAT) را داخل مخزن commit نکنید.
