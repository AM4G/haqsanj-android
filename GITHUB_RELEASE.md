# انتشار پیش‌نمایش از طریق GitHub Actions

در این نشست امکان ساخت مخزن یا انتشار مستقیم در GitHub ندارم؛ اتصال GitHub برای این گفت‌وگو در دسترس نیست و توکن شخصی که در پیام آمده را استفاده نمی‌کنم. فایل workflow آماده است تا پس از انتقال پروژه به مخزن GitHub، خود GitHub بیلد و Release پیش‌نمایش را انجام دهد.

1. توکن شخصی ارسال‌شده را در تنظیمات GitHub **Revoke** کنید؛ چون داخل گفت‌وگو افشا شده است.
2. یک مخزن خالی در حساب خود بسازید و محتوای `haqsanj-android` را به آن push کنید. هیچ PAT را داخل فایل، URL یا commit قرار ندهید.
3. در مخزن، Actions را فعال نگه دارید.
4. یک tag مانند `v0.1.0` بسازید و push کنید. Workflow مسیر `.github/workflows/android-release.yml` با `GITHUB_TOKEN` داخلی GitHub، APK پیش‌نمایش را می‌سازد و Release ایجاد می‌کند.

نمونهٔ دستورات محلی (بدون قراردادن توکن در command):

```bash
git init
git add .
git commit -m "Initial HaqSanj Android UI preview"
git branch -M main
git remote add origin <آدرس مخزن خالی که خودتان ساخته‌اید>
git push -u origin main
git tag v0.1.0
git push origin v0.1.0
```

> این workflow فعلاً `app-debug.apk` را با برچسب **UI Preview** منتشر می‌کند. APK آن امضای debug دارد و برای انتشار production/فروشگاه مناسب نیست. پیش از release تولید باید API و آزمون‌ها تکمیل و signing key در GitHub Secrets تنظیم شود.
