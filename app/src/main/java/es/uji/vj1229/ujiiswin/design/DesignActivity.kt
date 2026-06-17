package es.uji.vj1229.ujiiswin.design

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import androidx.activity.viewModels
import es.uji.vj1229.ujiiswin.common.Character
import es.uji.vj1229.ujiiswin.common.WordBlock
import es.uji.vj1229.ujiiswin.graphics.Assets
import es.uji.vj1229.ujiiswin.graphics.GestureDetector
import es.uji.vj1229.ujiban.graphics.Position
import es.uji.vj1229.ujiban.graphics.Transformation
import es.uji.vj1229.ujiban.graphics.pt
import es.uji.vj1229.framework.GameActivity
import es.uji.vj1229.framework.Graphics
import es.uji.vj1229.framework.IEventProcessor
import es.uji.vj1229.framework.TouchHandler

class DesignActivity : GameActivity(), DesignView, IEventProcessor {

    private val viewModel: DesignViewModel by viewModels()
    private val gestureDetector = GestureDetector()
    private var graphics: Graphics? = null
    private lateinit var transformation: Transformation
    private var transformationReady: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        landscapeFullScreenOnCreate()
        super.onCreate(savedInstanceState)
        viewModel.view = this
    }

    override fun getEventProcessor(): IEventProcessor = this

    override fun onBitmapMeasuresAvailable(width: Int, height: Int) {
        graphics = Graphics(width, height)
        if (viewModel.state == DesignViewModel.State.UNINITIALIZED) viewModel.initialize()
        else onLevelChanged()
    }

    override fun onLevelChanged() {
        val g = graphics ?: return
        val insets = safeInsets(g.width, g.height)
        transformation = Transformation(
            g.width, g.height, viewModel.transformationRows, viewModel.transformationCols,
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
        val fallbackX = (width * 0.02f).toInt()
        val fallbackY = (height * 0.02f).toInt()
        return intArrayOf(
            maxOf(left, fallbackX), maxOf(top, fallbackY),
            maxOf(right, fallbackX), maxOf(bottom, fallbackY),
        )
    }

    override fun askDimensions() {
        LevelDimensionsDialog().show(supportFragmentManager, "dim")
    }

    override fun onUpdate(deltaTime: Float, events: List<TouchHandler.TouchEvent>) {
        for (event in events) {
            val point = event.x pt event.y
            when (event.type) {
                TouchHandler.TouchType.TOUCH_DOWN -> gestureDetector.onTouchDown(point)
                TouchHandler.TouchType.TOUCH_UP -> {
                    val gesture = gestureDetector.onTouchUp(point)
                    if (gesture is GestureDetector.Gesture.Click && transformationReady) {
                        val pos = transformation.point2PositionF(gesture.point)
                        viewModel.onClick(pos)
                    }
                }
                TouchHandler.TouchType.TOUCH_DRAGGED -> gestureDetector.onDragged(point)
            }
        }
    }

    override fun onDrawingRequested(): Bitmap? {
        val g = graphics ?: return null
        g.clear(Color.rgb(20, 20, 30))
        if (!transformationReady) return g.frameBuffer
        if (viewModel.state == DesignViewModel.State.UNINITIALIZED) return g.frameBuffer

        drawBoard(g)
        drawCells(g)
        drawButtons(g)
        return g.frameBuffer
    }

    private fun drawBoard(g: Graphics) {
        with(transformation) {
            val w = col2X(viewModel.cols.toFloat()) - col2X(0f)
            val h = row2Y(viewModel.rows.toFloat()) - row2Y(0f)
            g.drawRect(col2X(0f) - 2, row2Y(0f) - 2, w + 4, h + 4, Color.rgb(80, 80, 120))
            g.drawRect(col2X(0f), row2Y(0f), w, h, Color.rgb(40, 40, 60))
        }
    }

    private fun drawCells(g: Graphics) {
        synchronized(viewModel.renderLock) {
            val board = viewModel.board
            val rows = viewModel.rows
            val cols = viewModel.cols
            for (r in 0 until rows) {
                if (r >= board.size) break
                val rowArr = board[r]
                for (c in 0 until cols) {
                    if (c >= rowArr.size) break
                    val item = rowArr[c] ?: continue
                    val x = transformation.col2X(c.toFloat())
                    val y = transformation.row2Y(r.toFloat())
                    val bmp = when (item) {
                        is Character -> Assets.characterBitmaps[item.name]?.get(item.direction)
                        is WordBlock -> Assets.wordBitmaps[item.name]
                    }
                    if (bmp != null) g.drawBitmap(bmp, x, y)
                }
            }
        }
    }

    private fun drawButtons(g: Graphics) {
        val side = transformation.cellSideF
        for (b in viewModel.buttons) {
            if (!b.enabled) continue
            val pos = computeButtonPosition(b)
            val x = transformation.col2X(pos.col.toFloat())
            val y = transformation.row2Y(pos.row.toFloat())
            val bmp = when (b) {
                is DesignButton.NavigationButton -> when (b.type) {
                    DesignButton.ButtonType.PREVIOUS_LEVEL -> Assets.prevButton
                    DesignButton.ButtonType.NEXT_LEVEL -> Assets.nextButton
                    DesignButton.ButtonType.NEW_LEVEL -> Assets.newButton
                    DesignButton.ButtonType.CLEAR_LEVEL -> Assets.clearButton
                    DesignButton.ButtonType.STORE_LEVEL -> Assets.saveButton
                }
                is DesignButton.WordButton -> Assets.wordBitmaps[b.name]
                is DesignButton.CharacterButton -> Assets.characterBitmaps[b.name]?.get(es.uji.vj1229.ujiban.graphics.Direction.DOWN)
            }
            val highlighted = (b is DesignButton.WordButton && b.highlighted) ||
                (b is DesignButton.CharacterButton && b.highlighted)
            if (highlighted) g.drawRect(x - 4, y - 4, side + 8, side + 8, Color.YELLOW)
            if (bmp != null) g.drawBitmap(bmp, x, y)
        }
    }

    private fun computeButtonPosition(b: DesignButton): Position {
        return when (b) {
            is DesignButton.NavigationButton -> {
                val baseCol = viewModel.cols + 1
                Position(b.type.gridPos.row, baseCol + b.type.gridPos.col)
            }
            is DesignButton.WordButton, is DesignButton.CharacterButton -> {
                val baseCol = viewModel.cols + DesignViewModel.BUTTON_COLS + 1
                Position(b.position.row, baseCol + b.position.col)
            }
        }
    }
}
