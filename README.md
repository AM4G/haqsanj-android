# حق‌سنج — اپلیکیشن اندروید (MVP متصل به API تولید)

اپلیکیشن بومی **حق‌سنج (`ir.hsai.app`)** با زبان **Kotlin** و رابط کاربری **Jetpack Compose (Material 3)** ساخته شده و مستقیماً به API تولید حق‌سنج در نشانی `https://hsai.ir/api/v1/` متصل است.

---

## معماری ناوبری و طراحی RTL فارسی

- **ناوبری کشو-محور + میان‌بر ابزارها در نوار بالا (`Drawer-first + TopBar Tools`):**
  صفحهٔ نخست با گفت‌وگوی حقوقی آغاز می‌شود تا فضای چت خلوت بماند؛ کشوی راست‌چین (`AppDrawer`) با نمایش مسیر فعال و میان‌بر «ابزارهای حقوقی» در `HsaTopBar` دسترسی سریع به همهٔ بخش‌ها را فراهم می‌کند.
- **سیستم طراحی فارسی و RTL:**
  - چیدمان راست‌به‌چپ سراسری (`LayoutDirection.Rtl`) و آیکون‌های `AutoMirrored` برای بازگشت و ارسال.
  - فونت متغیر **Vazirmatn** با وزن‌های واقعی `۴۰۰` تا `۸۰۰` و مقیاس تایپوگرافی خوانا در موبایل (`12sp` حداقل برچسب و `14sp–15sp` متن بدنه).
  - نمایش اعداد فارسی و قیمت‌های تومانی با قالب‌بندی بومی (`PersianFormatters`) و جهت `LTR` استاندارد برای فیلدهای ایمیل، رمز عبور و کد تأیید.
  - پشتیبانی کامل از Edge-to-Edge در Android 15 (SDK 35) با `statusBars`، `navigationBars` و `imePadding`.

---

## قابلیت‌های کلیدی نسخه MVP

- **چت هوشمند حقوقی با استریم SSE:**
  - دریافت پاسخ زنده با پارسر استاندارد SSE (پشتیبانی از خطوط چندگانه `data:`، حفظ فاصله‌ها و خطوط جدید، حذف رویداد خام `reasoning` و نمایش مرحلهٔ پردازش `stage`).
  - رندر **Markdown** (تیترها، متن پررنگ، فهرست‌ها و نقل‌قول) همراه با **استنادهای قانونی قابل کلیک** برای باز کردن مستقیم ماده در صفحهٔ قوانین.
  - امکان توقف استریم، کپی/اشتراک‌گذاری پاسخ، تلاش مجدد در خطا، ورود صوتی فارسی (`RecognizerIntent`) و مدیریت سابقهٔ گفتگوها.
- **احراز هویت و امنیت نشست:**
  - ورود با ایمیل/شماره موبایل و رمز عبور، ثبت‌نام، ورود با پیامک (OTP بر اساس تنظیمات `GET /config`) و ورود گوگل از طریق Chrome Custom Tabs و Android App Links (`https://hsai.ir/app/auth/callback`).
  - نگهداری امن توکن‌ها و پروفایل در **`EncryptedSharedPreferences` (`SessionManager`)** با مهاجرت خودکار از نسخهٔ پیشین (`v0.2.1`) و بازیابی ایمن در صورت خرابی Keystore.
  - نوسازی تک‌مسیره و هم‌زمان-امن توکن JWT (`Mutex` single-flight refresh) بدون پاک کردن نشست در خطاهای موقت شبکه و پاک‌سازی کامل حافظه هنگام خروج یا لغو همه نشست‌ها.
- **ابزارهای حقوقی:**
  - **اسکنر ابلاغیه و قرارداد:** انتخاب تصویر از گالری یا ثبت با دوربین (`TakePicture` + `FileProvider`)، فشرده‌سازی و کاهش ابعاد ایمن (`ImageCompressor` تا حداکثر `1600px` و `1.5MB`) یا تحلیل متن.
  - **جست‌وجوی قوانین و مادهٔ قانونی:** جست‌وجو در قوانین، مطالعهٔ متن رسمی و تبصره‌ها، اشتراک‌گذاری و پرسش مستقیم دربارهٔ ماده.
  - **اوراق و اسناد حقوقی:** ساخت سند هوشمند بر پایهٔ نوع سند، ویرایش پیش‌نویس و **دریافت فایل Word (`.docx`) با احراز هویت JWT** از طریق `DocumentDownloader` و باز کردن/اشتراک‌گذاری امن با `FileProvider`.
  - **مهلت‌های قانونی و یادآور:** انتخاب تاریخ با **تقویم شمسی (`JalaliDatePickerDialog`)**، تبدیل دقیق به میلادی و زمان‌بندی **یادآور محلی با `WorkManager`** (`Asia/Tehran` و مدیریت مجوز `POST_NOTIFICATIONS` در اندروید ۱۳ به بالا).
  - **اشتراک، پشتیبانی و راهنماها:** مشاهدهٔ پلن‌ها و پرداخت زیبال با بازگشت Deep Link و استعلام سرور (`billing/my-billing` و `me`)، ثبت و پیگیری تیکت پشتیبانی و راهنماهای شهروندی.

---

## ساخت پروژه و اجرای آزمون‌ها (Gradle Wrapper)

پروژه دارای Gradle Wrapper (`./gradlew`) است و روی JDK 17 و Android SDK 35 (با سازگاری `build-tools` `34.0.0` در نبود `35.0.0`) ساخته می‌شود:

```bash
# اجرای آزمون‌های واحد آفلاین (با OkHttp MockWebServer — بدون نیاز به اینترنت)
./gradlew --no-daemon --max-workers=2 :app:testDebugUnitTest

# اجرای بررسی Android Lint و کامپایل آزمون‌های ابزار دقیق (androidTest)
./gradlew --no-daemon --max-workers=2 :app:lintDebug :app:compileDebugAndroidTestKotlin

# اجرای اختیاری آزمون‌های دود API زنده علیه https://hsai.ir/api/v1/
./gradlew --no-daemon --max-workers=2 :app:testDebugUnitTest -PrunLiveApiTests=true

# ساخت نسخهٔ Debug و Release (APK و AAB)
./gradlew --no-daemon --max-workers=2 :app:assembleDebug
./gradlew --no-daemon --max-workers=2 :app:assembleRelease :app:bundleRelease
```

---

## امضای نسخه Release (Environment Variables / GitHub Secrets)

بخش `release` در `app/build.gradle.kts` با `isMinifyEnabled = true` و `isShrinkResources = true` (R8) تنظیم شده است. برای امضای رسمی نسخهٔ Release، متغیرهای محیطی زیر را (یا در GitHub Secrets) تنظیم کنید:

- `HSAI_KEYSTORE_PATH` (در محیط محلی: مسیر فایل `.jks` / `.keystore`)
- `HSAI_KEYSTORE_BASE64` (در GitHub Actions Secrets: محتوای Base64 فایل keystore که به‌صورت موقت رمزگشایی و پس از بیلد حذف می‌شود)
- `HSAI_KEYSTORE_PASSWORD`
- `HSAI_KEY_ALIAS`
- `HSAI_KEY_PASSWORD`

در صورت نبود این متغیرها در بیلد محلی، `assembleRelease` به‌طور خودکار از امضای `debug` برای آزمایش محلی استفاده می‌کند تا بیلد متوقف نشود.

---

## امنیت

- هیچ API key ثابت یا رمز کاربری در کد منبع یا بسته‌های خروجی APK/AAB ذخیره نمی‌شود.
- کل جریان‌های OAuth و پرداخت پس از بازگشت App Link به‌صورت سروری استعلام و تأیید می‌شوند.
