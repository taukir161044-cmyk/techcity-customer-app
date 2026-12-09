package bd.net.techcity.customer

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import bd.net.techcity.customer.core.SecureStore
import bd.net.techcity.customer.data.api.ApiClient
import bd.net.techcity.customer.data.repo.AuthRepository
import bd.net.techcity.customer.data.repo.ServiceRepository
import kotlinx.coroutines.flow.MutableSharedFlow

/** Chhoto manual DI container: shob shared object ekhane. */
class AppContainer(context: Context) {
    val store = SecureStore(context.applicationContext)

    /** Server 401 dile (session shesh) ei flow e event ashe. */
    val sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private val client = ApiClient(store) { sessionExpired.tryEmit(Unit) }
    val authRepo = AuthRepository(client.service, store)
    val serviceRepo = ServiceRepository(client.service)

    fun <T : ViewModel> factory(build: () -> T): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <V : ViewModel> create(modelClass: Class<V>): V = build() as V
        }
}
