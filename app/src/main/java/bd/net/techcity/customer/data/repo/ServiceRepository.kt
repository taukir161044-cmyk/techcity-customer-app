package bd.net.techcity.customer.data.repo

import bd.net.techcity.customer.data.api.ApiService
import bd.net.techcity.customer.data.api.ApplyReferralRequest
import bd.net.techcity.customer.data.api.FcmTokenRequest
import bd.net.techcity.customer.data.api.NewTicketRequest
import bd.net.techcity.customer.data.api.PayRequest
import bd.net.techcity.customer.data.api.RedeemBillRequest
import bd.net.techcity.customer.data.api.ReplyRequest
import bd.net.techcity.customer.data.api.RequestPackageChangeBody
import bd.net.techcity.customer.data.api.RouterAdminAccessRequest
import bd.net.techcity.customer.data.api.TechnicianFeedbackRequest
import bd.net.techcity.customer.data.api.UpdateRouterWifiRequest
import bd.net.techcity.customer.data.api.safeApi

class ServiceRepository(private val api: ApiService) {
    suspend fun invoices(page: Int) = safeApi { api.invoices(page) }
    suspend fun invoice(id: Int) = safeApi { api.invoice(id).data }
    suspend fun payments(page: Int) = safeApi { api.payments(page) }
    suspend fun payMethods() = safeApi { api.payMethods().data }
    suspend fun startPay(invoiceId: Int, gateway: String) = safeApi { api.pay(invoiceId, PayRequest(gateway)).data }
    suspend fun payStatus(id: Int) = safeApi { api.payStatus(id).data }
    suspend fun usage(days: Int = 30) = safeApi { api.usage(days).data }
    suspend fun ticketCategories() = safeApi { api.ticketCategories().data }
    suspend fun tickets() = safeApi { api.tickets().data }
    suspend fun createTicket(categoryId: Int?, subject: String, description: String?) =
        safeApi { api.createTicket(NewTicketRequest(categoryId, subject.trim(), description?.trim()?.ifBlank { null })).data }
    suspend fun ticket(id: Int) = safeApi { api.ticket(id).data }
    suspend fun reply(id: Int, body: String) = safeApi { api.replyTicket(id, ReplyRequest(body.trim())).data }

    suspend fun devices() = safeApi { api.devices().data }
    suspend fun revokeDevice(id: Int) = safeApi { api.revokeDevice(id).data }
    suspend fun updateFcm(token: String, deviceId: String? = null) = safeApi { api.updateFcm(FcmTokenRequest(token, deviceId)).data }
    suspend fun referralSummary() = safeApi { api.referralSummary().data }
    suspend fun applyReferral(code: String) = safeApi { api.applyReferral(ApplyReferralRequest(code.trim())).data }
    suspend fun referralLeaderboard() = safeApi { api.referralLeaderboard().data }
    suspend fun redeemReferralBill(invoiceId: Int? = null) = safeApi { api.redeemReferralBill(RedeemBillRequest(invoiceId)).data }

    suspend fun packages() = safeApi { api.packages().data }
    suspend fun packageChangeRequests() = safeApi { api.packageChangeRequests().data }
    suspend fun requestPackageChange(packageId: Int, note: String?) =
        safeApi { api.requestPackageChange(RequestPackageChangeBody(packageId, note?.trim()?.ifBlank { null })).data }
    suspend fun submitTechnicianFeedback(rating: Int, comment: String?, technicianId: Int?, ticketId: Int? = null) =
        safeApi { api.submitTechnicianFeedback(TechnicianFeedbackRequest(rating, comment?.trim()?.ifBlank { null }, technicianId, ticketId)).data }
    suspend fun liveServers() = safeApi { api.liveServers().data }
    suspend fun routerStatus() = safeApi { api.routerStatus().data }
    suspend fun rebootRouter() = safeApi { api.rebootRouter().data }
    suspend fun updateRouterWifi(ssid: String, password: String?) =
        safeApi { api.updateRouterWifi(UpdateRouterWifiRequest(ssid.trim(), password?.trim()?.ifBlank { null })).data }
    suspend fun setRouterAdminAccess(enabled: Boolean) =
        safeApi { api.setRouterAdminAccess(RouterAdminAccessRequest(enabled)).data }
    suspend fun latestNotifications() = safeApi { api.latestNotifications().data }
}
