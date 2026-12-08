package com.liskovsoft.sharedutils.cronet

import android.content.Context
import com.google.android.gms.net.GmsCoreCronetProvider
import com.liskovsoft.sharedutils.mylogger.Log
import org.chromium.net.CronetEngine

object CronetManager {
    private val TAG = CronetManager::class.java.simpleName
    private var engine: CronetEngine? = null

    @JvmStatic
    fun getEngine(context: Context): CronetEngine? {
        if (engine == null) {
            try {
                // [精简体积] 原 NativeCronetProvider 来自已删除的 cronet-embedded（内置数 MB chromium native so）。
                // 改用 GMS Cronet Provider：有 Google Play 服务的设备走系统级 Cronet，
                // 无 GMS 的设备 isEnabled 为 false，返回 null，
                // 调用方（ExoMediaSourceFactory / RetrofitOkHttpHelper / DebugInfoManager）已有判空，自动回退 OkHttp
                val provider = GmsCoreCronetProvider(context)
                if (!provider.isEnabled) {
                    Log.d(TAG, "GMS Cronet provider not available, fallback to OkHttp")
                    return null
                }

                val builder = provider.createBuilder()

                builder
                    .enableQuic(true)
                    .enableHttp2(true)
                    .enableBrotli(true)
                    //.setStoragePath(cacheDir.absolutePath) // cache dir
                    //.enableHttpCache(CronetEngine.Builder.HTTP_CACHE_DISK_NO_HTTP, 2 * 1024 * 1024) // cache size
                    //.addQuicHint("youtube.com", 80, 80)

                engine = builder.build()
            } catch (e: Throwable) {
                // UnsatisfiedLinkError 等任何异常都不应崩溃，统一回退 OkHttp
                e.printStackTrace()
                Log.e(TAG, e.message)
            }
        }

        return engine
    }
}
