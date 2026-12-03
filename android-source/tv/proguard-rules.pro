# WorkManager persists the worker class name across app updates.
-keep,allowoptimization class com.akhilpal.zyvor.tv.NativeDownloadWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# The provider sandbox calls this object from JavaScript by name.
-keepclassmembers class com.akhilpal.zyvor.tv.ProviderRuntime {
    @android.webkit.JavascriptInterface <methods>;
}
