-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Room Database
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>(...);
}

# WorkManager workers instantiated via reflection
-keepclassmembers class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.tawfiq.linux.EnvironmentVerificationWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Manual ViewModel Factory
-keep class com.tawfiq.dashboard.TawfiqViewModel$Factory {
    public <init>(...);
}

# Coroutines R8 hygiene
-dontwarn kotlinx.coroutines.debug.**
-dontwarn androidx.work.**
