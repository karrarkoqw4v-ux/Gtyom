package com.alfarabi.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * الدخول بالبصمة (مثل مفتاح المرور): الحساب يُشفَّر بمفتاح داخل شريحة أمان الجهاز،
 * والمفتاح ما يشتغل إلا بعد تحقق البصمة. ما نخزن البصمة نفسها أبداً (النظام يحتفظ بها).
 */
object Bio {
    private const val ALIAS = "afn_bio_key"

    fun available(c: Context) = BiometricManager.from(c).canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    fun saved(c: Context) = Store.prefs(c).getString("bio_ct", null) != null
    fun savedName(c: Context) = Store.prefs(c).getString("bio_name", "") ?: ""

    private fun key(create: Boolean): SecretKey? {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        if (!create) return null
        val g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        g.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setUserAuthenticationRequired(true).setInvalidatedByBiometricEnrollment(true).build())
        return g.generateKey()
    }

    fun disable(c: Context) {
        Store.prefs(c).edit().remove("bio_ct").remove("bio_iv").remove("bio_name").apply()
        try { KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(ALIAS) } catch (_: Throwable) {}
    }

    private fun prompt(a: FragmentActivity, title: String, sub: String, cipher: Cipher, ok: (Cipher) -> Unit, fail: (String) -> Unit) {
        val p = BiometricPrompt(a, ContextCompat.getMainExecutor(a), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(r: BiometricPrompt.AuthenticationResult) { r.cryptoObject?.cipher?.let(ok) ?: fail("تعذّر التحقق") }
            override fun onAuthenticationError(code: Int, msg: CharSequence) {
                if (code != BiometricPrompt.ERROR_USER_CANCELED && code != BiometricPrompt.ERROR_NEGATIVE_BUTTON && code != BiometricPrompt.ERROR_CANCELED) fail(msg.toString()) else fail("")
            }
        })
        p.authenticate(BiometricPrompt.PromptInfo.Builder().setTitle(title).setSubtitle(sub).setNegativeButtonText("إلغاء")
            .setAllowedAuthenticators(BIOMETRIC_STRONG).build(), BiometricPrompt.CryptoObject(cipher))
    }

    /** تفعيل من داخل الحساب: يحفظ الحساب مشفّراً بالبصمة */
    fun enable(a: FragmentActivity, acc: Account, done: (String) -> Unit) {
        if (!available(a)) { done("جهازك ما بيه بصمة مفعّلة. فعّلها من إعدادات الموبايل أولاً"); return }
        try {
            disable(a)
            val ci = Cipher.getInstance("AES/GCM/NoPadding"); ci.init(Cipher.ENCRYPT_MODE, key(true))
            prompt(a, "تفعيل الدخول بالبصمة", "ضع إصبعك لحفظ حسابك على هذا الجهاز", ci, { c ->
                val ct = c.doFinal(acc.o.toString().toByteArray(Charsets.UTF_8))
                Store.prefs(a).edit().putString("bio_ct", Base64.encodeToString(ct, Base64.NO_WRAP))
                    .putString("bio_iv", Base64.encodeToString(c.iv, Base64.NO_WRAP)).putString("bio_name", acc.name).apply()
                done("")
            }, { m -> done(m.ifEmpty { "-" }) })
        } catch (e: Throwable) { done("تعذّر تفعيل البصمة على هذا الجهاز") }
    }

    /** الدخول من شاشة الدخول */
    fun login(a: FragmentActivity, done: (Account?, String) -> Unit) {
        val p = Store.prefs(a)
        val ct = p.getString("bio_ct", null); val iv = p.getString("bio_iv", null)
        if (ct == null || iv == null) { done(null, "ما مفعّل دخول بالبصمة على هذا الجهاز. ادخل لحسابك وفعّله من الإعدادات"); return }
        try {
            val k = key(false) ?: run { disable(a); done(null, "انتهت صلاحية البصمة، فعّلها من جديد من داخل حسابك"); return }
            val ci = Cipher.getInstance("AES/GCM/NoPadding"); ci.init(Cipher.DECRYPT_MODE, k, GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
            prompt(a, "الدخول بالبصمة", savedName(a), ci, { c ->
                val js = String(c.doFinal(Base64.decode(ct, Base64.NO_WRAP)), Charsets.UTF_8)
                val acc = Account(org.json.JSONObject(js)); Store.saveSession(a, acc); done(acc, "")
            }, { m -> done(null, m) })
        } catch (_: KeyPermanentlyInvalidatedException) { disable(a); done(null, "تغيّرت البصمات بالجهاز، فعّل الدخول بالبصمة من جديد")
        } catch (_: Throwable) { done(null, "تعذّر الدخول بالبصمة") }
    }
}
