# Add project specific ProGuard / R8 rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.

# --------------------------------------------------------------------------
# General R8 / DEX Code Optimization Settings
# --------------------------------------------------------------------------
-optimizationpasses 5
-allowaccessmodification

# Preserve line number information for crash stack traces while hiding source filenames
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve AndroidX edge-to-edge, window, and dialog compatibility classes & methods
# un-obfuscated and non-inlined (while still allowing dead-code shrinking) so Google Play
# Console static analysis recognizes Jetpack SDK backward-compatibility shims rather than
# attributing obfuscated root-package classes (e.g., EdgeToEdgeApi23/26/28/29 or DialogWrapper)
# or inlined methods to first-party app code.
-keep,allowshrinking class androidx.activity.EdgeToEdge* { *; }
-keep,allowshrinking class androidx.activity.SystemBarStyle* { *; }
-keep,allowshrinking class androidx.core.view.WindowCompat* { *; }
-keep,allowshrinking class androidx.core.view.WindowInsetsControllerCompat* { *; }
-keep,allowshrinking class androidx.compose.material3.ModalBottomSheetDialog* { *; }
-keep,allowshrinking class androidx.compose.ui.window.DialogWrapper* { *; }
-keepnames class androidx.**

# Preserve generic type signatures and annotations required by Retrofit, Moshi, and Room
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault

# Strip verbose/debug Android log calls in release DEX builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

# --------------------------------------------------------------------------
# Retrofit 2 & OkHttp 3 Rules
# --------------------------------------------------------------------------
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Keep Retrofit service interfaces and method signatures
-keep interface com.example.data.remote.CurrencyApiService { *; }
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# --------------------------------------------------------------------------
# Moshi & Moshi Kotlin Codegen Rules
# --------------------------------------------------------------------------
-dontwarn com.squareup.moshi.**

# Keep @JsonClass annotated classes and their KSP-generated JsonAdapters
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class **JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
    public <init>(com.squareup.moshi.Moshi, java.lang.reflect.Type[]);
}

# Explicitly preserve API response model
-keep class com.example.data.model.ExchangeRateResponse { *; }

# --------------------------------------------------------------------------
# Room Database Rules
# --------------------------------------------------------------------------
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep @androidx.room.Entity class com.example.data.model.** { *; }
-keep @androidx.room.Dao interface com.example.data.local.** { *; }

# --------------------------------------------------------------------------
# Kotlin Coroutines
# --------------------------------------------------------------------------
-dontwarn kotlinx.coroutines.**
