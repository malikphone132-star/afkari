# Keep Room database classes and generated implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep class androidx.room.paging.** { *; }
-dontwarn androidx.room.**

# Keep WorkManager Worker classes
-keep public class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Keep AppWidgetProvider
-keep public class * extends android.appwidget.AppWidgetProvider { *; }

# Keep Kotlin metadata and coroutines
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes *Annotation*
-keepclassmembers class com.afkari.app.data.model.** { *; }
