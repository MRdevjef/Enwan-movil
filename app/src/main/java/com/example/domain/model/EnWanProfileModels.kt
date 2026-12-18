package com.example.domain.model

enum class BiologicalSex(val key: String, val label: String) {
    MASCULINO("MASCULINO", "Masculino"),
    FEMENINO("FEMENINO", "Femenino");

    companion object {
        fun fromKey(raw: String?): BiologicalSex =
            entries.firstOrNull { it.key == raw } ?: MASCULINO
    }
}

enum class TrainingGoal(
    val key: String,
    val label: String,
    val subtitle: String,
    val badge: String
) {
    GANAR_MASA(
        key = "GANAR_MASA",
        label = "Ganar masa muscular",
        subtitle = "Hipertrofia progresiva, volumen y fuerza estructural",
        badge = "HIPERTROFIA"
    ),
    PERDER_PESO(
        key = "PERDER_PESO",
        label = "Perder peso",
        subtitle = "Gasto calórico elevado conservando tu masa magra",
        badge = "DEFINICIÓN"
    ),
    MANTENER_SALUD(
        key = "MANTENER_SALUD",
        label = "Mantener salud y energía",
        subtitle = "Vitalidad diaria, resistencia y movilidad sólida",
        badge = "VITALIDAD"
    );

    companion object {
        fun fromKey(raw: String?): TrainingGoal = when (raw) {
            "GANAR_MASA", "FUERZA", "HIPERTROFIA" -> GANAR_MASA
            "PERDER_PESO", "DEFINICION" -> PERDER_PESO
            "MANTENER_SALUD", "RENDIMIENTO" -> MANTENER_SALUD
            else -> GANAR_MASA
        }
    }
}

enum class ExperienceLevel(
    val key: String,
    val label: String,
    val timeRange: String,
    val description: String
) {
    PRINCIPIANTE(
        key = "PRINCIPIANTE",
        label = "Principiante",
        timeRange = "0–6 meses",
        description = "Domina la técnica base y activa adaptaciones iniciales seguras."
    ),
    INTERMEDIO(
        key = "INTERMEDIO",
        label = "Intermedio",
        timeRange = "6 meses–2 años",
        description = "Sobrecarga progresiva constante y control de volumen semanal."
    ),
    AVANZADO(
        key = "AVANZADO",
        label = "Avanzado",
        timeRange = "+2 años",
        description = "Mayor densidad, intensidad cercana al fallo y gestión fina de fatiga."
    );

    companion object {
        fun fromKey(raw: String?): ExperienceLevel =
            entries.firstOrNull { it.key == raw } ?: INTERMEDIO
    }
}

enum class TrainingEnvironment(
    val key: String,
    val label: String,
    val subtitle: String
) {
    CASA("CASA", "Casa", "Entrena donde estés con tu peso o equipo doméstico"),
    GIMNASIO("GIMNASIO", "Gimnasio", "Acceso completo a máquinas, poleas, barras y discos");

    companion object {
        fun fromKey(raw: String?): TrainingEnvironment =
            entries.firstOrNull { it.key == raw } ?: CASA
    }
}

enum class HomeEquipmentItem(
    val key: String,
    val label: String,
    val isAlwaysActive: Boolean = false
) {
    PESO_CORPORAL("PESO_CORPORAL", "Solo peso corporal", isAlwaysActive = true),
    SILLA_BANCO("SILLA_BANCO", "Silla / banco estable"),
    MOCHILA_PESO("MOCHILA_PESO", "Mochila con peso"),
    BOTELLAS_GARRAFAS("BOTELLAS_GARRAFAS", "Botellas / garrafas de agua"),
    BANDAS_ELASTICAS("BANDAS_ELASTICAS", "Bandas elásticas"),
    MANCUERNAS("MANCUERNAS", "Mancuernas");

    companion object {
        fun parseCsv(csv: String?): Set<HomeEquipmentItem> {
            val parsed = csv.orEmpty()
                .split(",")
                .mapNotNull { token -> entries.firstOrNull { it.key == token.trim() } }
                .toMutableSet()
            parsed.add(PESO_CORPORAL)
            return parsed
        }

        fun toKeyList(items: Set<HomeEquipmentItem>): List<String> =
            (items + PESO_CORPORAL).map { it.key }.distinct()

        fun toCsv(items: Set<HomeEquipmentItem>): String =
            toKeyList(items).joinToString(",")
    }
}

enum class CoachPersonality(
    val key: String,
    val label: String,
    val shortTone: String,
    val sampleQuote: String,
    val isSargeMode: Boolean = false
) {
    AMIGABLE(
        key = "AMIGABLE",
        label = "Amigable",
        shortTone = "Cálido y comprensivo",
        sampleQuote = "\"¡Hey! Hoy con 20 minutos ya sumamos un gran paso. Vamos a tu ritmo, tú puedes.\""
    ),
    EQUILIBRADO(
        key = "EQUILIBRADO",
        label = "Equilibrado",
        shortTone = "Coach técnico, claro y firme",
        sampleQuote = "\"Controla la bajada 2 segundos y empuja fuerte. Hoy toca subir +2.5 kg en tu serie principal.\""
    ),
    RETADOR(
        key = "RETADOR",
        label = "Retador",
        shortTone = "Competitivo, enfocado en récords",
        sampleQuote = "\"Tu mejor marca fueron 8 reps. Hoy rompemos ese techo y nos llevamos Puntos Rayo extra.\""
    ),
    MODO_SARGENTO(
        key = "MODO_SARGENTO",
        label = "Modo Sargento",
        shortTone = "Estricto, intenso y sin excusas",
        sampleQuote = "\"¡Arriba ya! Nadie va a levantar ese peso por ti. Apaga la excusa y dame 10 repeticiones limpias.\"",
        isSargeMode = true
    );

    companion object {
        fun fromKey(raw: String?): CoachPersonality =
            entries.firstOrNull { it.key == raw } ?: EQUILIBRADO
    }
}
