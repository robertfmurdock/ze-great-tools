package com.zegreatrob.tools.workcards

sealed interface WorkCardLookup {
    data class Found(val card: WorkCard) : WorkCardLookup

    sealed interface Failure : WorkCardLookup {
        val message: String
    }

    data class Malformed(val input: String, val idPrefix: String) : Failure {
        override val message get() = "'$input' is not a work card ID. Expected $idPrefix-<number>."
    }

    data class Missing(val id: String, val locations: List<String>) : Failure {
        override val message get() = "No work card $id in ${locations.joinToString(" or ")}."
    }

    data class Ambiguous(val id: String, val paths: List<String>) : Failure {
        override val message get() = "Multiple work cards match $id: ${paths.joinToString()}"
    }
}
