# 保留通过 JNI/反射调用的蓝牙隐藏接口（仅用于读取耳机电量）
-keepclassmembers class android.bluetooth.BluetoothDevice {
    int getBatteryLevel();
}

# 保留 Shizuku 用户服务与 AIDL 接口（Shizuku 通过反射实例化并跨进程调用）
-keep class top.hugstars.phonestatus.collect.HeartRateUserService { *; }
-keep class top.hugstars.phonestatus.IHeartRateUserService { *; }
-keep class top.hugstars.phonestatus.IHeartRateUserService$* { *; }

# 保留通知监听服务与广播接收器（清单已声明，R8 默认保留，这里做显式保护）
-keep class top.hugstars.phonestatus.collect.MediaNotificationListener { *; }
-keep class top.hugstars.phonestatus.work.CollectAlarmReceiver { *; }
-keep class top.hugstars.phonestatus.work.BootReceiver { *; }
-keep class top.hugstars.phonestatus.QuickEntryTileService { *; }

# 移除 debug 日志调用，压缩体积
-assumenosideeffects class android.util.Log {
    public static int v(java.lang.String, java.lang.String);
    public static int v(java.lang.String, java.lang.String, java.lang.Throwable);
    public static int d(java.lang.String, java.lang.String);
    public static int d(java.lang.String, java.lang.String, java.lang.Throwable);
}
