# PixelDF (com.khcloudfile.pixeldf) Production ProGuard / R8 Rules
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations
-keep class kotlin.Metadata { *; }

# Keep data models & Room entities serialized with Moshi/Room
-keep class com.example.model.** { *; }
-keep class com.example.data.** { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keepclassmembers class * extends androidx.room.RoomDatabase { *; }
