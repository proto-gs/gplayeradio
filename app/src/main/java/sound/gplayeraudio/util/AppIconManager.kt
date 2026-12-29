package sound.gplayeraudio.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import sound.gplayeraudio.model.AppIconType

object AppIconManager {
    private const val TAG = "AppIconManager"

    fun applyIcon(context: Context, selectedIcon: AppIconType) {
        val pm = context.packageManager
        val packageName = context.packageName

        try {
            val enableComponent = ComponentName(packageName, selectedIcon.resolveClassName(context))
            if (pm.getComponentEnabledSetting(enableComponent) != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                pm.setComponentEnabledSetting(
                    enableComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            AppIconType.entries
                .filter { it != selectedIcon }
                .forEach { iconType ->
                    val disableComponent = ComponentName(packageName, iconType.resolveClassName(context))
                    if (pm.getComponentEnabledSetting(disableComponent) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                        pm.setComponentEnabledSetting(
                            disableComponent,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP
                        )
                    }
                }
        } catch (e: Exception) {
            Log.e(TAG, "Не удалось изменить иконку приложения", e)
        }
    }
}
