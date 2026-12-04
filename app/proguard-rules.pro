# O ContentProvider é acessado pelo WhatsApp via manifest; mantido automaticamente pelo AAPT.
# Regras do ML Kit vêm nos consumer-rules das próprias bibliotecas.
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-dontwarn org.jetbrains.annotations.**

# --- ML Kit / Firebase Components -------------------------------------------------
# O ML Kit descobre seus componentes pelo manifest e cria os "Registrars" por reflexão.
# No modo completo do R8 (padrão no AGP 9) os construtores sem argumentos eram removidos,
# o ML Kit ficava sem componentes e SubjectSegmentation.getClient() quebrava com
# NullPointerException (v1.0.0–v1.2.0).
-keep class * implements com.google.firebase.components.ComponentRegistrar { <init>(); }
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_** { *; }
-keep class com.google.android.gms.common.moduleinstall.** { *; }
