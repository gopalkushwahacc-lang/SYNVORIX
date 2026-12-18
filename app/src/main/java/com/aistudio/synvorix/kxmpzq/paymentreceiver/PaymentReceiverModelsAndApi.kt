package com.aistudio.synvorix.kxmpzq.paymentreceiver

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

enum class PaymentReceiverProvider(val label: String) {
    UPI_QR("UPI QR / Intent"),
    RAZORPAY("Razorpay Link"),
    PAYPAL("PayPal Receive")
}

enum class PaymentReceiveLinkStatus(val label: String) {
    LOCAL_QR("QR Ready (Offline)"),
    ACTIVE_LINK("Gateway Active"),
    PAID("Settled ✓"),
    EXPIRED("Expired")
}

data class PaymentReceiveLinkRecord(
    val id: String,
    val title: String,
    val platform: String,
    val amountInr: Double,
    val provider: PaymentReceiverProvider,
    val payUrl: String,
    val externalRefId: String = "",
    val status: PaymentReceiveLinkStatus = PaymentReceiveLinkStatus.LOCAL_QR,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class RazorpayPaymentLinkRequest(
    val amount: Long,
    val currency: String = "INR",
    val accept_partial: Boolean = false,
    val reference_id: String,
    val description: String,
    val upi_link: Boolean = true
)

data class RazorpayPaymentLinkResponse(
    val id: String? = null,
    val short_url: String? = null,
    val status: String? = null,
    val amount: Long = 0L,
    val amount_paid: Long = 0L
)

data class PayPalAmountDto(
    val currency_code: String? = null,
    val value: String? = null
)

data class PayPalPurchaseUnitDto(
    val amount: PayPalAmountDto? = null
)

data class PayPalOrderStatusResponse(
    val id: String? = null,
    val status: String? = null,
    val purchase_units: List<PayPalPurchaseUnitDto> = emptyList()
)

/**
 * Real Razorpay Payment Links Retrofit API (uses Basic Auth key_id:key_secret from AiKeyStore).
 * Strictly creates payment-receiving links only — never charges the app user.
 */
interface RazorpayPaymentLinkApi {
    @POST("v1/payment_links")
    suspend fun createPaymentLink(
        @Header("Authorization") basicAuth: String,
        @Body request: RazorpayPaymentLinkRequest
    ): Response<RazorpayPaymentLinkResponse>

    @GET("v1/payment_links/{id}")
    suspend fun getPaymentLinkStatus(
        @Header("Authorization") basicAuth: String,
        @Path("id") linkId: String
    ): Response<RazorpayPaymentLinkResponse>
}

interface PayPalReceiverApi {
    @GET("v2/checkout/orders/{id}")
    suspend fun getOrderStatus(
        @Header("Authorization") bearerAuth: String,
        @Path("id") orderId: String
    ): Response<PayPalOrderStatusResponse>
}

/**
 * Offline NPCI-compliant UPI URI & QR matrix generator backed by ZXing.
 */
object UpiQrGenerator {
    fun buildUpiPayUri(
        upiId: String,
        payeeName: String,
        amountInr: Double?,
        transactionNote: String = "ALEX AI Service Payout"
    ): String {
        val cleanPa = upiId.trim()
        if (cleanPa.isBlank()) return ""
        val cleanPn = payeeName.trim().ifBlank { "ALEX Payee" }.take(60)
        val cleanTn = transactionNote.trim().ifBlank { "Payment Receipt" }.take(80)

        fun enc(v: String): String = URLEncoder.encode(v, StandardCharsets.UTF_8.name())
            .replace("+", "%20")

        val sb = StringBuilder("upi://pay?")
        sb.append("pa=").append(enc(cleanPa))
        sb.append("&pn=").append(enc(cleanPn))
        sb.append("&tn=").append(enc(cleanTn))
        sb.append("&cu=INR")
        if (amountInr != null && amountInr > 0.0) {
            sb.append("&am=").append(String.format(Locale.US, "%.2f", amountInr))
        }
        return sb.toString()
    }

    fun buildPayPalReceiveUrl(handleOrEmail: String, amountUsdOrInr: Double?): String {
        val clean = handleOrEmail.trim().removePrefix("@")
        if (clean.isBlank() || clean.contains("@")) return ""
        val base = "https://paypal.me/$clean"
        return if (amountUsdOrInr != null && amountUsdOrInr > 0.0) {
            "$base/${String.format(Locale.US, "%.2f", amountUsdOrInr)}"
        } else {
            base
        }
    }

    fun encodeQrBitMatrix(content: String, sizePx: Int = 512): BitMatrix? {
        if (content.isBlank() || sizePx < 64) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 2,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        }.getOrNull()
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        val matrix = encodeQrBitMatrix(content, sizePx) ?: return null
        val w = matrix.width
        val h = matrix.height
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                pixels[rowOffset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }
}

data class InvoiceRecord(
    val invoiceId: String,
    val clientName: String,
    val serviceTitle: String,
    val platform: String,
    val amountInr: Double,
    val payeeUpiId: String,
    val payeeName: String,
    val payUrl: String,
    val formattedText: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

object InvoiceGenerator {
    fun buildFormattedInvoice(
        invoiceId: String,
        clientName: String,
        serviceTitle: String,
        platform: String,
        amountInr: Double,
        payeeUpiId: String,
        payeeName: String,
        payUrl: String,
        issuedDateLabel: String
    ): String {
        val cleanClient = clientName.trim().ifBlank { "Valued Client" }
        val cleanTitle = serviceTitle.trim().ifBlank { "AI & Digital Service Deliverable" }
        val cleanPlat = platform.trim().ifBlank { "Direct" }
        val cleanPayee = payeeName.trim().ifBlank { "ALEX Studio" }
        val amtLine = if (amountInr > 0.0) "₹${String.format(Locale.US, "%,.2f", amountInr)}" else "Open Amount (INR)"
        return buildString {
            appendLine("====================================")
            appendLine("           PAYMENT INVOICE          ")
            appendLine("====================================")
            appendLine("Invoice No   : $invoiceId")
            appendLine("Issued Date  : $issuedDateLabel")
            appendLine("Bill To      : $cleanClient ($cleanPlat)")
            appendLine("Service      : $cleanTitle")
            appendLine("Amount Due   : $amtLine")
            appendLine("------------------------------------")
            appendLine("Payee Name   : $cleanPayee")
            if (payeeUpiId.isNotBlank()) {
                appendLine("Receive UPI  : $payeeUpiId")
            }
            if (payUrl.isNotBlank()) {
                appendLine("Instant Pay  : $payUrl")
            }
            appendLine("====================================")
            append("Thank you for your business!")
        }
    }
}

internal class PaymentReceiverStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "alex_payment_receiver_store",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val KEY_RECEIVE_LINKS = "receive_links_json"
        private const val KEY_INVOICES = "invoices_json"
        private const val KEY_AUTO_WITHDRAW_ENABLED = "auto_withdraw_enabled"
        private const val KEY_AUTO_WITHDRAW_THRESHOLD = "auto_withdraw_threshold_inr"
    }

    fun getLinks(): List<PaymentReceiveLinkRecord> {
        val raw = prefs.getString(KEY_RECEIVE_LINKS, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                PaymentReceiveLinkRecord(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    platform = o.optString("platform", "Direct Client"),
                    amountInr = o.optDouble("amountInr", 0.0),
                    provider = runCatching { PaymentReceiverProvider.valueOf(o.optString("provider")) }
                        .getOrDefault(PaymentReceiverProvider.UPI_QR),
                    payUrl = o.optString("payUrl"),
                    externalRefId = o.optString("externalRefId"),
                    status = runCatching { PaymentReceiveLinkStatus.valueOf(o.optString("status")) }
                        .getOrDefault(PaymentReceiveLinkStatus.LOCAL_QR),
                    createdAtMillis = o.optLong("createdAtMillis", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveLinks(list: List<PaymentReceiveLinkRecord>) {
        val arr = JSONArray()
        list.take(60).forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("title", r.title)
                    put("platform", r.platform)
                    put("amountInr", r.amountInr)
                    put("provider", r.provider.name)
                    put("payUrl", r.payUrl)
                    put("externalRefId", r.externalRefId)
                    put("status", r.status.name)
                    put("createdAtMillis", r.createdAtMillis)
                }
            )
        }
        prefs.edit().putString(KEY_RECEIVE_LINKS, arr.toString()).apply()
    }

    fun getInvoices(): List<InvoiceRecord> {
        val raw = prefs.getString(KEY_INVOICES, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                InvoiceRecord(
                    invoiceId = o.optString("invoiceId"),
                    clientName = o.optString("clientName"),
                    serviceTitle = o.optString("serviceTitle"),
                    platform = o.optString("platform"),
                    amountInr = o.optDouble("amountInr", 0.0),
                    payeeUpiId = o.optString("payeeUpiId"),
                    payeeName = o.optString("payeeName"),
                    payUrl = o.optString("payUrl"),
                    formattedText = o.optString("formattedText"),
                    createdAtMillis = o.optLong("createdAtMillis", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveInvoices(list: List<InvoiceRecord>) {
        val arr = JSONArray()
        list.take(40).forEach { inv ->
            arr.put(
                JSONObject().apply {
                    put("invoiceId", inv.invoiceId)
                    put("clientName", inv.clientName)
                    put("serviceTitle", inv.serviceTitle)
                    put("platform", inv.platform)
                    put("amountInr", inv.amountInr)
                    put("payeeUpiId", inv.payeeUpiId)
                    put("payeeName", inv.payeeName)
                    put("payUrl", inv.payUrl)
                    put("formattedText", inv.formattedText)
                    put("createdAtMillis", inv.createdAtMillis)
                }
            )
        }
        prefs.edit().putString(KEY_INVOICES, arr.toString()).apply()
    }

    fun isAutoWithdrawEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_WITHDRAW_ENABLED, true)

    fun getAutoWithdrawThresholdInr(): Double =
        prefs.getFloat(KEY_AUTO_WITHDRAW_THRESHOLD, 500f).toDouble().coerceAtLeast(100.0)

    fun saveAutoWithdrawSettings(enabled: Boolean, thresholdInr: Double) {
        prefs.edit()
            .putBoolean(KEY_AUTO_WITHDRAW_ENABLED, enabled)
            .putFloat(KEY_AUTO_WITHDRAW_THRESHOLD, thresholdInr.toFloat().coerceAtLeast(100f))
            .apply()
    }
}
