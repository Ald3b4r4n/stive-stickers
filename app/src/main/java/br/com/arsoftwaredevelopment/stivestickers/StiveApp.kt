package br.com.arsoftwaredevelopment.stivestickers

import android.app.Application
import br.com.arsoftwaredevelopment.stivestickers.data.PackRepository
import br.com.arsoftwaredevelopment.stivestickers.image.BackgroundRemover

class StiveApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PackRepository.init(this)
        BackgroundRemover.prefetchModel(this)
        // APKs de atualização já instalados (ou abandonados) não ocupam espaço.
        br.com.arsoftwaredevelopment.stivestickers.update.UpdateInstaller.cleanup(this)
    }
}
