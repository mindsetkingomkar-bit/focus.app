package com.omkar.sankalpfocus.receiver

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

class FocusDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "Disabling Sankalp Focus Shield compromises your study discipline and coin locks."
    }
}
