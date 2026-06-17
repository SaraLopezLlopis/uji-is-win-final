package es.uji.vj1229.ujiiswin

import android.app.Application
import es.uji.vj1229.ujiiswin.play.Levels
import es.uji.vj1229.ujiiswin.repository.LevelRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class UjiIsWinApp : Application() {

    override fun onCreate() {
        super.onCreate()
        LevelRepository.init(this)
        // Seed in background so app launch doesn't block the main thread (avoids ANR).
        // PlayActivity awaits the repository via suspend functions, so the gating in
        // LevelRepository handles the wait without blocking UI.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (LevelRepository.isEmptyForSeed()) {
                    for (level in Levels.all) LevelRepository.addLevel(level)
                }
            } finally {
                LevelRepository.markSeedingDone()
            }
        }
    }
}
