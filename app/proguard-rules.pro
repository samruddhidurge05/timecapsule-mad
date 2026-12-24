# TimeCapsule ProGuard Rules
-keepattributes Signature
-keepattributes *Annotation*

# Domain model classes serialized by Gson
-keepclassmembers class com.timecapsule.app.domain.model.** { *; }
-keep class com.timecapsule.app.domain.model.** { *; }

# Keep Glide generated classes
-keep public class * implements com.bumptech.glide.module.GlideModule
-keep class * extends com.bumptech.glide.module.AppGlideModule {
    <init>(...);
}
