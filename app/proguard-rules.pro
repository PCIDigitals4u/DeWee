# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile


# ══════════════════════════════════════════════════════════════
# Gson — keep JSON field names/fields stable across R8 minification
# ──────────────────────────────────────────────────────────────
# Without these rules, R8 renames or strips fields on any class
# that Gson serializes/deserializes via reflection in release
# builds. This silently corrupts request bodies — e.g.
# {"Password":"...","UserName":"..."} becomes {"a":"...","b":"..."},
# and fields that "look unused" to R8 (like a hardcoded boolean
# `true`) can be stripped entirely. This was confirmed to be
# breaking login on Play Store (release) builds while working fine
# on debug builds.
# ══════════════════════════════════════════════════════════════

-keepattributes Signature
-keepattributes *Annotation*
-dontwarn sun.misc.**

# Keep fields annotated with @SerializedName untouched, so the JSON
# key Gson uses always matches what you declared, regardless of
# whatever name R8 gives the field internally.
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Required for Gson's TypeToken-based generic deserialization
# (e.g. List<Foo>, arrays of response models) to keep working
# correctly with R8 >= 3.0.
-keep,allowobfuscation,allowshrinking class com.google.gson.reflect.TypeToken
-keep,allowobfuscation,allowshrinking class * extends com.google.gson.reflect.TypeToken

# Belt-and-suspenders: keep every class under the app's own package,
# so field/class names are never renamed regardless of where a new
# model class gets added in the future. This covers request/response
# models, Room entities, everything — trades a small amount of
# obfuscation/shrinking benefit for reliability.
-keep class com.pci.dewee.** { *; }


# ══════════════════════════════════════════════════════════════
# Retrofit — recommended R8 rules (from Retrofit's own consumer
# proguard file, added explicitly here for safety on older AGP/R8
# combinations)
# ══════════════════════════════════════════════════════════════

-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keepattributes Exceptions

-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn javax.annotation.**
-dontwarn kotlin.Unit
-dontwarn retrofit2.KotlinExtensions
-if interface * { @retrofit2.http.GET <methods>; }
-keep,allowobfuscation interface <1>
-if interface * { @retrofit2.http.HEAD <methods>; }
-keep,allowobfuscation interface <1>
-if interface * { @retrofit2.http.POST <methods>; }
-keep,allowobfuscation interface <1>
-if interface * { @retrofit2.http.PUT <methods>; }
-keep,allowobfuscation interface <1>
-if interface * { @retrofit2.http.DELETE <methods>; }
-keep,allowobfuscation interface <1>
-if interface * { @retrofit2.http.PATCH <methods>; }
-keep,allowobfuscation interface <1>
-if interface * { @retrofit2.http.OPTIONS <methods>; }
-keep,allowobfuscation interface <1>


# ══════════════════════════════════════════════════════════════
# Room — entities/DAOs already handled well by AndroidX consumer
# rules in most cases, but keep entity classes explicitly as an
# extra safety net since they're read via reflection too.
# ══════════════════════════════════════════════════════════════

-keep class com.pci.dewee.ui.data.db.** { *; }