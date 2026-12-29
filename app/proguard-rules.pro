# Project-specific ProGuard / R8 rules for Hesabdar (حسابدار)

# Preserve line numbers and generic signatures for debugging, Firebase, and Room
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,*Annotation*,EnclosingMethod,InnerClasses
-renamesourcefileattribute SourceFile

# Keep classes and members annotated with @androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Keep Firestore DTO models & enums (reflection serialization/deserialization)
-keep class com.example.data.model.** { *; }

# Keep Room entities and database classes
-keep class com.example.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep class **_Impl { *; }

# Keep BroadcastReceiver registered in AndroidManifest.xml
-keep class com.example.util.ReminderReceiver { *; }

# Keep Firebase AI Logic / App Check / Firestore / Auth models
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.firebase.firestore.** { *; }
-keep class com.google.firebase.auth.** { *; }

# Keep Credential Manager & Google Sign-In
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Keep CameraX & ML Kit Barcode Scanning
-keep class androidx.camera.** { *; }
-keep class com.google.mlkit.** { *; }

# Keep BiometricPrompt API
-keep class androidx.biometric.** { *; }

# Suppress harmless warnings from optional transitive references
-dontwarn com.google.android.gms.**
-dontwarn org.checkerframework.**
-dontwarn javax.annotation.**
