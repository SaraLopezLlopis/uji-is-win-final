package es.uji.vj1229.ujiiswin.graphics

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import es.uji.vj1229.ujiiswin.common.Word
import es.uji.vj1229.framework.AnimatedBitmap
import es.uji.vj1229.ujiban.graphics.Direction

object Assets {

    val wordBitmaps: MutableMap<Word, Bitmap> = mutableMapOf()
    val characterBitmaps: MutableMap<Word, Map<Direction, Bitmap>> = mutableMapOf()
    val characterAnimations: MutableMap<Word, Map<Direction, AnimatedBitmap>> = mutableMapOf()

    var resetButton: Bitmap? = null
    var prevButton: Bitmap? = null
    var nextButton: Bitmap? = null
    var newButton: Bitmap? = null
    var saveButton: Bitmap? = null
    var clearButton: Bitmap? = null

    private var lastCellSide: Int = -1

    private fun colorFor(word: Word, isCharacter: Boolean): Int = when (word) {
        Word.ALICE -> if (isCharacter) Color.rgb(255, 192, 203) else Color.rgb(255, 105, 180)
        Word.BABA -> if (isCharacter) Color.rgb(255, 255, 255) else Color.rgb(220, 220, 220)
        Word.BOB -> if (isCharacter) Color.rgb(173, 216, 230) else Color.rgb(70, 130, 180)
        Word.FLAG -> if (isCharacter) Color.rgb(255, 215, 0) else Color.rgb(184, 134, 11)
        Word.ROCK -> if (isCharacter) Color.rgb(160, 160, 160) else Color.rgb(105, 105, 105)
        Word.SKULL -> if (isCharacter) Color.rgb(220, 220, 220) else Color.rgb(100, 100, 100)
        Word.UJI -> if (isCharacter) Color.rgb(0, 100, 0) else Color.rgb(0, 64, 0)
        Word.WALL -> if (isCharacter) Color.rgb(139, 69, 19) else Color.rgb(101, 67, 33)
        Word.IS -> Color.rgb(255, 255, 255)
        Word.YOU -> Color.rgb(255, 255, 100)
        Word.PUSH -> Color.rgb(180, 130, 255)
        Word.STOP -> Color.rgb(255, 100, 100)
        Word.WIN -> Color.rgb(100, 255, 100)
        Word.DEFEAT -> Color.rgb(80, 80, 80)
        Word.AND -> Color.rgb(255, 255, 255)
    }

    fun createAssets(context: Context, cellSide: Int) {
        if (cellSide == lastCellSide && wordBitmaps.isNotEmpty()) return
        lastCellSide = cellSide
        wordBitmaps.clear()
        characterBitmaps.clear()
        characterAnimations.clear()

        for (word in Word.entries) {
            wordBitmaps[word] = makeWordTile(word, cellSide)
        }
        for (word in Word.entries) {
            if (word.isCharacter()) {
                if (word == Word.ALICE || word == Word.BOB) {
                    val staticMap = mutableMapOf<Direction, Bitmap>()
                    val animMap = mutableMapOf<Direction, AnimatedBitmap>()
                    val assetName = if (word == Word.ALICE) "alice.png" else "bob.png"
                    try {
                        context.assets.open("images/$assetName").use { stream ->
                            val bitmap = android.graphics.BitmapFactory.decodeStream(stream)
                            if (bitmap != null) {
                                val frameWidth = bitmap.width / 3
                                val frameHeight = bitmap.height / 4
                                val colOrder = intArrayOf(1, 0, 1, 2)
                                
                                for (dir in Direction.entries) {
                                    val row = if (word == Word.BOB) {
                                        when (dir) {
                                            Direction.DOWN  -> 0
                                            Direction.RIGHT -> 1
                                            Direction.UP    -> 2
                                            Direction.LEFT  -> 3
                                        }
                                    } else {
                                        when (dir) {
                                            Direction.DOWN  -> 0
                                            Direction.LEFT  -> 1
                                            Direction.RIGHT -> 2
                                            Direction.UP    -> 3
                                        }
                                    }
                                    
                                    val staticFrame = Bitmap.createBitmap(bitmap, frameWidth, row * frameHeight, frameWidth, frameHeight)
                                    staticMap[dir] = Bitmap.createScaledBitmap(staticFrame, cellSide, cellSide, true)
                                    
                                    val frames = Array(4) { i ->
                                        val col = colOrder[i]
                                        val frame = Bitmap.createBitmap(bitmap, col * frameWidth, row * frameHeight, frameWidth, frameHeight)
                                        Bitmap.createScaledBitmap(frame, cellSide, cellSide, true)
                                    }
                                    animMap[dir] = AnimatedBitmap(0.2f, true, *frames)
                                }
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    if (staticMap.isNotEmpty()) {
                        characterBitmaps[word] = staticMap
                        characterAnimations[word] = animMap
                    }
                } else {
                    val staticMap = mutableMapOf<Direction, Bitmap>()
                    val animMap = mutableMapOf<Direction, AnimatedBitmap>()
                    val base = makeCharacterTile(context, word, cellSide)
                    val frames = Array(4) { base }
                    val anim = AnimatedBitmap(0.4f, true, *frames)
                    for (dir in Direction.entries) {
                        staticMap[dir] = base
                        animMap[dir] = anim
                    }
                    characterBitmaps[word] = staticMap
                    characterAnimations[word] = animMap
                }
            }
        }

        resetButton = makeButton("R", Color.rgb(200, 60, 60), cellSide)
        prevButton = makeButton("<", Color.rgb(80, 120, 200), cellSide)
        nextButton = makeButton(">", Color.rgb(80, 120, 200), cellSide)
        newButton = makeButton("+", Color.rgb(80, 200, 120), cellSide)
        saveButton = makeButton("OK", Color.rgb(80, 200, 120), cellSide)
        clearButton = makeButton("X", Color.rgb(200, 80, 80), cellSide)
    }

    private fun makeWordTile(word: Word, side: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val color = colorFor(word, isCharacter = false)
        paint.color = color
        canvas.drawRoundRect(RectF(2f, 2f, side - 2f, side - 2f), 6f, 6f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = darken(color)
        canvas.drawRoundRect(RectF(2f, 2f, side - 2f, side - 2f), 6f, 6f, paint)
        paint.style = Paint.Style.FILL
        paint.color = if (word == Word.IS || word == Word.AND) Color.rgb(40, 40, 60) else Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        val text = word.name
        val maxTextSize = side * 0.42f
        var size = maxTextSize
        while (paint.apply { textSize = size }.measureText(text) > side * 0.85f && size > 8f) {
            size -= 1f
        }
        paint.textSize = size
        val textBaseline = side / 2f - (paint.descent() + paint.ascent()) / 2f
        canvas.drawText(text, side / 2f, textBaseline, paint)
        return bitmap
    }

    private fun makeCharacterTile(context: Context, word: Word, side: Int): Bitmap {
        val assetName = when (word) {
            Word.ROCK -> "rock.png"
            Word.SKULL -> "skull.png"
            Word.FLAG -> "ujiFlag.jpg"
            Word.WALL -> "wall.png"
            else -> null
        }

        if (assetName != null) {
            try {
                context.assets.open("images/$assetName").use { stream ->
                    val bitmap = android.graphics.BitmapFactory.decodeStream(stream)
                    if (bitmap != null) {
                        return Bitmap.createScaledBitmap(bitmap, side, side, true)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val color = colorFor(word, isCharacter = true)
        paint.color = color
        when (word) {
            Word.UJI -> {
                canvas.drawRect(side * 0.15f, side * 0.15f, side * 0.85f, side * 0.85f, paint)
                paint.color = Color.WHITE
                paint.textAlign = Paint.Align.CENTER
                paint.textSize = side * 0.40f
                val baseline = side / 2f - (paint.descent() + paint.ascent()) / 2f
                canvas.drawText("UJI", side / 2f, baseline, paint)
            }
            Word.BABA -> {
                val bodyHalf = side * 0.28f
                val cx = side / 2f
                val cy = side / 2f - side * 0.05f
                val left = cx - bodyHalf
                val right = cx + bodyHalf
                val top = cy - bodyHalf
                val bottom = cy + bodyHalf
                // Body
                canvas.drawRect(left, top, right, bottom, paint)
                paint.color = darken(color)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                canvas.drawRect(left, top, right, bottom, paint)
                // Feet: small squares attached UNDER the body, flush with each side
                val footW = bodyHalf * 0.55f
                val footH = side * 0.13f
                paint.style = Paint.Style.FILL
                paint.color = color
                canvas.drawRect(left, bottom, left + footW, bottom + footH, paint)
                canvas.drawRect(right - footW, bottom, right, bottom + footH, paint)
                paint.color = darken(color)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                canvas.drawRect(left, bottom, left + footW, bottom + footH, paint)
                canvas.drawRect(right - footW, bottom, right, bottom + footH, paint)
                // Eyes
                paint.style = Paint.Style.FILL
                paint.color = Color.BLACK
                canvas.drawCircle(cx - bodyHalf * 0.45f, cy - bodyHalf * 0.15f, side * 0.04f, paint)
                canvas.drawCircle(cx + bodyHalf * 0.45f, cy - bodyHalf * 0.15f, side * 0.04f, paint)
            }
            else -> {
                canvas.drawRect(2f, 2f, side - 2f, side - 2f, paint)
            }
        }
        return bitmap
    }



    private fun makeButton(label: String, color: Int, side: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = color
        canvas.drawRoundRect(RectF(4f, 4f, side - 4f, side - 4f), 8f, 8f, paint)
        paint.color = darken(color)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        canvas.drawRoundRect(RectF(4f, 4f, side - 4f, side - 4f), 8f, 8f, paint)
        paint.color = Color.WHITE
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = side * 0.5f
        val baseline = side / 2f - (paint.descent() + paint.ascent()) / 2f
        canvas.drawText(label, side / 2f, baseline, paint)
        return bitmap
    }

    private fun darken(color: Int): Int {
        val r = (Color.red(color) * 0.6f).toInt()
        val g = (Color.green(color) * 0.6f).toInt()
        val b = (Color.blue(color) * 0.6f).toInt()
        return Color.rgb(r, g, b)
    }
}
