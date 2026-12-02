# دفتر السيارة — مشروع Android (Kotlin + Jetpack Compose)

تطبيق لتسجيل مصاريف السيارة ومتابعة مواعيد تبديل زيت المحرك وقطع الغيار الروتينية.

## المحتوى
- `app/src/main/java/com/dafter/car/Store.kt` — نماذج البيانات، الحفظ في SharedPreferences بصيغة JSON، وحساب استحقاق الصيانة (`dueInfo`).
- `app/src/main/java/com/dafter/car/MainActivity.kt` — كل الواجهة (4 تبويبات: الرئيسية، المصاريف، الصيانة، إعدادات).
- `app/src/test/java/com/dafter/car/DueTest.kt` — اختبارات لحساب الاستحقاق (كم / أشهر / آخر الشهر).

لا توجد مكتبات خارجية غير Compose: التخزين بـ `org.json` المدمج في أندرويد، لذلك لا حاجة لـ Room أو KSP.

## البناء
1. افتح المجلد من Android Studio (Open → اختر مجلد `CarCare`). سيُنزِّل Gradle والـ SDK المطلوب تلقائياً.
2. لتوليد ملفات الـ wrapper إن طلبها: `Gradle → wrapper` من Android Studio، أو من الطرفية: `gradle wrapper`.
3. تشغيل الاختبارات: `./gradlew test`
4. ملف APK للتجربة: `./gradlew assembleDebug` → الناتج في `app/build/outputs/apk/debug/`
5. للنشر: `./gradlew assembleRelease` مع توقيع المفتاح (Build → Generate Signed App Bundle / APK).

## الإصدارات المستخدمة
AGP 8.7.3 • Kotlin 2.0.21 • Compose BOM 2024.10.00 • compileSdk 35 • minSdk 26 (لاستخدام `java.time` دون desugaring).

## حدود النسخة الحالية
- إدخال التاريخ نصي بصيغة `YYYY-MM-DD` (بدون DatePicker) لتبسيط الكود.
- لا تنبيهات (Notifications) — الحالة تظهر بالألوان داخل التطبيق فقط.
- لا تصدير/استيراد للنسخة الاحتياطية في نسخة أندرويد (موجود في نسخة الويب).
