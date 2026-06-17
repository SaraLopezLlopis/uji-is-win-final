package es.uji.vj1229.ujiiswin.common

enum class Word (val wordType: WordType) {
    ALICE(WordType.SUBJECT),
    BABA(WordType.SUBJECT),
    BOB(WordType.SUBJECT),
    DEFEAT(WordType.PROPERTY),
    FLAG(WordType.SUBJECT),
    IS(WordType.IS),
    PUSH(WordType.PROPERTY),
    ROCK(WordType.SUBJECT),
    STOP(WordType.PROPERTY),
    SKULL(WordType.SUBJECT),
    UJI(WordType.SUBJECT),
    WALL(WordType.SUBJECT),
    WIN(WordType.PROPERTY),
    YOU(WordType.YOU),
    AND(WordType.AND);

    fun canBePredicate() = wordType == WordType.PROPERTY ||
            wordType == WordType.SUBJECT ||
            wordType == WordType.YOU

    fun isCharacter(): Boolean = wordType == WordType.SUBJECT
}
