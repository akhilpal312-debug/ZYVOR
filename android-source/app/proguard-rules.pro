# Cast reads this class name from manifest metadata.
-keep,allowoptimization class com.akhilpal.zyvor.ZyvorCastOptionsProvider {
    public <init>();
}

# WorkManager persists the worker class name across app updates.
-keep,allowoptimization class com.akhilpal.zyvor.NativeDownloadWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# libtorrent's native library calls methods on the generated JNI bridge by name.
-keep,allowoptimization class org.libtorrent4j.swig.libtorrent_jni { *; }
