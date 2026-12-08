package info.sr8.postachannia

import android.app.Application

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Session.init(this)
        Push.init(this)
    }
}
