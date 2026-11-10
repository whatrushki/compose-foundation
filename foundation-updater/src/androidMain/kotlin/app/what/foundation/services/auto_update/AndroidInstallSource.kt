package app.what.foundation.services.auto_update

import android.content.Context
import android.content.pm.InstallSourceInfo
import android.os.Build

fun getInstallSource(context: Context): InstallSource {
    val pm = context.packageManager
    val packageName = context.packageName

    val isRuStore = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) { // Android 11+
            val info = pm.getInstallSourceInfo(packageName)
            val initiating = info.initiatingPackageName
            val installing = info.installingPackageName
            val originating = info.originatingPackageName

            initiating == "ru.vk.store" || installing == "ru.vk.store" || originating == "ru.vk.store" ||
            initiating == "com.vk.store" || installing == "com.vk.store" || originating == "com.vk.store"
        } else {
            @Suppress("DEPRECATION")
            val installer = pm.getInstallerPackageName(packageName)
            installer == "ru.vk.store" || installer == "com.vk.store"
        }
    } catch (e: Exception) {
        false
    }

    return if (isRuStore) InstallSource.RuStore else InstallSource.APK
}
