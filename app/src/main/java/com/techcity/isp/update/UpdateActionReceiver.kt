package com.techcity.isp.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class UpdateActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != UpdateNotificationHelper.ACTION_START_AUTO_UPDATE) return

        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            action = UpdateNotificationHelper.ACTION_START_AUTO_UPDATE
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(UpdateNotificationHelper.EXTRA_APK_URL, intent.getStringExtra(UpdateNotificationHelper.EXTRA_APK_URL))
            putExtra(UpdateNotificationHelper.EXTRA_VERSION_NAME, intent.getStringExtra(UpdateNotificationHelper.EXTRA_VERSION_NAME))
            putExtra(UpdateNotificationHelper.EXTRA_VERSION_CODE, intent.getIntExtra(UpdateNotificationHelper.EXTRA_VERSION_CODE, 0))
            putExtra(UpdateNotificationHelper.EXTRA_TAG_NAME, intent.getStringExtra(UpdateNotificationHelper.EXTRA_TAG_NAME))
            putExtra(UpdateNotificationHelper.EXTRA_RELEASE_NOTES, intent.getStringExtra(UpdateNotificationHelper.EXTRA_RELEASE_NOTES))
        }

        if (launchIntent != null) {
            context.startActivity(launchIntent)
        }
    }
}
