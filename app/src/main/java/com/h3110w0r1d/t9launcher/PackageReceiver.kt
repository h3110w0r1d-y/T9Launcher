package com.h3110w0r1d.t9launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.h3110w0r1d.t9launcher.data.app.AppRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class PackageReceiver : BroadcastReceiver() {
    @Inject
    lateinit var appRepository: AppRepository

    // 使用SupervisorJob确保一个协程失败不会影响其他协程
    private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val packageName = intent.data?.schemeSpecificPart ?: return
        when (intent.action) {
            // 覆盖安装会先移除再添加，等替换完成后统一更新，避免临时删除应用。
            Intent.ACTION_PACKAGE_ADDED, Intent.ACTION_PACKAGE_REMOVED ->
                if (intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return
            Intent.ACTION_PACKAGE_REPLACED -> Unit
            else -> return
        }

        val pending = goAsync()
        receiverScope.launch {
            try {
                appRepository.syncPackage(packageName)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pending.finish()
            }
        }
    }
}
