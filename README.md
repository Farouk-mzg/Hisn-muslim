<div dir="rtl">

# 🌙 حصن المسلم

تطبيق أندرويد يذكّرك بالله وأنت تستعمل هاتفك: بطاقة هادئة تظهر فوق التطبيقات، وتختفي بلمسة.

## 📥 التحميل

### [⬇️ اضغط هنا لتحميل التطبيق](https://github.com/Farouk-mzg/Hisn-muslim/releases/latest/download/HisnAlMuslim.apk)

يعمل على Android 8 أو أحدث.

## ✨ المميزات

- بطاقة ذكر على قد الكتابة، في سطر واحد متى أمكن
- تذكير دوري بفاصل تختاره أنت
- مكتبة للأذكار والأدعية مع البحث والتصنيفات
- التحكم في شكل البطاقة وخطها ولونها وموضعها مع معاينة مباشرة
- أوقات هدوء
- يعمل بلا إنترنت ولا يقرأ محتوى تطبيقاتك

## ⚙️ التثبيت

1. حمّل الملف وافتحه، واسمح بالتثبيت من مصادر غير معروفة.
2. افتح التطبيق، وفعّل الأزرار تحت **«لكي يبقى التطبيق شغالاً»**:
   - الظهور فوق التطبيقات
   - الإشعارات
   - البطارية بلا قيود
   - التشغيل التلقائي
3. شغّل التذكير حتى تصير النقطة خضراء 🟢

**إذا كان زر الظهور فوق التطبيقات رماديّاً:** معلومات التطبيق ← ⋮ ← السماح بالإعدادات المقيّدة.

**عند التحديث:** إذا رفض الهاتف التثبيت، احذف النسخة القديمة أولاً.

## 📖 المصدر

الأذكار من كتاب «حصن المسلم» للشيخ سعيد بن علي بن وهف القحطاني رحمه الله.

الخطوط (Cairo وAmiri وAmiri Quran وNoto Naskh Arabic وTajawal) برخصة SIL Open Font License.

## 🤲

ادعوا لي ولوالديّ، فهذا العمل صدقة جارية عنهم.

صاحب التطبيق: [Farouk-mzg](https://github.com/Farouk-mzg)

</div>

---

## 🛠️ للمطوّرين / For developers

The Android source now lives directly in this repository (it used to ship as
`HisnAlMuslim-v3.zip`):

- `app/` — the Kotlin + Jetpack Compose app (`com.hisndhikr.app`)
- `gradle/libs.versions.toml` — dependency versions
- `tools/vendored-assets/` — fonts + logo vendored as base64 text, decoded
  at build time (see the README in that folder for why)
- `docs/CI_WORKFLOW.md` — the GitHub Actions workflow this repo should use

Build requirements: JDK 17, Android SDK platform 35 + build-tools 34/35,
Gradle 8.9 (there is no `gradle-wrapper.jar` in the repo yet; CI installs
Gradle itself). Then:

```bash
echo "sdk.dir=/path/to/android-sdk" > local.properties
gradle :app:assembleDebug        # debug APK
gradle :app:testDebugUnitTest    # unit tests
```

`local.properties`, keystores and build output are git-ignored; never commit
signing material.
