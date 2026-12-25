package com.example.data.qaida

/**
 * Single repository entrypoint for the authentic Mau (UP) edition:
 * "Noorani Qaida — Ba-Tasheel-e-Hijje wa Ijra"
 * (Markaz Bara-e-Tas'heeh-e-Adaigi-e-Huroof wa Qira'at-e-Quran Kareem, Maunath Bhanjan, Mau, UP, India)
 */
object NooraniQaidaRepository {
    val allTakhtis: List<QaidaTakhti> by lazy {
        NooraniQaidaExtraMashq.enrich(
            NooraniQaidaPart1.takhtis + NooraniQaidaPart2.takhtis
        )
    }

    val makharij: List<QaidaMakhraj> = NooraniQaidaPart2.makharijList

    val totalPracticeCards: Int by lazy {
        allTakhtis.sumOf { it.totalCards }
    }
}
