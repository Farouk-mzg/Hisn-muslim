# Hisn Dhikr (حصن الذكر) — Phase 1 MVP (Cloud-Build Ready)

تطبيق أندرويد أصلي مستقل (Kotlin + Jetpack Compose + Material 3 + WindowManager + Foreground Service) يعرض أذكاراً إسلامية موثقة داخل بطاقة مزخرفة هادئة تطفو على **يمين الشاشة** فوق التطبيقات الأخرى، وتختفي فوراً عند لمسها دون فتح التطبيق.

## البناء السحابي بدون PC عبر GitHub Actions (مجاني)

1. أنشئ مستودعاً (Repository) جديداً على GitHub من متصفح الهاتف.
2. فك ضغط `HisnDhikr-CloudBuild.zip` وارفع محتويات مجلد `HisnDhikr` إلى جذر المستودع (بما في ذلك المجلد المخفي `.github/workflows/android-build.yml`).
3. ادخل إلى تبويب **Actions** في GitHub، وشغّل **Build Android APK** (يعمل تلقائياً عند الرفع على `main` أو يدوياً عبر `Run workflow`).
4. يستخدم السيرفر `gradle/actions/setup-gradle@v4` مع **Gradle 8.9** و**JDK 17** مباشرةً، لذلك **لا يحتاج** لملف `gradle-wrapper.jar`.
5. بعد نجاح البناء، حمّل ملف `HisnDhikr-debug-apk` من قسم **Artifacts**، فك الضغط، وثبّت `app-debug.apk` على هاتفك.

## ملاحظة حول خدمات Zip2APK / Codemagic
- لا تحتاج لرفع `gradle-wrapper.jar` في GitHub Actions.
- إذا أردت لاحقاً استخدام خدمة تتطلب ملفات `gradlew` و`gradle-wrapper.jar`، يمكنك توليدها تلقائياً داخل GitHub Actions بتشغيل `gradle wrapper --gradle-version 8.9`.

## اختبار البطاقة العائمة على الهاتف
1. امنح صلاحية **العرض فوق التطبيقات الأخرى**.
2. فعّل **تشغيل التذكيرات** واسمح بالإشعارات (Android 13+).
3. اضغط **اختبار البطاقة الآن** للتحقق من ظهورها على الجهة اليمنى.
4. افتح المتصفح أو YouTube أو أي تطبيق آخر وجرّب لمس البطاقة لإخفائها مباشرة دون فتح التطبيق.
