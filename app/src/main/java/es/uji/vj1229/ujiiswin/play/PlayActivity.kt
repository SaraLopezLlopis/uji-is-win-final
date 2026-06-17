package es.uji.vj1229.ujiiswin.play

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import androidx.activity.viewModels
import es.uji.vj1229.ujiiswin.R
import es.uji.vj1229.ujiiswin.graphics.Assets
import es.uji.vj1229.ujiiswin.graphics.GestureDetector
import es.uji.vj1229.ujiban.graphics.Position
import es.uji.vj1229.ujiban.graphics.PositionF
import es.uji.vj1229.ujiban.graphics.Transformation
import es.uji.vj1229.ujiban.graphics.plus
import es.uji.vj1229.ujiban.graphics.pt
import es.uji.vj1229.ujiban.graphics.toFloat
import es.uji.vj1229.framework.GameActivity
import es.uji.vj1229.framework.Graphics
import es.uji.vj1229.framework.IEventProcessor
import es.uji.vj1229.framework.TouchHandler

class PlayActivity : GameActivity(), PlayView, IEventProcessor {

    private val viewModel: PlayViewModel by viewModels()
    private val gestureDetector = GestureDetector()
    private var graphics: Graphics? = null
    private lateinit var transformation: Transformation
    private var transformationReady: Boolean = false

    private var walkPlayer: android.media.MediaPlayer? = null
    private var soundPool: android.media.SoundPool? = null
    private var pushSoundId: Int = 0
    private var defeatSoundId: Int = 0
    private var winSoundId: Int = 0
    private var finishSoundId: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        landscapeFullScreenOnCreate()
        super.onCreate(savedInstanceState)
        viewModel.view = this
        
        walkPlayer = android.media.MediaPlayer()
        try {
            val fd = assets.openFd("audio/Walk.mp3")
            walkPlayer?.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
            walkPlayer?.prepare()
        } catch (e: Exception) { e.printStackTrace() }

        soundPool = android.media.SoundPool.Builder().setMaxStreams(4).build()
        try {
            pushSoundId = soundPool?.load(assets.openFd("audio/PushRock.mp3"), 1) ?: 0
            defeatSoundId = soundPool?.load(assets.openFd("audio/Failure.mp3"), 1) ?: 0
            winSoundId = soundPool?.load(assets.openFd("audio/Win.mp3"), 1) ?: 0
            finishSoundId = soundPool?.load(assets.openFd("audio/FinJuego.mp3"), 1) ?: 0
        } catch (e: Exception) { e.printStackTrace() }
    }

    override fun onDestroy() {
        super.onDestroy()
        walkPlayer?.release()
        soundPool?.release()
    }

    override fun getEventProcessor(): IEventProcessor = this

    override fun onBitmapMeasuresAvailable(width: Int, height: Int) {
        graphics = Graphics(width, height)
        if (viewModel.state == PlayViewModel.State.UNINITIALIZED) {
            viewModel.initialize()
        } else {
            onLevelChanged()
        }
    }

    override fun onLevelChanged() {
        val g = graphics ?: return
        if (viewModel.state == PlayViewModel.State.NO_LEVELS) return
        val insets = safeInsets(g.width, g.height)
        transformation = Transformation(
            g.width, g.height, viewModel.rows, viewModel.cols + 1,
            insets[0], insets[1], insets[2], insets[3],
        )
        Assets.createAssets(this, transformation.cellSide)
        transformationReady = true
    }

    /** Returns [left, top, right, bottom] insets to keep content out of cutouts and gesture bars. */
    private fun safeInsets(width: Int, height: Int): IntArray {
        val rootInsets = window?.decorView?.rootWindowInsets
        val cutout = rootInsets?.displayCutout
        val gesture = rootInsets?.systemGestureInsets
        var left = cutout?.safeInsetLeft ?: 0
        var top = cutout?.safeInsetTop ?: 0
        var right = cutout?.safeInsetRight ?: 0
        var bottom = cutout?.safeInsetBottom ?: 0
        if (gesture != null) {
            left = maxOf(left, gesture.left)
            top = maxOf(top, gesture.top)
            right = maxOf(right, gesture.right)
            bottom = maxOf(bottom, gesture.bottom)
        }
        // Fallback: enforce a small percentage so we never render right at the edge.
        val fallbackX = (width * 0.02f).toInt()
        val fallbackY = (height * 0.02f).toInt()
        return intArrayOf(
            maxOf(left, fallbackX), maxOf(top, fallbackY),
            maxOf(right, fallbackX), maxOf(bottom, fallbackY),
        )
    }

    override fun onUpdate(deltaTime: Float, events: List<TouchHandler.TouchEvent>) {
        if (viewModel.state == PlayViewModel.State.UNINITIALIZED) return
        for (event in events) {
            val point = event.x pt event.y
            when (event.type) {
                TouchHandler.TouchType.TOUCH_DOWN -> gestureDetector.onTouchDown(point)
                TouchHandler.TouchType.TOUCH_UP -> {
                    val gesture = gestureDetector.onTouchUp(point)
                    when (gesture) {
                        is GestureDetector.Gesture.Click -> if (transformationReady) {
                            val pos = transformation.point2PositionF(gesture.point)
                            viewModel.onClick(pos)
                        }
                        is GestureDetector.Gesture.Swipe -> viewModel.onSwipe(gesture.direction)
                        GestureDetector.Gesture.None -> {}
                    }
                }
                TouchHandler.TouchType.TOUCH_DRAGGED -> gestureDetector.onDragged(point)
            }
        }
        viewModel.onUpdate(deltaTime)
        viewModel.onTickAnimations(deltaTime)
    }

    override fun onDrawingRequested(): Bitmap? {
        val g = graphics ?: return null
        g.clear(Color.rgb(20, 20, 30))

        when (viewModel.state) {
            PlayViewModel.State.UNINITIALIZED -> return g.frameBuffer
            PlayViewModel.State.NO_LEVELS -> {
                drawCenteredText(g, getString(R.string.play_no_levels), g.width / 2f, g.height / 2f, Color.WHITE, (g.height * 0.05f).toInt())
                return g.frameBuffer
            }
            else -> {}
        }
        if (!transformationReady) return g.frameBuffer
        drawBoard(g)
        drawItems(g)
        drawResetButton(g)
        drawStateText(g)
        return g.frameBuffer
    }

    private fun drawCenteredText(g: Graphics, text: String, x: Float, y: Float, color: Int, size: Int) {
        g.setTextColor(color)
        g.setTextSize(size)
        g.setTextAlign(Paint.Align.CENTER)
        g.drawText(x, y, text)
    }

    private fun drawBoard(g: Graphics) {
        with(transformation) {
            val w = col2X(viewModel.cols.toFloat()) - col2X(0f)
            val h = row2Y(viewModel.rows.toFloat()) - row2Y(0f)
            val border = Color.rgb(80, 80, 120)
            g.drawRect(col2X(0f) - 2, row2Y(0f) - 2, w + 4, h + 4, border)
            g.drawRect(col2X(0f), row2Y(0f), w, h, Color.rgb(40, 40, 60))
        }
    }

    private fun drawItems(g: Graphics) {
        val offset = if (viewModel.movementControl.moving) viewModel.movementControl.offset else null
        synchronized(viewModel.renderLock) {
            for (c in viewModel.characters) {
                val pos = if (c.moving && offset != null) c.position.toFloat() + offset else c.position.toFloat()
                val pt = transformation.positionF2Point(pos)
                val anim = Assets.characterAnimations[c.name]?.get(c.direction)
                val bmp = anim?.currentFrame ?: Assets.characterBitmaps[c.name]?.get(c.direction)
                if (bmp != null) g.drawBitmap(bmp, pt.x.toFloat(), pt.y.toFloat())
            }
            for (w in viewModel.words) {
                val pos = if (w.moving && offset != null) w.position.toFloat() + offset else w.position.toFloat()
                val pt = transformation.positionF2Point(pos)
                val bmp = Assets.wordBitmaps[w.name]
                if (bmp != null) g.drawBitmap(bmp, pt.x.toFloat(), pt.y.toFloat())
            }
        }
    }

    private fun drawResetButton(g: Graphics) {
        val bmp = Assets.resetButton ?: return
        with(transformation) {
            val x = col2X(viewModel.resetPosition.col.toFloat())
            val y = row2Y(viewModel.resetPosition.row.toFloat())
            g.drawBitmap(bmp, x, y)
        }
    }

    private fun drawStateText(g: Graphics) {
        // Draw at center to keep clear of gesture nav area at the bottom edge.
        val cx = g.width / 2f
        val cy = g.height / 2f
        when (viewModel.state) {
            PlayViewModel.State.LEVEL_COMPLETED -> {
                g.drawRect(0f, cy - g.height * 0.08f, g.width.toFloat(), g.height * 0.16f, Color.argb(180, 0, 0, 0))
                drawCenteredText(g, getString(R.string.play_level_completed), cx, cy, Color.YELLOW, (g.height * 0.06f).toInt())
            }
            PlayViewModel.State.ENDED -> {
                g.drawRect(0f, cy - g.height * 0.08f, g.width.toFloat(), g.height * 0.16f, Color.argb(180, 0, 0, 0))
                drawCenteredText(g, getString(R.string.play_all_completed), cx, cy, Color.GREEN, (g.height * 0.06f).toInt())
            }
            else -> {}
        }
    }

    override fun startWalkingSound() {
        walkPlayer?.start()
    }
    override fun stopWalkingSound() {}
    override fun playRockSound() {
        soundPool?.play(pushSoundId, 1f, 1f, 1, 0, 1f)
    }
    override fun playDefeatSound() {
        soundPool?.play(defeatSoundId, 1f, 1f, 1, 0, 1f)
    }
    override fun playLevelEndSound() {
        soundPool?.play(winSoundId, 1f, 1f, 1, 0, 1f)
    }
    override fun playGameEndSound() {
        soundPool?.play(finishSoundId, 1f, 1f, 1, 0, 1f)
    }
}
