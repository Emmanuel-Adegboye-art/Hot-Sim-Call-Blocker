package com.example.hotsimcardblocker

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

class MyCallScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
            allowCall(callDetails)
            return
        }

        val handle = callDetails.accountHandle
        if (handle == null) {
            allowCall(callDetails)
            return
        }

        val simSlot = getSimSlotFromPhoneAccountHandle(this, handle)

        // Block all incoming calls intended for SIM 2 (Slot index 1)
        val targetSlotToBlock = 1 

        if (simSlot == targetSlotToBlock) {
            blockCall(callDetails)
        } else {
            allowCall(callDetails)
        }
    }

    private fun allowCall(callDetails: Call.Details) {
        val response = CallResponse.Builder().build()
        respondToCall(callDetails, response)
    }

    private fun blockCall(callDetails: Call.Details) {
        val response = CallResponse.Builder()
            .setDisallowCall(true)  
            .setRejectCall(true)    
            .setSkipCallLog(false)  // Keeps the blocked call recorded in your history
            .setSkipNotification(true) 
            .build()
        respondToCall(callDetails, response)
    }

    private fun getSimSlotFromPhoneAccountHandle(context: Context, handle: PhoneAccountHandle): Int {
        val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        val subscriptionManager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                    val subId = telephonyManager.getSubscriptionId(handle)
                    if (subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                        val info = subscriptionManager.getActiveSubscriptionInfo(subId)
                        if (info != null) {
                            return info.simSlotIndex
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        try {
            val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                val callCapablePhoneAccounts = telecomManager.callCapablePhoneAccounts
                callCapablePhoneAccounts?.forEachIndexed { index, phoneAccountHandle ->
                    if (phoneAccountHandle == handle) {
                        return index
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            val subId = handle.id?.toIntOrNull()
            if (subId != null && subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                    val info = subscriptionManager.getActiveSubscriptionInfo(subId)
                    if (info != null) {
                        return info.simSlotIndex
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return -1 
    }
}
