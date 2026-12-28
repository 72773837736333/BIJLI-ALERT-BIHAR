package com.bijlialert.bihar.security

import android.content.Context
import android.content.SharedPreferences
import com.bijlialert.bihar.data.models.ConsumerAccount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Interface for secure account persistence so unit tests can substitute an in-memory store.
 */
interface AccountStore {
    val accountsFlow: Flow<List<ConsumerAccount>>
    val activeAccountFlow: Flow<ConsumerAccount?>
    fun getAllAccounts(): List<ConsumerAccount>
    fun getActiveAccount(): ConsumerAccount?
    fun saveOrUpdateAccount(account: ConsumerAccount)
    fun setActiveAccount(accountId: String)
    fun deleteAccount(accountId: String)
    fun clearAll()
}

/**
 * Stores ConsumerAccount records locally with Android Keystore AES-256-GCM encryption.
 * Never uploads consumer numbers to any third-party server and never logs raw values.
 */
class EncryptedAccountStore(
    context: Context,
    private val crypto: KeystoreCryptoManager = KeystoreCryptoManager()
) : AccountStore {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _accounts = MutableStateFlow<List<ConsumerAccount>>(emptyList())
    override val accountsFlow: Flow<List<ConsumerAccount>> = _accounts.asStateFlow()

    private val _activeAccount = MutableStateFlow<ConsumerAccount?>(null)
    override val activeAccountFlow: Flow<ConsumerAccount?> = _activeAccount.asStateFlow()

    init {
        refreshFlows()
    }

    private fun refreshFlows() {
        val list = loadAccountsInternal()
        _accounts.value = list
        val activeId = prefs.getString(KEY_ACTIVE_ID, null)
        _activeAccount.value = list.firstOrNull { it.id == activeId } ?: list.firstOrNull()
    }

    override fun getAllAccounts(): List<ConsumerAccount> = _accounts.value

    override fun getActiveAccount(): ConsumerAccount? = _activeAccount.value

    override fun saveOrUpdateAccount(account: ConsumerAccount) {
        val current = loadAccountsInternal().toMutableList()
        val idx = current.indexOfFirst { it.id == account.id }
        if (idx >= 0) {
            current[idx] = account
        } else {
            current.add(account)
        }
        persistAccountsInternal(current)
        if (prefs.getString(KEY_ACTIVE_ID, null) == null || current.size == 1) {
            prefs.edit().putString(KEY_ACTIVE_ID, account.id).apply()
        }
        refreshFlows()
    }

    override fun setActiveAccount(accountId: String) {
        prefs.edit().putString(KEY_ACTIVE_ID, accountId).apply()
        refreshFlows()
    }

    override fun deleteAccount(accountId: String) {
        val updated = loadAccountsInternal().filterNot { it.id == accountId }
        persistAccountsInternal(updated)
        if (prefs.getString(KEY_ACTIVE_ID, null) == accountId) {
            prefs.edit().putString(KEY_ACTIVE_ID, updated.firstOrNull()?.id).apply()
        }
        refreshFlows()
    }

    override fun clearAll() {
        prefs.edit().clear().apply()
        _accounts.value = emptyList()
        _activeAccount.value = null
    }

    private fun loadAccountsInternal(): List<ConsumerAccount> {
        val encrypted = prefs.getString(KEY_ACCOUNTS_ENC, null) ?: return emptyList()
        return try {
            val jsonStr = crypto.decrypt(encrypted)
            val arr = JSONArray(jsonStr)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ConsumerAccount(
                            id = o.getString("id"),
                            consumerNumber = o.getString("consumerNumber"),
                            consumerName = o.optString("consumerName", "").ifBlank { null },
                            provider = o.optString("provider", "SBPDCL"),
                            meterType = o.optString("meterType", "Smart Prepaid"),
                            nickname = o.optString("nickname", ""),
                            isVerifiedOnPortal = o.optBoolean("isVerifiedOnPortal", false),
                            createdAtMillis = o.optLong("createdAtMillis", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistAccountsInternal(accounts: List<ConsumerAccount>) {
        val arr = JSONArray()
        accounts.forEach { acc ->
            val obj = JSONObject().apply {
                put("id", acc.id)
                put("consumerNumber", acc.consumerNumber)
                put("consumerName", acc.consumerName ?: "")
                put("provider", acc.provider)
                put("meterType", acc.meterType)
                put("nickname", acc.nickname)
                put("isVerifiedOnPortal", acc.isVerifiedOnPortal)
                put("createdAtMillis", acc.createdAtMillis)
            }
            arr.put(obj)
        }
        val encrypted = crypto.encrypt(arr.toString())
        prefs.edit().putString(KEY_ACCOUNTS_ENC, encrypted).apply()
    }

    companion object {
        private const val PREFS_NAME = "bijli_alert_encrypted_accounts"
        private const val KEY_ACCOUNTS_ENC = "accounts_aes_gcm"
        private const val KEY_ACTIVE_ID = "active_account_id"
    }
}
