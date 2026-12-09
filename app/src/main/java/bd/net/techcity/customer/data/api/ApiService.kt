package bd.net.techcity.customer.data.api

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.PUT
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @GET("app/config")
    suspend fun appConfig(): Envelope<AppConfigDto>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Envelope<LoginData>

    @GET("me")
    suspend fun me(): Envelope<CustomerDto>

    @POST("auth/logout")
    suspend fun logout(): Envelope<MessageDto>

    @POST("auth/refresh")
    suspend fun refresh(): Envelope<RefreshData>

    @POST("auth/change-password")
    suspend fun changePassword(@Body body: ChangePasswordRequest): Envelope<MessageDto>

    @GET("invoices")
    suspend fun invoices(@Query("page") page: Int, @Query("per_page") perPage: Int = 12): InvoicesResponse

    @GET("invoices/{id}")
    suspend fun invoice(@Path("id") id: Int): Envelope<InvoiceDto>

    @GET("payments")
    suspend fun payments(@Query("page") page: Int, @Query("per_page") perPage: Int = 20): PaymentsResponse

    @GET("payments/methods")
    suspend fun payMethods(): Envelope<PayMethodsDto>

    @POST("invoices/{id}/pay")
    suspend fun pay(@Path("id") id: Int, @Body body: PayRequest): Envelope<PayStartDto>

    @GET("payments/online/{id}")
    suspend fun payStatus(@Path("id") id: Int): Envelope<PayStatusDto>

    @GET("usage")
    suspend fun usage(@Query("days") days: Int = 30): Envelope<UsageDto>

    @GET("ticket-categories")
    suspend fun ticketCategories(): Envelope<List<TicketCategoryDto>>

    @GET("tickets")
    suspend fun tickets(): Envelope<List<TicketDto>>

    @POST("tickets")
    suspend fun createTicket(@Body body: NewTicketRequest): Envelope<TicketDto>

    @GET("tickets/{id}")
    suspend fun ticket(@Path("id") id: Int): Envelope<TicketDto>

    @POST("tickets/{id}/replies")
    suspend fun replyTicket(@Path("id") id: Int, @Body body: ReplyRequest): Envelope<TicketReplyDto>

    @GET("auth/devices")
    suspend fun devices(): Envelope<List<DeviceSessionDto>>

    @DELETE("auth/devices/{id}")
    suspend fun revokeDevice(@Path("id") id: Int): Envelope<MessageDto>

    @PUT("device/fcm")
    suspend fun updateFcm(@Body body: FcmTokenRequest): Envelope<MessageDto>

    @GET("referrals")
    suspend fun referralSummary(): Envelope<ReferralSummaryDto>

    @POST("referrals/apply")
    suspend fun applyReferral(@Body body: ApplyReferralRequest): Envelope<MessageDto>

    @GET("referrals/leaderboard")
    suspend fun referralLeaderboard(): Envelope<List<ReferralLeaderboardRowDto>>

    @POST("referrals/redeem-bill")
    suspend fun redeemReferralBill(@Body body: RedeemBillRequest = RedeemBillRequest()): Envelope<MessageDto>

    @GET("packages")
    suspend fun packages(): Envelope<List<PackageDto>>

    @GET("package-change-requests")
    suspend fun packageChangeRequests(): Envelope<List<PackageChangeRequestDto>>

    @POST("package-change-requests")
    suspend fun requestPackageChange(@Body body: RequestPackageChangeBody): Envelope<PackageChangeRequestDto>

    @POST("technician/feedback")
    suspend fun submitTechnicianFeedback(@Body body: TechnicianFeedbackRequest): Envelope<MessageDto>

    @GET("servers/live")
    suspend fun liveServers(): Envelope<List<LiveServerDto>>

    @GET("router/status")
    suspend fun routerStatus(): Envelope<RouterStatusDto>

    @POST("router/reboot")
    suspend fun rebootRouter(): Envelope<MessageDto>

    @PUT("router/wifi")
    suspend fun updateRouterWifi(@Body body: UpdateRouterWifiRequest): Envelope<MessageDto>

    @PUT("router/admin-access")
    suspend fun setRouterAdminAccess(@Body body: RouterAdminAccessRequest): Envelope<RouterStatusDto>

    @GET("notifications/latest")
    suspend fun latestNotifications(): Envelope<List<AppNotificationDto>>
}
