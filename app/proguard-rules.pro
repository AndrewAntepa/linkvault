# LinkVault R8 / ProGuard rules.

# Keep metadata needed by Kotlin, Hilt, Room and kotlinx.serialization.
# Line numbers are kept so release crashes can be deobfuscated with
# app/build/outputs/mapping/release/mapping.txt.
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*,Exceptions,SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-allowaccessmodification

# --- kotlinx.serialization -------------------------------------------------
-keep,includedescriptorclasses class com.linkvault.**$$serializer { *; }
-keepclassmembers class com.linkvault.** {
    *** Companion;
}
-keepclasseswithmembers class com.linkvault.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers @kotlinx.serialization.Serializable class com.linkvault.** {
    @kotlinx.serialization.SerialName <fields>;
}

# --- Hilt / Dagger / javax.inject -----------------------------------------
-keep class dagger.hilt.** { *; }
-keep class dagger.** { *; }
-keep class javax.inject.** { *; }
-keepclasseswithmembernames class * {
    @javax.inject.Inject <init>(...);
    @javax.inject.Inject <fields>;
}
-dontwarn dagger.hilt.**

# --- Room ------------------------------------------------------------------
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class *
-keep class androidx.room.RoomDatabase_Impl { *; }
-dontwarn androidx.room.paging.**

# --- WorkManager / AndroidX Hilt Work --------------------------------------
-keep class * extends androidx.work.ListenableWorker { *; }
-keep class androidx.hilt.work.** { *; }

# --- OkHttp / Okio ---------------------------------------------------------
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# --- Jsoup -----------------------------------------------------------------
-dontwarn org.jspecify.annotations.**
