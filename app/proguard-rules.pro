# Preserve all app enum names/values used in Room TypeConverters, JSON backups, and SharedPreferences
-keep enum com.congdu28.quanlytaichinh.** { *; }
-keepclassmembers enum com.congdu28.quanlytaichinh.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve Room database & entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class com.congdu28.quanlytaichinh.** { *; }

# Preserve ViewModels instantiated via ViewModelProvider reflection
-keep class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
-keep class * extends androidx.lifecycle.ViewModel {
    public <init>();
}

# Preserve WorkManager CoroutineWorkers
-keep class com.congdu28.quanlytaichinh.BillReminderWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.congdu28.quanlytaichinh.UpdateCheckWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Preserve NotificationListenerService
-keep class com.congdu28.quanlytaichinh.BankNotificationListener { *; }

# Preserve Serializable UI state classes used with rememberSaveable
-keep class com.congdu28.quanlytaichinh.HistoryFilter { *; }
-keep class com.congdu28.quanlytaichinh.EditableExpense { *; }
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    !static !transient <fields>;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}
