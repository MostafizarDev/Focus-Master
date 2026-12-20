# Focus Master ProGuard / R8 Rules
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,*Annotation*

# Preserve @Keep annotated classes and members (Firestore DTOs, etc.)
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <methods>;
}
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <fields>;
}

# Preserve Firestore data models & deserialization metadata
-keep class com.example.sync.Synced** { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
    @com.google.firebase.firestore.DocumentId <fields>;
    @com.google.firebase.firestore.ServerTimestamp <fields>;
}

# Preserve Room entities & enums
-keep class com.example.data.local.*Entity { *; }
-keep class com.example.data.local.FocusDatabase { *; }
-keep class com.example.data.local.FocusDatabase_Impl { *; }
-keepclassmembers enum com.example.model.** { *; }
-keepclassmembers enum com.example.ai.** { *; }

# Preserve AI Coach command models
-keep class com.example.ai.CoachActionCommand { *; }
-keep class com.example.ai.CoachControlResponse { *; }
-keep class com.example.ai.ExecutedCoachAction { *; }

# Keep Jetpack Credential Manager & Google Identity
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Strip verbose/debug/info/warning logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static boolean isLoggable(java.lang.String, int);
}
