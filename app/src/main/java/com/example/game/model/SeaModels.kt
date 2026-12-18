package com.example.game.model

import androidx.compose.ui.graphics.Color

enum class ShipClass(
    val titleRu: String,
    val subtitleRu: String,
    val roleRu: String,
    val lengthM: Float,
    val beamHeightM: Float,
    val draftM: Float,
    val massTons: Float,
    val maxSpeedKnots: Float,
    val enginePower: Float,
    val stabilityFactor: Float,
    val sailArea: Float,
    val isSubmarine: Boolean,
    val hullPrimaryHex: Long,
    val hullSecondaryHex: Long,
    val superstructureHex: Long,
    val accentHex: Long,
) {
    CARGO(
        titleRu = "Борей",
        subtitleRu = "Контейнеровоз",
        roleRu = "Тяжёлый грузовой лайнер с высокой инерцией и палубными контейнерами",
        lengthM = 34f,
        beamHeightM = 6.4f,
        draftM = 3.2f,
        massTons = 195f,
        maxSpeedKnots = 22f,
        enginePower = 980f,
        stabilityFactor = 1.08f,
        sailArea = 0f,
        isSubmarine = false,
        hullPrimaryHex = 0xFF1F384A,
        hullSecondaryHex = 0xFF9E2B25,
        superstructureHex = 0xFFF1F5F9,
        accentHex = 0xFFF59E0B,
    ),
    TUG(
        titleRu = "Геркулес",
        subtitleRu = "Спасательный буксир",
        roleRu = "Манёвренный, непотопляемый, легко пробивает крутой штормовой вал",
        lengthM = 17f,
        beamHeightM = 4.6f,
        draftM = 2.4f,
        massTons = 68f,
        maxSpeedKnots = 18f,
        enginePower = 720f,
        stabilityFactor = 1.55f,
        sailArea = 0f,
        isSubmarine = false,
        hullPrimaryHex = 0xFFDC4C2E,
        hullSecondaryHex = 0xFF1B2732,
        superstructureHex = 0xFFFDF8F0,
        accentHex = 0xFFFBBF24,
    ),
    CUTTER(
        titleRu = "Стрела",
        subtitleRu = "Патрульный катер",
        roleRu = "Глиссирующий корпус с прыжками на гребнях волн и маячком",
        lengthM = 15f,
        beamHeightM = 3.2f,
        draftM = 1.4f,
        massTons = 26f,
        maxSpeedKnots = 42f,
        enginePower = 540f,
        stabilityFactor = 1.25f,
        sailArea = 0f,
        isSubmarine = false,
        hullPrimaryHex = 0xFFE2ECF2,
        hullSecondaryHex = 0xFF0E4B75,
        superstructureHex = 0xFFF8FAFC,
        accentHex = 0xFF38BDF8,
    ),
    SAILBOAT(
        titleRu = "Альбатрос",
        subtitleRu = "Парусная яхта",
        roleRu = "Тяжёлый киль и большой парус — идёт под ветром даже без двигателя",
        lengthM = 18f,
        beamHeightM = 3.1f,
        draftM = 2.6f,
        massTons = 30f,
        maxSpeedKnots = 24f,
        enginePower = 185f,
        stabilityFactor = 1.65f,
        sailArea = 1.0f,
        isSubmarine = false,
        hullPrimaryHex = 0xFFF7FAFC,
        hullSecondaryHex = 0xFF145374,
        superstructureHex = 0xFFDEC39A,
        accentHex = 0xFF2DD4BF,
    ),
    TANKER(
        titleRu = "Норд",
        subtitleRu = "Танкер",
        roleRu = "Длинный низкий корпус и огромная инерция — режет зыбь как лезвие",
        lengthM = 40f,
        beamHeightM = 5.4f,
        draftM = 3.3f,
        massTons = 235f,
        maxSpeedKnots = 18f,
        enginePower = 1120f,
        stabilityFactor = 1.02f,
        sailArea = 0f,
        isSubmarine = false,
        hullPrimaryHex = 0xFF2B2D35,
        hullSecondaryHex = 0xFFB83227,
        superstructureHex = 0xFFEBEFF3,
        accentHex = 0xFFEF4444,
    ),
    CRUISER(
        titleRu = "Океан",
        subtitleRu = "Круизный лайнер",
        roleRu = "Многопалубное судно с тёплой иллюминацией и плавным ходом",
        lengthM = 37f,
        beamHeightM = 7.8f,
        draftM = 3.1f,
        massTons = 215f,
        maxSpeedKnots = 26f,
        enginePower = 1080f,
        stabilityFactor = 1.12f,
        sailArea = 0f,
        isSubmarine = false,
        hullPrimaryHex = 0xFFF4F8FB,
        hullSecondaryHex = 0xFF0E2C47,
        superstructureHex = 0xFFFFFFFF,
        accentHex = 0xFF38BDF8,
    ),
    SUBMARINE(
        titleRu = "Кракен",
        subtitleRu = "Подводная лодка",
        roleRu = "Регулируемый балласт для погружения под волны и сонарного режима",
        lengthM = 25f,
        beamHeightM = 4.2f,
        draftM = 3.2f,
        massTons = 118f,
        maxSpeedKnots = 28f,
        enginePower = 820f,
        stabilityFactor = 1.75f,
        sailArea = 0f,
        isSubmarine = true,
        hullPrimaryHex = 0xFF26353D,
        hullSecondaryHex = 0xFF1A252C,
        superstructureHex = 0xFF354752,
        accentHex = 0xFF2DD4BF,
    );

    val hullPrimaryColor: Color get() = Color(hullPrimaryHex)
    val hullSecondaryColor: Color get() = Color(hullSecondaryHex)
    val superstructureColor: Color get() = Color(superstructureHex)
    val accentColor: Color get() = Color(accentHex)
}

enum class WeatherPreset(
    val titleRu: String,
    val descriptionRu: String,
    val waveAmplitude: Float,
    val waveLength: Float,
    val windSpeed: Float,
    val choppiness: Float,
    val rainIntensity: Float,
    val lightningChance: Float,
    val skyTopHex: Long,
    val skyHorizonHex: Long,
    val sunColorHex: Long,
    val waterSurfaceHex: Long,
    val waterMidHex: Long,
    val waterDeepHex: Long,
    val foamAlpha: Float,
    val ambientLight: Float,
) {
    CALM(
        titleRu = "Штиль",
        descriptionRu = "Чистый горизонт и мягкая зыбь",
        waveAmplitude = 0.65f,
        waveLength = 34f,
        windSpeed = 2.0f,
        choppiness = 0.25f,
        rainIntensity = 0f,
        lightningChance = 0f,
        skyTopHex = 0xFF146199,
        skyHorizonHex = 0xFF8CD5E8,
        sunColorHex = 0xFFFFF3C4,
        waterSurfaceHex = 0xFF20BAC5,
        waterMidHex = 0xFF0E7490,
        waterDeepHex = 0xFF04263B,
        foamAlpha = 0.52f,
        ambientLight = 1.0f,
    ),
    BREEZE(
        titleRu = "Бриз",
        descriptionRu = "Живые волны для парусного хода",
        waveAmplitude = 1.65f,
        waveLength = 29f,
        windSpeed = 9.0f,
        choppiness = 0.52f,
        rainIntensity = 0f,
        lightningChance = 0f,
        skyTopHex = 0xFF0F4C81,
        skyHorizonHex = 0xFF69BDD2,
        sunColorHex = 0xFFFFEAB0,
        waterSurfaceHex = 0xFF18A5B8,
        waterMidHex = 0xFF0A5D7A,
        waterDeepHex = 0xFF031F31,
        foamAlpha = 0.72f,
        ambientLight = 0.94f,
    ),
    SUNSET(
        titleRu = "Закат",
        descriptionRu = "Золотой океан и длинная зыбь",
        waveAmplitude = 1.4f,
        waveLength = 38f,
        windSpeed = 5.5f,
        choppiness = 0.38f,
        rainIntensity = 0f,
        lightningChance = 0f,
        skyTopHex = 0xFF1D2448,
        skyHorizonHex = 0xFFEF8354,
        sunColorHex = 0xFFFFB74D,
        waterSurfaceHex = 0xFF2A7B88,
        waterMidHex = 0xFF103F56,
        waterDeepHex = 0xFF051829,
        foamAlpha = 0.65f,
        ambientLight = 0.76f,
    ),
    STORM(
        titleRu = "Шторм",
        descriptionRu = "Высокие валы, ливень и молнии",
        waveAmplitude = 3.55f,
        waveLength = 25f,
        windSpeed = 19.5f,
        choppiness = 0.85f,
        rainIntensity = 0.75f,
        lightningChance = 0.14f,
        skyTopHex = 0xFF0B1824,
        skyHorizonHex = 0xFF2D4859,
        sunColorHex = 0xFF6C8A9C,
        waterSurfaceHex = 0xFF145966,
        waterMidHex = 0xFF083244,
        waterDeepHex = 0xFF02111C,
        foamAlpha = 0.92f,
        ambientLight = 0.45f,
    ),
    HURRICANE(
        titleRu = "Ураган",
        descriptionRu = "Экстремальные волны-убийцы и гроза",
        waveAmplitude = 5.6f,
        waveLength = 23f,
        windSpeed = 30.0f,
        choppiness = 1.0f,
        rainIntensity = 1.0f,
        lightningChance = 0.32f,
        skyTopHex = 0xFF070D14,
        skyHorizonHex = 0xFF1E2D3D,
        sunColorHex = 0xFF475569,
        waterSurfaceHex = 0xFF0F404C,
        waterMidHex = 0xFF062130,
        waterDeepHex = 0xFF010A12,
        foamAlpha = 1.0f,
        ambientLight = 0.30f,
    ),
    NIGHT(
        titleRu = "Ночь",
        descriptionRu = "Лунная дорожка и свет огней",
        waveAmplitude = 1.25f,
        waveLength = 32f,
        windSpeed = 5.0f,
        choppiness = 0.40f,
        rainIntensity = 0f,
        lightningChance = 0f,
        skyTopHex = 0xFF020814,
        skyHorizonHex = 0xFF0E2942,
        sunColorHex = 0xFFE2E8F0,
        waterSurfaceHex = 0xFF0F465E,
        waterMidHex = 0xFF072337,
        waterDeepHex = 0xFF010A14,
        foamAlpha = 0.58f,
        ambientLight = 0.25f,
    ),
}

enum class SandboxTool(
    val titleRu: String,
    val hintRu: String,
) {
    STEER("Штурвал", "Панорамируй море, управляй ходом и балластом"),
    WAVE("Волна", "Проведи пальцем по воде, чтобы поднять волну"),
    DROP_CRATE("Груз", "Нажми над водой, чтобы сбросить плавучий ящик"),
    DROP_ICE("Лёд", "Сбрось льдину с реалистичной осадкой 90%"),
    DROP_BUOY("Буй", "Установи светящийся сигнальный буй"),
    DROP_MINE("Мина", "Сбрось морскую мину для проверки пробоин"),
    BREACH("Пробоина", "Нажми по корпусу корабля для затопления отсека"),
    VORTEX("Гейзер", "Удерживай на воде, чтобы поднять мощный водяной столб"),
    REPAIR("Ремонт", "Нажми по кораблю, чтобы заварить пробоины и откачать воду"),
}

enum class WorldZone(
    val titleRu: String,
    val subtitleRu: String,
    val targetX: Float,
) {
    LIGHTHOUSE("Мыс Маяка", "Скалы, пирс и вращающийся луч", -470f),
    OPEN_SEA("Глубокое море", "Просторная акватория для штормов", -90f),
    BUOY_CHANNEL("Буйковый фарватер", "Навигационные буи и зыбь", 115f),
    RIG("Буровая платформа", "Стальные опоры посреди волн", 325f),
    ICE_STRAIT("Ледяной пролив", "Дрейфующие айсберги и холод", 515f),
}

enum class ObjectKind(
    val densityRatio: Float, // relative to seawater (1.0)
    val widthM: Float,
    val heightM: Float,
    val mass: Float,
) {
    CRATE(densityRatio = 0.56f, widthM = 3.2f, heightM = 2.6f, mass = 8f),
    ICE(densityRatio = 0.88f, widthM = 8.4f, heightM = 5.4f, mass = 42f),
    BUOY(densityRatio = 0.34f, widthM = 2.1f, heightM = 4.2f, mass = 4.5f),
    MINE(densityRatio = 0.92f, widthM = 2.8f, heightM = 2.8f, mass = 12f),
}

data class SeaObject(
    val id: Int,
    val kind: ObjectKind,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var angle: Float = 0f,
    var omega: Float = 0f,
    var widthM: Float = kind.widthM,
    var heightM: Float = kind.heightM,
    var submergedRatio: Float = 0f,
    var pulsePhase: Float = 0f,
    var anchorX: Float? = null,
    var chainLength: Float = 0f,
    var armed: Boolean = true,
)

data class ShipState(
    val id: Int,
    val shipClass: ShipClass,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var angle: Float = 0f, // radians, CCW positive (+ tilts bow up when facing right)
    var omega: Float = 0f,
    var facing: Float = 1f, // +1 right, -1 left
    var throttle: Float = 0f, // -1f .. +1f
    var ballast: Float = 0f, // 0f surfaced .. 1f submerged (for submarine)
    var health: Float = 1f, // 0..1 hull integrity
    val compartmentFlood: FloatArray = FloatArray(5), // 0..1 per longitudinal compartment
    val compartmentBreach: FloatArray = FloatArray(5), // 0..1 hole size per compartment
    var submergedFraction: Float = 0.35f,
    var bowSubmerged: Float = 0f,
    var sternSubmerged: Float = 0f,
    var lastSlamEnergy: Float = 0f,
    var isGrounded: Boolean = false,
    var isSunk: Boolean = false,
    var sonarTimer: Float = 0f,
    var wakeTimer: Float = 0f,
) {
    val totalFlood: Float
        get() = compartmentFlood.sum() / compartmentFlood.size.toFloat()

    val hasBreach: Boolean
        get() = compartmentBreach.any { it > 0.01f }
}

data class SonarRing(
    var x: Float,
    var y: Float,
    var radius: Float,
    var maxRadius: Float,
    var alpha: Float,
)

data class WeatherState(
    val preset: WeatherPreset = WeatherPreset.BREEZE,
    val waveScale: Float = 1.0f, // 0.1..2.0 multiplier
    val windScale: Float = 1.0f, // 0.0..2.0 multiplier
    val choppinessScale: Float = 1.0f,
    val timeOfDayOverride: Float? = null,
    val rainEnabled: Boolean = true,
) {
    val effectiveWaveAmp: Float get() = (preset.waveAmplitude * waveScale).coerceIn(0.15f, 8.5f)
    val effectiveWind: Float get() = (preset.windSpeed * windScale).coerceIn(0f, 45f)
    val effectiveChop: Float get() = (preset.choppiness * choppinessScale).coerceIn(0.1f, 1.15f)
    val effectiveRain: Float get() = if (rainEnabled) preset.rainIntensity else 0f
}

data class HudTelemetry(
    val activeShipId: Int = 1,
    val activeShipClass: ShipClass = ShipClass.CARGO,
    val shipCount: Int = 1,
    val objectCount: Int = 0,
    val speedKnots: Float = 0f,
    val pitchDegrees: Float = 0f,
    val waveHeightM: Float = 0f,
    val depthM: Float = 45f,
    val hullPct: Int = 100,
    val floodPct: Int = 0,
    val throttle: Float = 0f,
    val ballast: Float = 0f,
    val facingRight: Boolean = true,
    val isSunk: Boolean = false,
    val hasBreach: Boolean = false,
    val zoneName: String = "Глубокое море",
    val cameraFollow: Boolean = true,
    val paused: Boolean = false,
    val isSubmarine: Boolean = false,
)

data class SeaWorldConfig(
    val worldMinX: Float = -640f,
    val worldMaxX: Float = 640f,
    val gravity: Float = 9.81f,
    val waterDensity: Float = 1.025f, // seawater t/m^3
)

sealed interface GameScreenState {
    data object Welcome : GameScreenState
    data object Playing : GameScreenState
}

enum class ActiveSheet {
    NONE,
    SHIPS,
    WEATHER,
    WORLD,
}
