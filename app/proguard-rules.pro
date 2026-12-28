# Keep Edgerunners DL models and service entrypoints
-keep class com.edgerunners.dl.domain.** { *; }
-keep class com.edgerunners.dl.service.** { *; }

# Keep youtubedl-android and bundled FFmpeg wrappers (reflection + JNI)
-keep class com.yausername.youtubedl_android.** { *; }
-keep class com.yausername.ffmpeg.** { *; }
-keep class com.fasterxml.jackson.** { *; }
-keep class org.apache.commons.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

-keepclasseswithmembernames class * {
    native <methods>;
}

-dontwarn com.fasterxml.jackson.**
-dontwarn org.apache.commons.**
-dontwarn com.yausername.**
-dontwarn java.awt.**
-dontwarn javax.imageio.**
