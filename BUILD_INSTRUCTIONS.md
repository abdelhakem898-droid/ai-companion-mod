# تعليمات البناء - AI Companion Mod

## 🚀 البناء السريع (GitHub Actions - موصى به)

أسهل طريقة للحصول على ملف JAR بدون تثبيت أي شيء محلياً:

### 1. إنشاء مستودع GitHub
```bash
# في مجلد المود
cd "C:\Users\Djelloul PC\Desktop\My work\Nouveau dossier (2)\ai-companion-mod"

# تهيئة Git
git init
git add .
git commit -m "Initial commit: AI Companion Mod"

# إنشاء مستودع على GitHub (عبر الموقع github.com/new)
# ثم ربطه
git remote add origin https://github.com/YOUR_USERNAME/ai-companion-mod.git
git branch -M main
git push -u origin main
```

### 2. البناء التلقائي
بمجرد رفع الكود، **GitHub Actions سيبني المود تلقائياً**:
- اذهب إلى تبويب **Actions** في مستودعك
- سترى "Build AI Companion Mod" يعمل
- عند الانتهاء، اضغط على الـ workflow → **Artifacts** → حمل `ai-companion-mod-<number>.zip`
- بداخله ملف `ai-companion-mod-1.0.0.jar`

### 3. إصدار رسمي (Release)
```bash
# إنشاء تاج إصدار
git tag v1.0.0
git push origin v1.0.0
```
هذا سيطلق بناء وينشئ **Release** على GitHub مع ملف JAR جاهز للتحميل!

---

## 🛠️ البناء محلياً (إذا كنت تفضل ذلك)

### المتطلبات
- **Java 17+** (JDK وليس JRE فقط)
- **Gradle 8.5+** (أو استخدم wrapper)

### تثبيت المتطلبات

#### Windows (Chocolatey)
```powershell
# كمسؤول
choco install openjdk17 gradle
```

#### Windows (Scoop)
```powershell
scoop install temurin17-jdk gradle
```

#### يدوياً
1. حمل **Eclipse Temurin JDK 17** من: https://adoptium.net/temurin/releases/?version=17
2. حمل **Gradle 8.5** من: https://gradle.org/releases/
3. أضفهما لـ PATH

### البناء
```powershell
cd "C:\Users\Djelloul PC\Desktop\My work\Nouveau dossier (2)\ai-companion-mod"

# أول مرة فقط - إنشاء wrapper
gradle wrapper --gradle-version 8.5

# البناء
./gradlew.bat build

# النتيجة
# build/libs/ai-companion-mod-1.0.0.jar
```

### تشغيل العميل للاختبار
```powershell
./gradlew.bat runClient
```

### تشغيل السيرفر للاختبار
```powershell
./gradlew.bat runServer
```

---

## 📦 ملف JAR النهائي

بعد البناء الناجح، ستجد:
```
build/libs/
├── ai-companion-mod-1.0.0.jar          ← هذا هو ملف المود (ضعه في mods/)
├── ai-companion-mod-1.0.0-sources.jar  ← كود المصدر (للتطوير)
└── ai-companion-mod-1.0.0-dev.jar      ← للبيئة التطويرية
```

**انسخ `ai-companion-mod-1.0.0.jar` إلى مجلد `mods` في ماينكرافت مع Epic Fight و Punchy.**

---

## 🔧 استكشاف الأخطاء

### "Could not find Java"
```powershell
# تأكد من JAVA_HOME
echo $env:JAVA_HOME
# يجب أن يشير لمجلد JDK 17 مثل: C:\Program Files\Eclipse Adoptium\jdk-17.0.x.x-hotspot
```

### "Gradle wrapper not found"
```powershell
gradle wrapper --gradle-version 8.5
```

### أخطاء Mixin
إذا ظهرت أخطاء متعلقة بـ Mixin:
```powershell
./gradlew.bat clean build
```

### نفاد الذاكرة
في `gradle.properties`:
```properties
org.gradle.jvmargs=-Xmx4G -Dfile.encoding=UTF-8
```

---

## 📋 التحقق من البناء

الملف JAR يجب أن يحتوي على:
- `META-INF/mods.toml` - بيانات المود
- `META-INF/mixins.aicompanion.json` - إعدادات Mixin
- `com/djelloul/aicompanion/**/*.class` - الكود المترجم
- `assets/aicompanion/**` - الموارد (اللغات، القواميس)

استخدم أي أداة فك ضغط (WinRAR، 7-Zip) لتفقد محتويات الـ JAR.

---

## 🎮 بعد التثبيت

1. شغل ماينكرافت مع **Forge 1.20.1 (47.2.0+)**
2. تأكد من وجود **Epic Fight** و **Punchy** في مجلد `mods`
3. ضع `ai-companion-mod-1.0.0.jar` في `mods`
4. شغل اللعبة
5. في Creative: ابحث عن "AI Companion Spawn Egg" في تبويب Spawn Eggs
6. انقر يميناً بـ "Companion Command Tool" لفتح واجهة الأوامر

**استمتع برفيقك الذكي!** 🤖⚔️🌾