package es.uji.vj1229.ujiiswin.play

import es.uji.vj1229.ujiiswin.common.Word

data class Rule(val subject: Word, val predicate: Word) {
    override fun toString(): String = "${subject.name} is ${predicate.name}"
}
