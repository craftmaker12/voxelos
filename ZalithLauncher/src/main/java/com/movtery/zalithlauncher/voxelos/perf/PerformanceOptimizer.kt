package com.movtery.zalithlauncher.voxelos.perf

import android.app.ActivityManager
import android.content.Context
import android.os.Build

object PerformanceOptimizer {

    /**
     * حساب أفضل حجم للرام بناءً على ذاكرة الهاتف المتاحة لمنع الكراش والتهنيج
     */
    fun getSafeMemoryAllocationMB(context: Context): Pair<Int, Int> {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        
        val totalRamMB = (memoryInfo.totalMem / (1024 * 1024)).toInt()
        val maxSafeXmx = when {
            totalRamMB <= 3072 -> 1280  // للأجهزة 3 جيجا رام
            totalRamMB <= 4096 -> 1792  // للأجهزة 4 جيجا رام (مثل Infinix X6835B)
            totalRamMB <= 6144 -> 2560  // للأجهزة 6 جيجا رام
            else -> 3584                // للأجهزة 8 جيجا فأكثر
        }
        val minXms = 512 // بداية خفيفة تمنع تجمد النظام عند التشغيل
        return Pair(minXms, maxSafeXmx)
    }

    /**
     * إرجاع أفضل أوامر JVM خفيفة ومستقرة بدون أخطاء أو تقطيع
     */
    fun getOptimizedJvmArgs(): List<String> {
        return listOf(
            "-XX:+UseG1GC",
            "-XX:+UnlockExperimentalVMOptions",
            "-XX:G1NewSizePercent=20",
            "-XX:G1ReservePercent=20",
            "-XX:MaxGCPauseMillis=35",
            "-XX:G1HeapRegionSize=32M",
            "-XX:+ParallelRefProcEnabled",
            "-XX:+DisableExplicitGC",
            "-XX:+AlwaysPreTouch",
            "-Dsodium.checks.issue2561=false"
        )
    }

    /**
     * تنظيف الذاكرة المؤقتة للانشر قبل تشغيل اللعبة لتقليل اللاج
     */
    fun trimLauncherMemory() {
        System.gc()
        Runtime.getRuntime().gc()
    }
}
