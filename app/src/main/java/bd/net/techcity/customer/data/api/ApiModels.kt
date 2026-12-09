package bd.net.techcity.customer.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Envelope<T>(val data: T)

@Serializable
data class MessageDto(val message: String? = null)

@Serializable
data class LoginRequest(
    val code: String,
    val password: String,
    @SerialName("device_id") val deviceId: String,
    @SerialName("device_name") val deviceName: String? = null,
    @SerialName("app_version") val appVersion: String? = null,
)

@Serializable
data class LoginData(
    val token: String,
    @SerialName("token_type") val tokenType: String = "Bearer",
    @SerialName("expires_at") val expiresAt: String,
    @SerialName("must_change_password") val mustChangePassword: Boolean = false,
    val customer: CustomerDto,
)

@Serializable
data class RefreshData(
    val token: String,
    @SerialName("expires_at") val expiresAt: String,
)

@Serializable
data class ChangePasswordRequest(
    @SerialName("current_password") val currentPassword: String,
    @SerialName("new_password") val newPassword: String,
)

@Serializable
data class PackageDto(
    val id: Int = 0,
    val name: String = "",
    @SerialName("download_mbps") val downloadMbps: Int = 0,
    @SerialName("upload_mbps") val uploadMbps: Int = 0,
    val price: Double = 0.0,
    val description: String? = null,
    val featured: Boolean = false,
)

@Serializable
data class PackageChangeRequestDto(
    val id: Int = 0,
    @SerialName("package_name") val packageName: String = "",
    val status: String = "pending",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class RequestPackageChangeBody(
    @SerialName("package_id") val packageId: Int,
    val note: String? = null,
)

@Serializable
data class TechnicianFeedbackRequest(
    val rating: Int,
    val comment: String? = null,
    @SerialName("technician_id") val technicianId: Int? = null,
    @SerialName("ticket_id") val ticketId: Int? = null,
)

@Serializable
data class TicketTechnicianDto(
    val id: Int = 0,
    val name: String = "",
    val phone: String? = null,
    val role: String? = "Technician",
)

@Serializable
data class LiveServerDto(
    val id: Int = 0,
    val name: String = "",
    val host: String = "",
    val status: String = "online",
    @SerialName("latency_ms") val latencyMs: Int? = null,
    @SerialName("online_users") val onlineUsers: Int? = null,
    @SerialName("load_percent") val loadPercent: Int? = null,
)

@Serializable
data class RouterStatusDto(
    val connected: Boolean = false,
    val model: String? = null,
    val uptime: String? = null,
    val ssid: String? = null,
    @SerialName("wifi_name") val wifiName: String? = null,
    @SerialName("wifi_ssid") val wifiSsid: String? = null,
    @SerialName("wifi_password") val wifiPassword: String? = null,
    @SerialName("wifi_pass") val wifiPass: String? = null,
    val password: String? = null,
    @SerialName("router_url") val routerUrl: String? = null,
    @SerialName("router_ip") val routerIp: String? = null,
    @SerialName("ip_address") val ipAddress: String? = null,
    @SerialName("pppoe_username") val pppoeUsername: String? = null,
    @SerialName("admin_access_enabled") val adminAccessEnabled: Boolean = false,
    @SerialName("admin_session_active") val adminSessionActive: Boolean = false,
    @SerialName("admin_session_by") val adminSessionBy: String? = null,
) {
    fun resolvedSsid(): String? =
        wifiSsid?.takeIf { it.isNotBlank() }
            ?: ssid?.takeIf { it.isNotBlank() }
            ?: wifiName?.takeIf { it.isNotBlank() }

    fun resolvedPassword(): String? =
        wifiPassword?.takeIf { it.isNotBlank() }
            ?: wifiPass?.takeIf { it.isNotBlank() }
            ?: password?.takeIf { it.isNotBlank() }

    fun resolvedRouterTarget(): String? =
        routerUrl?.trim()?.takeIf { it.isNotBlank() }
            ?: routerIp?.trim()?.takeIf { it.isNotBlank() }
            ?: ipAddress?.trim()?.takeIf { it.isNotBlank() }

    fun resolvedRouterLaunchUrl(): String? {
        val raw = resolvedRouterTarget() ?: return null
        return if (raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true)) {
            raw
        } else {
            "http://$raw"
        }
    }
}

@Serializable
data class UpdateRouterWifiRequest(
    val ssid: String,
    val password: String? = null,
)

@Serializable
data class RouterAdminAccessRequest(
    val enabled: Boolean,
)

@Serializable
data class AppNotificationDto(
    val id: Int = 0,
    val title: String = "",
    val body: String = "",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class LastPaymentDto(
    val amount: Double = 0.0,
    val method: String? = null,
    @SerialName("paid_at") val paidAt: String? = null,
)

@Serializable
data class AssignedTechnicianDto(
    val id: Int = 0,
    val name: String = "",
    val phone: String? = null,
    val role: String? = "Technician",
)

@Serializable
data class CustomerDto(
    val code: String = "",
    val name: String = "",
    val phone: String? = null,
    val address: String? = null,
    val username: String? = null,
    val status: String = "active",
    @SerialName("suspend_reason") val suspendReason: String? = null,
    @SerialName("is_reseller_client") val isResellerClient: Boolean = false,
    @SerialName("is_waiver") val isWaiver: Boolean = false,
    @SerialName("package") val pkg: PackageDto? = null,
    @SerialName("monthly_bill") val monthlyBill: Double = 0.0,
    @SerialName("billing_day") val billingDay: Int? = null,
    @SerialName("expiry_date") val expiryDate: String? = null,
    val online: Boolean = false,
    @SerialName("due_total") val dueTotal: Double = 0.0,
    @SerialName("next_due_date") val nextDueDate: String? = null,
    @SerialName("last_payment") val lastPayment: LastPaymentDto? = null,
    @SerialName("must_change_password") val mustChangePassword: Boolean = false,
    @SerialName("assigned_technician") val assignedTechnician: AssignedTechnicianDto? = null,
)

@Serializable
data class MaintenanceDto(val enabled: Boolean = false, val message: String? = null)

@Serializable
data class SupportDto(val phone: String? = null, val whatsapp: String? = null)

@Serializable
data class AppConfigDto(
    val company: String? = null,
    @SerialName("min_version_code") val minVersionCode: Int = 0,
    @SerialName("latest_version_code") val latestVersionCode: Int = 0,
    @SerialName("latest_version_name") val latestVersionName: String? = null,
    @SerialName("update_url") val updateUrl: String? = null,
    val maintenance: MaintenanceDto = MaintenanceDto(),
    val support: SupportDto = SupportDto(),
)

// ---------- Bills, payment, usage, tickets ----------

@Serializable
data class InvoicePaymentDto(
    val id: Int = 0,
    val amount: Double = 0.0,
    val method: String? = null,
    @SerialName("trx_id") val trxId: String? = null,
    @SerialName("paid_at") val paidAt: String? = null,
)

@Serializable
data class InvoiceDto(
    val id: Int,
    @SerialName("invoice_no") val invoiceNo: String = "",
    @SerialName("billing_month") val billingMonth: String = "",
    val amount: Double = 0.0,
    val paid: Double = 0.0,
    val discount: Double = 0.0,
    val due: Double = 0.0,
    val status: String = "unpaid",
    @SerialName("due_date") val dueDate: String? = null,
    val overdue: Boolean = false,
    val payments: List<InvoicePaymentDto> = emptyList(),
)

@Serializable
data class PageMeta(
    val page: Int = 1,
    @SerialName("last_page") val lastPage: Int = 1,
    val total: Int = 0,
    @SerialName("total_due") val totalDue: Double = 0.0,
)

@Serializable
data class InvoicesResponse(val data: List<InvoiceDto> = emptyList(), val meta: PageMeta = PageMeta())

@Serializable
data class PaymentRowDto(
    val id: Int = 0,
    val amount: Double = 0.0,
    val method: String? = null,
    @SerialName("trx_id") val trxId: String? = null,
    @SerialName("invoice_no") val invoiceNo: String? = null,
    @SerialName("billing_month") val billingMonth: String? = null,
    @SerialName("paid_at") val paidAt: String? = null,
)

@Serializable
data class PaymentsResponse(val data: List<PaymentRowDto> = emptyList(), val meta: PageMeta = PageMeta())

@Serializable
data class PayMethodsDto(val bkash: Boolean = false, val nagad: Boolean = false)

@Serializable
data class PayRequest(val gateway: String)

@Serializable
data class PayStartDto(
    @SerialName("online_payment_id") val onlinePaymentId: Int,
    val gateway: String = "",
    val amount: Double = 0.0,
    val url: String,
    val status: String = "initiated",
)

@Serializable
data class PayStatusDto(
    val id: Int = 0,
    val status: String = "initiated",
    val gateway: String? = null,
    val amount: Double = 0.0,
    @SerialName("trx_id") val trxId: String? = null,
    @SerialName("invoice_id") val invoiceId: Int? = null,
    @SerialName("final") val isFinal: Boolean = false,
)

@Serializable
data class UsageDayDto(
    val date: String = "",
    @SerialName("download_bytes") val downloadBytes: Long = 0,
    @SerialName("upload_bytes") val uploadBytes: Long = 0,
    @SerialName("online_seconds") val onlineSeconds: Long = 0,
)

@Serializable
data class UsageMonthDto(
    @SerialName("download_bytes") val downloadBytes: Long = 0,
    @SerialName("upload_bytes") val uploadBytes: Long = 0,
)

@Serializable
data class UsageSessionDto(
    val ip: String? = null,
    val since: String? = null,
    @SerialName("uptime_seconds") val uptimeSeconds: Long = 0,
)

@Serializable
data class UsageDto(
    val online: Boolean = false,
    val session: UsageSessionDto? = null,
    val month: UsageMonthDto = UsageMonthDto(),
    val daily: List<UsageDayDto> = emptyList(),
    val note: String? = null,
)

@Serializable
data class TicketCategoryDto(val id: Int, val name: String = "")

@Serializable
data class TicketReplyDto(
    val id: Int = 0,
    val from: String = "support",
    val body: String = "",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class TicketDto(
    val id: Int,
    @SerialName("ticket_no") val ticketNo: String? = null,
    val subject: String = "",
    val status: String = "open",
    val priority: String = "normal",
    val category: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    val description: String? = null,
    val resolution: String? = null,
    @SerialName("assigned_technician") val assignedTechnician: TicketTechnicianDto? = null,
    @SerialName("technician_name") val technicianName: String? = null,
    @SerialName("technician_phone") val technicianPhone: String? = null,
    @SerialName("technician_id") val technicianId: Int? = null,
    val rating: Int? = null,
    val feedback: String? = null,
    val replies: List<TicketReplyDto> = emptyList(),
)

@Serializable
data class NewTicketRequest(
    @SerialName("category_id") val categoryId: Int? = null,
    val subject: String,
    val description: String? = null,
)

@Serializable
data class ReplyRequest(val body: String)

// ---------- Referrals & Devices ----------

@Serializable
data class ReferralSummaryDto(
    @SerialName("referral_code") val referralCode: String = "",
    @SerialName("share_text") val shareText: String? = null,
    @SerialName("total_referred") val totalReferred: Int = 0,
    @SerialName("qualified_count") val qualifiedCount: Int = 0,
    @SerialName("reward_balance") val rewardBalance: Double = 0.0,
    @SerialName("can_apply_code") val canApplyCode: Boolean = false,
    @SerialName("applied_code") val appliedCode: String? = null,
)

@Serializable
data class ApplyReferralRequest(val code: String)

@Serializable
data class ReferralLeaderboardRowDto(
    val rank: Int = 0,
    val name: String = "",
    val code: String = "",
    val count: Int = 0,
)

@Serializable
data class RedeemBillRequest(@SerialName("invoice_id") val invoiceId: Int? = null)

@Serializable
data class DeviceSessionDto(
    val id: Int,
    @SerialName("device_name") val deviceName: String? = null,
    @SerialName("app_version") val appVersion: String? = null,
    @SerialName("last_used_at") val lastUsedAt: String? = null,
    @SerialName("is_current") val isCurrent: Boolean = false,
)

@Serializable
data class FcmTokenRequest(
    val token: String,
    @SerialName("device_id") val deviceId: String? = null,
)
