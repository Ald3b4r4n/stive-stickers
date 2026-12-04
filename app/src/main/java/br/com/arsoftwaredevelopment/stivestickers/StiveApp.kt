package br.com.arsoftwaredevelopment.stivestickers

import android.app.Application
import br.com.arsoftwaredevelopment.stivestickers.data.PackRepository
import br.com.arsoftwaredevelopment.stivestickers.image.BackgroundRemover

class StiveApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PackRepository.init(this)
        BackgroundRemover.prefetchModel(this)
    }
}
