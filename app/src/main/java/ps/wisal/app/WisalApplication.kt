package ps.wisal.app

import android.app.Application
import ps.wisal.app.core.AppContainer

class WisalApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
