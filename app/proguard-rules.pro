# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.enwei.ledgerly.**$$serializer { *; }
-keepclassmembers class com.enwei.ledgerly.** {
    *** Companion;
}
-keepclasseswithmembers class com.enwei.ledgerly.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# 閃退紀錄保留原始檔名與行號，配合每版保存的 mapping 檔即可還原成可讀的堆疊
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Credential Manager（Google 登入）
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# SQLCipher
-keep class net.zetetic.** { *; }
-dontwarn net.zetetic.**

# MapLibre Native Android SDK (OpenFreeMap vector + 3D buildings)
-dontwarn org.maplibre.**
-keep class org.maplibre.android.** { *; }

# ONNX Runtime Android（本地 Edge AI 通知辨識）
-keep class ai.onnxruntime.** { *; }
-dontwarn ai.onnxruntime.**

# R8 的最佳化把 Repository.ingestNotification（大型 suspend 函式）編譯成 Android 無法驗證的程式碼，2.3.9 一開就閃退（VerifyError）。
# 關閉最佳化（仍保留縮減與混淆）。
-dontoptimize
