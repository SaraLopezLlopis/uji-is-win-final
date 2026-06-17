package es.uji.vj1229.ujiiswin.design

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import es.uji.vj1229.ujiiswin.common.Character
import es.uji.vj1229.ujiiswin.common.Item
import es.uji.vj1229.ujiiswin.common.Level
import es.uji.vj1229.ujiiswin.common.Word
import es.uji.vj1229.ujiiswin.common.WordBlock
import es.uji.vj1229.ujiiswin.common.WordType
import es.uji.vj1229.ujiban.graphics.Position
import es.uji.vj1229.ujiban.graphics.PositionF
import es.uji.vj1229.ujiban.graphics.toInt
import es.uji.vj1229.ujiiswin.repository.LevelRepository
import kotlinx.coroutines.launch

class DesignViewModel : ViewModel() {

    enum class State { UNINITIALIZED, EDITING, VIEWING }

    companion object {
        const val MIN_ROWS = 4
        const val MAX_ROWS = 20
        const val MIN_COLS = 7
        const val MAX_COLS = 30
        const val BUTTON_COLS = 2
        const val PALETTE_COLS = 4
    }

    /** Lowest grid row the side panel must accommodate (set after buildButtons). */
    private var lastPanelRow: Int = 0

    /** Lock shared with DesignActivity render thread to prevent CME. */
    val renderLock = Any()

    var view: DesignView? = null

    @Volatile
    var state: State = State.UNINITIALIZED
        private set

    @Volatile
    var rows: Int = MIN_ROWS
        private set

    @Volatile
    var cols: Int = MIN_COLS
        private set

    @Volatile
    var transformationRows: Int = MIN_ROWS + 6
        private set

    @Volatile
    var transformationCols: Int = MIN_COLS + BUTTON_COLS + PALETTE_COLS
        private set

    @Volatile
    var board: Array<Array<Item?>> = Array(MIN_ROWS) { arrayOfNulls(MIN_COLS) }
        private set

    private var currentLevel: Int = 0
    private var levelCount: Int = 0
    private var newLevelPending: Level? = null
    private var loadedLevelId: Long = 0

    @Volatile private var loading: Boolean = false

    val buttons: MutableList<DesignButton> = mutableListOf()
    var currentButton: DesignButton? = null
        private set

    init {
        buildButtons()
    }

    private fun buildButtons() {
        buttons.clear()
        // Nav buttons live at rows 0..1 (top of side panel) — see computeButtonPosition.
        for (type in DesignButton.ButtonType.entries) {
            buttons.add(DesignButton.NavigationButton(type, type.gridPos))
        }
        // Word palette: starts at row 2, in PALETTE_COLS columns.
        var paletteRow = 0
        var paletteCol = 0
        for (word in Word.entries) {
            val pos = Position(2 + paletteRow, paletteCol)
            buttons.add(DesignButton.WordButton(pos, word))
            paletteCol++
            if (paletteCol >= PALETTE_COLS) { paletteCol = 0; paletteRow++ }
        }
        // Character palette: 1 row gap below word palette, then PALETTE_COLS-wide grid.
        val wordRowsUsed = paletteRow + (if (paletteCol == 0) 0 else 1)
        val charBaseRow = 2 + wordRowsUsed + 1
        var charRow = 0
        var charCol = 0
        for (word in Word.entries) {
            if (word.wordType != WordType.SUBJECT) continue
            val pos = Position(charBaseRow + charRow, charCol)
            buttons.add(DesignButton.CharacterButton(pos, word))
            charCol++
            if (charCol >= PALETTE_COLS) { charCol = 0; charRow++ }
        }
        val charRowsUsed = charRow + (if (charCol == 0) 0 else 1)
        lastPanelRow = charBaseRow + charRowsUsed - 1
    }

    fun initialize() {
        if (state != State.UNINITIALIZED) return
        viewModelScope.launch {
            levelCount = LevelRepository.getNumLevels()
            if (levelCount == 0) newLevel() else changeLevel(0)
        }
    }

    private fun newLevel() {
        view?.askDimensions()
    }

    fun onNewLevelDimensions(rows: Int, cols: Int) {
        if (rows !in MIN_ROWS..MAX_ROWS || cols !in MIN_COLS..MAX_COLS) return
        newLevelPending = Level(rows, cols, emptyList(), emptyList())
        changeLevel(levelCount)
    }

    fun changeLevel(index: Int) {
        if (loading) return
        loading = true
        viewModelScope.launch {
            try {
                levelCount = LevelRepository.getNumLevels()
                val effective = newLevelPending != null && index == levelCount
                val level: Level = when {
                    effective -> newLevelPending!!
                    index in 0 until levelCount -> LevelRepository.getLevel(index)
                    else -> return@launch
                }
                currentLevel = index
                synchronized(renderLock) {
                    applyLevelLocked(level)
                }
                state = State.VIEWING
                updateButtons()
                view?.onLevelChanged()
            } finally {
                loading = false
            }
        }
    }

    /** Caller must hold renderLock. */
    private fun applyLevelLocked(level: Level) {
        rows = level.rows
        cols = level.cols
        loadedLevelId = level.id
        // Grid must fit BOTH the level board (`rows`) AND the side panel (palette + chars).
        // +1 to leave a single empty row beneath the last visible item.
        transformationRows = maxOf(rows, lastPanelRow + 1)
        transformationCols = cols + BUTTON_COLS + PALETTE_COLS + 1
        val newBoard: Array<Array<Item?>> = Array(rows) { arrayOfNulls(cols) }
        for (c in level.characters) {
            if (c.position.row in 0 until rows && c.position.col in 0 until cols) {
                newBoard[c.position.row][c.position.col] = Character(c.name, c.position)
            }
        }
        for (w in level.words) {
            if (w.position.row in 0 until rows && w.position.col in 0 until cols) {
                newBoard[w.position.row][w.position.col] = WordBlock(w.name, w.position)
            }
        }
        board = newBoard
    }

    private fun updateButtons() {
        for (b in buttons) b.enabled = false
        if (state == State.UNINITIALIZED) return
        val nav: (DesignButton.ButtonType) -> DesignButton.NavigationButton? = { t ->
            buttons.filterIsInstance<DesignButton.NavigationButton>().firstOrNull { it.type == t }
        }
        if (state == State.EDITING) {
            nav(DesignButton.ButtonType.STORE_LEVEL)?.enabled = true
            nav(DesignButton.ButtonType.CLEAR_LEVEL)?.enabled = true
        } else {
            if (currentLevel > 0) nav(DesignButton.ButtonType.PREVIOUS_LEVEL)?.enabled = true
            val isNew = newLevelPending != null && currentLevel == levelCount
            val isLastSaved = currentLevel == levelCount - 1 && !isNew
            if (currentLevel < levelCount - 1 && !isNew) nav(DesignButton.ButtonType.NEXT_LEVEL)?.enabled = true
            if (isLastSaved || levelCount == 0) nav(DesignButton.ButtonType.NEW_LEVEL)?.enabled = true
        }
        for (b in buttons) {
            if (b is DesignButton.WordButton || b is DesignButton.CharacterButton) b.enabled = true
        }
    }

    fun onClick(positionF: PositionF) {
        if (state == State.UNINITIALIZED) return
        if (loading) return
        if (positionF.row < 0f || positionF.col < 0f) return
        val pos = positionF.toInt()
        val handled = handleButtonClick(pos)
        if (handled) {
            view?.onLevelChanged()
            return
        }
        handleCellClick(pos)
        view?.onLevelChanged()
    }

    private fun handleButtonClick(pos: Position): Boolean {
        for (b in buttons) {
            if (!b.enabled) continue
            val bPos = computeButtonPosition(b)
            if (bPos == pos) {
                onButtonPressed(b)
                return true
            }
        }
        return false
    }

    private fun computeButtonPosition(b: DesignButton): Position {
        return when (b) {
            is DesignButton.NavigationButton -> {
                // Nav buttons live in the top-left of the side panel (rows 0-1, cols cols+1..cols+2).
                val baseCol = cols + 1
                Position(b.type.gridPos.row, baseCol + b.type.gridPos.col)
            }
            is DesignButton.WordButton, is DesignButton.CharacterButton -> {
                val baseCol = cols + BUTTON_COLS + 1
                Position(b.position.row, baseCol + b.position.col)
            }
        }
    }

    private fun onButtonPressed(b: DesignButton) {
        when (b) {
            is DesignButton.NavigationButton -> when (b.type) {
                DesignButton.ButtonType.PREVIOUS_LEVEL -> changeLevel(currentLevel - 1)
                DesignButton.ButtonType.NEXT_LEVEL -> changeLevel(currentLevel + 1)
                DesignButton.ButtonType.NEW_LEVEL -> newLevel()
                DesignButton.ButtonType.CLEAR_LEVEL -> changeLevel(currentLevel)
                DesignButton.ButtonType.STORE_LEVEL -> storeLevel()
            }
            is DesignButton.WordButton -> {
                (currentButton as? DesignButton.WordButton)?.highlighted = false
                (currentButton as? DesignButton.CharacterButton)?.highlighted = false
                b.highlighted = true
                currentButton = b
            }
            is DesignButton.CharacterButton -> {
                (currentButton as? DesignButton.WordButton)?.highlighted = false
                (currentButton as? DesignButton.CharacterButton)?.highlighted = false
                b.highlighted = true
                currentButton = b
            }
        }
    }

    private fun handleCellClick(pos: Position) {
        if (pos.row !in 0 until rows || pos.col !in 0 until cols) return
        val current = currentButton ?: return
        synchronized(renderLock) {
            val existing = board[pos.row][pos.col]
            when (current) {
                is DesignButton.WordButton -> {
                    board[pos.row][pos.col] = if (existing is WordBlock && existing.name == current.name) null
                    else WordBlock(current.name, pos)
                }
                is DesignButton.CharacterButton -> {
                    board[pos.row][pos.col] = if (existing is Character && existing.name == current.name) null
                    else Character(current.name, pos)
                }
                else -> {}
            }
        }
        state = State.EDITING
        updateButtons()
    }

    private fun storeLevel() {
        if (loading) return
        loading = true
        viewModelScope.launch {
            try {
                val chars = mutableListOf<Character>()
                val ws = mutableListOf<WordBlock>()
                synchronized(renderLock) {
                    for (r in 0 until rows) for (c in 0 until cols) {
                        when (val it = board[r][c]) {
                            is Character -> chars.add(Character(it.name, Position(r, c)))
                            is WordBlock -> ws.add(WordBlock(it.name, Position(r, c)))
                            null -> {}
                        }
                    }
                }
                val isNew = newLevelPending != null && loadedLevelId == 0L
                val level = Level(rows, cols, chars, ws, loadedLevelId)
                val newId = if (isNew) LevelRepository.addLevel(level) else LevelRepository.replaceLevel(level)
                loadedLevelId = newId
                newLevelPending = null
                levelCount = LevelRepository.getNumLevels()
                state = State.VIEWING
                updateButtons()
                view?.onLevelChanged()
            } finally {
                loading = false
            }
        }
    }
}
