package es.uji.vj1229.ujiiswin.play

interface PlayView {
    fun onLevelChanged()
    fun startWalkingSound()
    fun stopWalkingSound()
    fun playRockSound()
    fun playDefeatSound()
    fun playLevelEndSound()
    fun playGameEndSound()
}
