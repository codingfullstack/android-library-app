package com.example.libraryapp.ui.common

fun normalizeStatus(status: String?): String? {
    return when (status) {
        "i\u00C5\u00A1duota" -> "išduota"
        "v\u00C4\u0097luoja" -> "vėluoja"
        "nura\u00C5\u00A1yta" -> "nurašyta"
        "gr\u00C4\u0085\u00C5\u00BEinta" -> "grąžinta"
        "at\u00C5\u00A1aukta" -> "atšaukta"
        "\u00C4\u00AFvykdyta" -> "įvykdyta"
        "pad\u00C4\u0097v\u00C4\u0097ta" -> "padėvėta"
        else -> status
    }
}

fun statusLabel(status: String?): String {
    return when (val normalized = normalizeStatus(status)) {
        "laisva" -> "Laisva"
        "išduota", "vėluoja" -> "Išduota"
        "prarasta" -> "Prarasta"
        "sugadinta" -> "Sugadinta"
        "tvarkoma" -> "Tvarkoma"
        "nurašyta" -> "Nurašytas fondas"
        "grąžinta" -> "Grąžinta"
        "atšaukta" -> "Atšaukta"
        "įvykdyta" -> "Įvykdyta"
        null -> "-"
        else -> normalized
    }
}

fun conditionLabel(condition: String?): String {
    return when (val normalized = normalizeStatus(condition)) {
        "nauja" -> "Nauja"
        "gera" -> "Gera"
        "padėvėta" -> "Padėvėta"
        "sugadinta" -> "Sugadinta"
        null -> "-"
        else -> normalized
    }
}
