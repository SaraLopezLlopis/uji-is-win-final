package es.uji.vj1229.ujiiswin.play

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import es.uji.vj1229.ujiban.graphics.Direction
import es.uji.vj1229.ujiban.graphics.Position
import es.uji.vj1229.ujiban.graphics.PositionF
import es.uji.vj1229.ujiban.graphics.plus
import es.uji.vj1229.ujiban.graphics.pos
import es.uji.vj1229.ujiban.graphics.toInt
import es.uji.vj1229.ujiiswin.common.Character
import es.uji.vj1229.ujiiswin.common.Item
import es.uji.vj1229.ujiiswin.common.Level
import es.uji.vj1229.ujiiswin.common.Word
import es.uji.vj1229.ujiiswin.common.WordBlock
import es.uji.vj1229.ujiiswin.common.WordType
import es.uji.vj1229.ujiiswin.graphics.Assets
import es.uji.vj1229.ujiiswin.repository.LevelRepository
import kotlinx.coroutines.launch

class PlayViewModel : ViewModel() {

    enum class State { UNINITIALIZED, NO_LEVELS, PLAYING, LEVEL_COMPLETED, ENDED }

    /** Lock shared with PlayActivity render thread to prevent CME on iteration. */
    val renderLock = Any()

    var view: PlayView? = null

    @Volatile
    var state: State = State.UNINITIALIZED
        private set

    @Volatile
    var level: Level = Level(8, 12, emptyList(), emptyList())
        private set

    private var levelNumber: Int = 0
    private var levelCount: Int = 0

    @Volatile private var loading: Boolean = false

    val rows get() = level.rows
    val cols get() = level.cols

    val characters: MutableList<Character> = mutableListOf()
    val words: MutableList<WordBlock> = mutableListOf()
    val you: MutableList<Character> = mutableListOf()

    val movementControl: MovementControl = MovementControl()

    @Volatile
    var board: Board = Board(1, 1)
        private set

    private val properties: Array<ArrayList<Word>> = Array(Word.entries.size) { ArrayList() }
    val rules: MutableList<Rule> = mutableListOf()

    val resetPosition: Position
        get() = 0 pos cols

    fun initialize() {
        if (state != State.UNINITIALIZED) return
        viewModelScope.launch {
            levelCount = LevelRepository.getNumLevels()
            if (levelCount == 0) {
                state = State.NO_LEVELS
                view?.onLevelChanged()
            } else {
                changeLevel(0)
            }
        }
    }

    fun reloadLevels() {
        viewModelScope.launch {
            levelCount = LevelRepository.getNumLevels()
            if (levelCount == 0) {
                state = State.NO_LEVELS
                synchronized(renderLock) {
                    characters.clear(); words.clear(); you.clear()
                }
                view?.onLevelChanged()
            } else if (state == State.NO_LEVELS || state == State.UNINITIALIZED) {
                changeLevel(0)
            }
        }
    }

    private fun changeLevel(num: Int) {
        if (loading) return
        loading = true
        viewModelScope.launch {
            try {
                if (num < 0 || num >= levelCount) {
                    state = State.NO_LEVELS
                    view?.onLevelChanged()
                    return@launch
                }
                val loaded = LevelRepository.getLevel(num)
                synchronized(renderLock) {
                    level = loaded
                    levelNumber = num
                    characters.clear()
                    words.clear()
                    you.clear()
                    loaded.characters.forEach { characters.add(Character(it.name, it.position)) }
                    loaded.words.forEach { words.add(WordBlock(it.name, it.position)) }
                    updateRulesLocked()
                    updateBoardLocked()
                }
                state = if (checkWin()) {
                    if (levelNumber + 1 >= levelCount) State.ENDED else State.LEVEL_COMPLETED
                } else {
                    State.PLAYING
                }
                view?.onLevelChanged()
            } finally {
                loading = false
            }
        }
    }

    fun resetCurrentLevel() {
        changeLevel(levelNumber)
    }

    fun goNextLevel() {
        if (levelNumber + 1 < levelCount) changeLevel(levelNumber + 1)
        else changeLevel(0)
    }

    private fun clearProperties() {
        properties.forEach { it.clear() }
    }

    infix fun Character.has(word: Word): Boolean =
        properties[this.name.ordinal].contains(word)

    private fun addProperty(rule: Rule) {
        val props = properties[rule.subject.ordinal]
        if (props.find { it == rule.predicate } == null) props.add(rule.predicate)
    }

    /** Caller must hold renderLock. */
    private fun updateRulesLocked() {
        clearProperties()
        rules.clear()
        you.clear()

        val rowSorted = words.sortedWith(Comparator { a, b ->
            if (a.position.row != b.position.row) a.position.row - b.position.row
            else a.position.col - b.position.col
        })
        findRulesInSorted(rowSorted, isHorizontal = true)

        val colSorted = words.sortedWith(Comparator { a, b ->
            if (a.position.col != b.position.col) a.position.col - b.position.col
            else a.position.row - b.position.row
        })
        findRulesInSorted(colSorted, isHorizontal = false)

        applyRulesIteratively()
    }

    private fun findRulesInSorted(sorted: List<WordBlock>, isHorizontal: Boolean) {
        for (i in sorted.indices) {
            if (sorted[i].name != Word.IS) continue

            val subjects = mutableListOf<Word>()
            var expectingAnd = false
            var currentSubjIdx = i - 1
            while (currentSubjIdx >= 0) {
                val curr = sorted[currentSubjIdx]
                val prev = sorted[currentSubjIdx + 1]
                val isConsecutive = if (isHorizontal) {
                    curr.position.row == prev.position.row && curr.position.col == prev.position.col - 1
                } else {
                    curr.position.col == prev.position.col && curr.position.row == prev.position.row - 1
                }
                if (!isConsecutive) break

                if (expectingAnd) {
                    if (curr.name == Word.AND) {
                        expectingAnd = false
                    } else {
                        break
                    }
                } else {
                    if (curr.name.wordType == WordType.SUBJECT) {
                        subjects.add(curr.name)
                        expectingAnd = true
                    } else {
                        break
                    }
                }
                currentSubjIdx--
            }

            val predicates = mutableListOf<Word>()
            var expectingAndPred = false
            var currentPredIdx = i + 1
            while (currentPredIdx < sorted.size) {
                val curr = sorted[currentPredIdx]
                val prev = sorted[currentPredIdx - 1]
                val isConsecutive = if (isHorizontal) {
                    curr.position.row == prev.position.row && curr.position.col == prev.position.col + 1
                } else {
                    curr.position.col == prev.position.col && curr.position.row == prev.position.row + 1
                }
                if (!isConsecutive) break

                if (expectingAndPred) {
                    if (curr.name == Word.AND) {
                        expectingAndPred = false
                    } else {
                        break
                    }
                } else {
                    if (curr.name.canBePredicate()) {
                        predicates.add(curr.name)
                        expectingAndPred = true
                    } else {
                        break
                    }
                }
                currentPredIdx++
            }

            if (subjects.isNotEmpty() && predicates.isNotEmpty()) {
                for (s in subjects) {
                    for (p in predicates) {
                        rules.add(Rule(s, p))
                    }
                }
            }
        }
    }

    private fun applyRulesIteratively() {
        var changed = true
        var iterations = 0
        while (changed && iterations < 8) {
            changed = false
            iterations++
            for (rule in rules) {
                when {
                    rule.predicate.wordType == WordType.PROPERTY -> {
                        val before = properties[rule.subject.ordinal].size
                        addProperty(rule)
                        if (properties[rule.subject.ordinal].size != before) changed = true
                    }
                    rule.predicate == Word.YOU -> {
                        val charsOfSubject = characters.filter { it.name == rule.subject }
                        for (c in charsOfSubject) {
                            if (!you.contains(c)) {
                                you.add(c)
                                changed = true
                            }
                        }
                    }
                    rule.predicate.wordType == WordType.SUBJECT -> {
                        for (c in characters) {
                            if (c.name == rule.subject && c.name != rule.predicate) {
                                c.name = rule.predicate
                                changed = true
                            }
                        }
                    }
                }
            }
        }
    }

    /** Caller must hold renderLock. */
    private fun updateBoardLocked() {
        val newBoard = Board(rows, cols)
        for (word in words) {
            if (inBounds(word.position)) newBoard[word.position] = Board.CellInfo.PUSH
        }
        for (c in characters) {
            if (!inBounds(c.position)) continue
            if (c has Word.PUSH) newBoard[c.position] = Board.CellInfo.PUSH
            if (c has Word.STOP) newBoard[c.position] = Board.CellInfo.STOP
        }
        for (y in you) {
            if (inBounds(y.position)) newBoard[y.position] = Board.CellInfo.YOU
        }
        board = newBoard
    }

    private fun inBounds(p: Position): Boolean =
        p.row in 0 until rows && p.col in 0 until cols

    fun onSwipe(direction: Direction) {
        if (state != State.PLAYING) return
        if (movementControl.moving) return
        synchronized(renderLock) {
            val anyMoved = you.map { tryMoveLocked(it, direction) }.any { it }
            if (anyMoved) {
                movementControl.start(direction)
                view?.startWalkingSound()
            }
        }
    }

    /** Caller must hold renderLock. */
    private fun tryMoveLocked(item: Item, direction: Direction): Boolean {
        val target = item.position + direction
        if (target.row !in 0 until rows || target.col !in 0 until cols) return false
        val cell = board[target]
        val moving = when (cell) {
            Board.CellInfo.EMPTY, Board.CellInfo.YOU -> true
            Board.CellInfo.PUSH -> findPushItem(target)?.let { tryMoveLocked(it, direction) } ?: false
            Board.CellInfo.STOP -> false
        }
        item.moving = moving
        if (moving) item.direction = direction
        return moving
    }

    private fun findPushItem(position: Position): Item? {
        for (word in words) if (word.position == position) return word
        for (c in characters) if (c.position == position && c has Word.PUSH) return c
        return null
    }

    fun onUpdate(deltaTime: Float) {
        if (!movementControl.moving) return
        movementControl.onUpdate(deltaTime)
        if (!movementControl.moving) {
            synchronized(renderLock) {
                commitMovementLocked()
            }
            view?.stopWalkingSound()
            onMovementEnd()
        }
    }

    fun onTickAnimations(deltaTime: Float) {
        val activeNames = HashSet<Word>()
        synchronized(renderLock) {
            for (c in characters) if (c.moving) activeNames.add(c.name)
        }
        for (name in activeNames) {
            Assets.characterAnimations[name]?.values?.forEach { it.onUpdate(deltaTime) }
        }
    }

    /** Caller must hold renderLock. */
    private fun commitMovementLocked() {
        val direction = movementControl.direction
        for (c in characters) if (c.moving) { c.position = c.position + direction; c.moving = false }
        for (w in words) if (w.moving) { w.position = w.position + direction; w.moving = false }
    }

    private fun onMovementEnd() {
        synchronized(renderLock) {
            updateRulesLocked()
            applyDefeatsLocked()
            updateBoardLocked()
        }
        if (checkWin()) {
            view?.playLevelEndSound()
            state = if (levelNumber + 1 >= levelCount) State.ENDED else State.LEVEL_COMPLETED
            if (state == State.ENDED) view?.playGameEndSound()
        }
    }

    /** Caller must hold renderLock. */
    private fun applyDefeatsLocked() {
        val toRemoveYou = mutableListOf<Character>()
        val toRemoveChars = mutableListOf<Character>()
        for (y in you) {
            for (c in characters) {
                if (c === y) continue
                if (c.position == y.position && (c has Word.DEFEAT)) {
                    toRemoveYou.add(y); toRemoveChars.add(c)
                    view?.playDefeatSound()
                }
            }
        }
        you.removeAll(toRemoveYou)
        characters.removeAll(toRemoveYou)
        characters.removeAll(toRemoveChars)
        if (toRemoveYou.isNotEmpty() && you.isEmpty()) {
            viewModelScope.launch { changeLevel(0) }
        }
    }

    private fun checkWin(): Boolean {
        synchronized(renderLock) {
            for (y in you) {
                if (y has Word.WIN) return true
                for (c in characters) {
                    if (c === y) continue
                    if (c.position == y.position && (c has Word.WIN)) return true
                }
            }
            return false
        }
    }

    fun onClick(position: PositionF) {
        if (loading) return
        when (state) {
            State.PLAYING -> {
                if (position.row < 0f || position.col < 0f) return
                val cell = position.toInt()
                if (cell == resetPosition) resetCurrentLevel()
            }
            State.LEVEL_COMPLETED -> {
                changeLevel(levelNumber + 1)
            }
            State.ENDED -> {
                changeLevel(0)
            }
            else -> {}
        }
    }
}
