# Keep Edgerunners DL models and service entrypoints
-keep class com.edgerunners.dl.domain.** { *; }
-keep class com.edgerunners.dl.service.** { *; }

# Keep youtubedl-android and bundled FFmpeg wrappers (reflection + JNI)
-keep class com.yausername.youtubedl_android.** { *; }
-keep class com.yausername.youtubedl_common.** { *; }
-keep class com.yausername.ffmpeg.** { *; }
-keep class io.github.junkfood02.youtubedl_android.** { *; }
-keep class com.fasterxml.jackson.** { *; }
-keep class org.apache.commons.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,AnnotationDefault

-keepclasseswithmembernames class * {
    native <methods>;
}

-dontwarn com.fasterxml.jackson.**
-dontwarn org.apache.commons.**
-dontwarn com.yausername.**
-dontwarn io.github.junkfood02.**
-dontwarn java.awt.**
-dontwarn javax.imageio.**
