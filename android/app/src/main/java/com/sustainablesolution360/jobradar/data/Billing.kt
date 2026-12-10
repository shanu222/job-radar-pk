package com.sustainablesolution360.jobradar.data

import android.app.Activity
import android.content.Context
import android.util.Log
import com.revenuecat.purchases.CustomerInfo
import com.revenuecat.purchases.LogLevel
import com.revenuecat.purchases.Package
import com.revenuecat.purchases.PurchaseParams
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesConfiguration
import com.revenuecat.purchases.PurchasesException
import com.revenuecat.purchases.PurchasesTransactionException
import com.revenuecat.purchases.awaitCustomerInfo
import com.revenuecat.purchases.awaitLogIn
import com.revenuecat.purchases.awaitLogOut
import com.revenuecat.purchases.awaitOfferings
import com.revenuecat.purchases.awaitPurchase
import com.revenuecat.purchases.awaitRestore
import com.revenuecat.purchases.interfaces.UpdatedCustomerInfoListener
import com.sustainablesolution360.jobradar.BuildConfig

/**
 * Google Play subscriptions through RevenueCat.
 *
 * Each signed-in JobRadar account is identified to RevenueCat as "jr_<user id>" — the same id the backend uses —
 * so a subscription bought on this phone belongs to the account, not the device, and unlocks Pro on the
 * website too. The backend learns about purchases from RevenueCat's webhook and from [sync] calls.
 */
class Billing(private val context: Context) {

    /** True once RevenueCat is set up (key from the server's /api/billing/plan, or one built into the app). */
    val enabled: Boolean get() = Purchases.isConfigured
    private val ready: Boolean get() = Purchases.isConfigured

    /** Called with fresh customer info whenever Google Play / RevenueCat reports a change (renewal, refund…). */
    var onCustomerInfo: ((CustomerInfo) -> Unit)? = null

    /** Returns true if this call turned billing on. */
    fun configure(serverKey: String? = null): Boolean {
        if (Purchases.isConfigured) return false
        val key = serverKey?.takeIf { it.startsWith("goog_") } ?: BuildConfig.REVENUECAT_API_KEY.takeIf { it.isNotBlank() } ?: return false
        Purchases.logLevel = if (BuildConfig.DEBUG) LogLevel.DEBUG else LogLevel.WARN
        Purchases.configure(PurchasesConfiguration.Builder(context, key).build())
        Purchases.sharedInstance.updatedCustomerInfoListener = UpdatedCustomerInfoListener { onCustomerInfo?.invoke(it) }
        return true
    }

    suspend fun identify(userId: Int) {
        if (!ready) return
        val id = "jr_$userId"
        if (Purchases.sharedInstance.appUserID == id) return
        runCatching { Purchases.sharedInstance.awaitLogIn(id) }.onFailure { Log.w(TAG, "logIn failed: ${it.message}") }
    }

    suspend fun reset() {
        if (!ready || Purchases.sharedInstance.isAnonymous) return
        runCatching { Purchases.sharedInstance.awaitLogOut() }
    }

    /** Subscription options from the RevenueCat "current" offering, with prices from Google Play. */
    suspend fun packages(): List<Package> {
        if (!ready) return emptyList()
        return Purchases.sharedInstance.awaitOfferings().current?.availablePackages.orEmpty()
    }

    sealed interface Outcome {
        data object Success : Outcome
        data object Cancelled : Outcome
        data class Failed(val message: String) : Outcome
    }

    suspend fun purchase(activity: Activity, pkg: Package): Outcome = try {
        val result = Purchases.sharedInstance.awaitPurchase(PurchaseParams.Builder(activity, pkg).build())
        if (result.customerInfo.entitlements[ENTITLEMENT]?.isActive == true) Outcome.Success
        else Outcome.Failed("The purchase went through but Pro isn’t active yet. Pull to refresh in a minute.")
    } catch (e: PurchasesTransactionException) {
        if (e.userCancelled) Outcome.Cancelled else Outcome.Failed(e.error.message)
    } catch (e: PurchasesException) {
        Outcome.Failed(e.error.message)
    }

    /** Restores purchases made with the Google account on this phone and moves them to the signed-in account. */
    suspend fun restore(): Boolean {
        if (!ready) return false
        return Purchases.sharedInstance.awaitRestore().entitlements[ENTITLEMENT]?.isActive == true
    }

    suspend fun isProOnDevice(): Boolean =
        ready && runCatching { Purchases.sharedInstance.awaitCustomerInfo().entitlements[ENTITLEMENT]?.isActive == true }.getOrDefault(false)

    companion object {
        const val ENTITLEMENT = "pro"
        private const val TAG = "Billing"
        fun manageUrl(packageName: String) = "https://play.google.com/store/account/subscriptions?package=$packageName"
    }
}
