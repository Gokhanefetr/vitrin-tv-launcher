# Keep launcher entry point and receiver intact
-keep class app.vitrin.tv.MainActivity { *; }
-keep class app.vitrin.tv.data.PackageChangeReceiver { *; }

# Keep Compose and TV Material runtime reflections safely
-dontwarn androidx.tv.material3.**
-dontwarn android.media.tv.**
