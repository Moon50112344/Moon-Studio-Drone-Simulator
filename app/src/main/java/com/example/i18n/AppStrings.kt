package com.example.i18n

import com.example.model.EnvironmentType
import com.example.model.FailureType
import com.example.model.FlightMode
import com.example.model.GraphicsPreset
import com.example.model.TimeOfDayPreset
import com.example.model.UiLanguage
import com.example.model.WeatherPreset

data class AppStrings(
    val productSubtitle: String,
    val madeByMoonStudio: String,
    val loadingShaders: String,
    val loadingDatabase: String,
    val loadingWorld: String,
    val loadingAudio: String,
    val ready: String,
    val startNewFlight: String,
    val continueFlight: String,
    val freeFlight: String,
    val scenarioStudio: String,
    val droneCollection: String,
    val flightHistory: String,
    val mediaGallery: String,
    val tutorial: String,
    val settings: String,
    val aboutMoonStudio: String,
    val recentEnvironments: String,
    val savedScenarios: String,
    val activeAircraft: String,
    val launchFlight: String,
    val takeoff: String,
    val land: String,
    val hover: String,
    val rth: String,
    val pause: String,
    val resume: String,
    val utilityCenter: String,
    val altitude: String,
    val speed: String,
    val distance: String,
    val heading: String,
    val battery: String,
    val satellites: String,
    val cleanRecordingBadge: String,
    val overlayRecordingBadge: String,
    val severeWeatherWarning: String,
    val disclaimerSimulation: String,
    val catFlight: String,
    val catCamera: String,
    val catBattery: String,
    val catFailures: String,
    val catEnvironment: String,
    val catDrone: String,
    val catMap: String,
    val catMedia: String,
    val catSystem: String,
    val retryLoadLogo: String,
    val logoUnavailable: String,
    val back: String,
    val save: String,
    val delete: String,
    val duplicate: String,
    val edit: String,
    val create: String,
    val replay: String,
    val clearAllData: String,
    val languageLabel: String
)

object Localization {
    private val en = AppStrings(
        productSubtitle = "Drone Simulator",
        madeByMoonStudio = "Made by Moon Studio",
        loadingShaders = "Compiling PBR Shaders & Sky Dome...",
        loadingDatabase = "Hydrating Scenarios & Flight Logs...",
        loadingWorld = "Streaming 3D Environment Geometry...",
        loadingAudio = "Initializing Spatial Rotor Audio...",
        ready = "Simulation Systems Ready",
        startNewFlight = "Start New Flight",
        continueFlight = "Continue Flight",
        freeFlight = "Free Flight",
        scenarioStudio = "Scenario Studio",
        droneCollection = "Drone Collection",
        flightHistory = "Flight History",
        mediaGallery = "Media Gallery",
        tutorial = "Tutorial",
        settings = "Settings",
        aboutMoonStudio = "About Moon Studio",
        recentEnvironments = "Recently Used Environments",
        savedScenarios = "Saved Scenarios",
        activeAircraft = "Active Virtual Aircraft",
        launchFlight = "Launch Simulation",
        takeoff = "Take Off",
        land = "Land",
        hover = "Hover",
        rth = "RTH",
        pause = "Pause",
        resume = "Resume",
        utilityCenter = "Utility Center",
        altitude = "ALT",
        speed = "SPD",
        distance = "DIST",
        heading = "HDG",
        battery = "BAT",
        satellites = "GPS",
        cleanRecordingBadge = "CLEAN CAM REC",
        overlayRecordingBadge = "HUD CAM REC",
        severeWeatherWarning = "SIMULATION HAZARD: Severe weather preset active. Unsafe for real-world flight.",
        disclaimerSimulation = "Independent flight simulator software. Does not connect to or control real aircraft.",
        catFlight = "FLIGHT",
        catCamera = "CAMERA",
        catBattery = "BATTERY",
        catFailures = "FAILURES",
        catEnvironment = "ENVIRONMENT",
        catDrone = "DRONE",
        catMap = "MAP",
        catMedia = "MEDIA",
        catSystem = "SYSTEM",
        retryLoadLogo = "Retry Logo",
        logoUnavailable = "Moon Studio Logo",
        back = "Back",
        save = "Save",
        delete = "Delete",
        duplicate = "Duplicate",
        edit = "Edit",
        create = "Create Scenario",
        replay = "Replay 3D",
        clearAllData = "Clear Simulation Data & Media",
        languageLabel = "Language"
    )

    private val vi = AppStrings(
        productSubtitle = "Drone Simulator",
        madeByMoonStudio = "Made by Moon Studio",
        loadingShaders = "Đang biên dịch Shader PBR & Bầu trời...",
        loadingDatabase = "Đang tải Kịch bản & Nhật ký bay...",
        loadingWorld = "Đang dựng môi trường 3D thời gian thực...",
        loadingAudio = "Đang khởi tạo Âm thanh không gian...",
        ready = "Hệ thống mô phỏng đã sẵn sàng",
        startNewFlight = "Bắt đầu chuyến bay mới",
        continueFlight = "Tiếp tục chuyến bay",
        freeFlight = "Bay tự do",
        scenarioStudio = "Scenario Studio",
        droneCollection = "Bộ sưu tập Drone",
        flightHistory = "Lịch sử bay",
        mediaGallery = "Thư viện Media",
        tutorial = "Hướng dẫn bay",
        settings = "Cài đặt",
        aboutMoonStudio = "Về Moon Studio",
        recentEnvironments = "Môi trường gần đây",
        savedScenarios = "Kịch bản đã lưu",
        activeAircraft = "Máy bay ảo đang chọn",
        launchFlight = "Khởi chạy mô phỏng",
        takeoff = "Cất cánh",
        land = "Hạ cánh",
        hover = "Giữ vị trí",
        rth = "Quay về Home",
        pause = "Tạm dừng",
        resume = "Tiếp tục",
        utilityCenter = "Trung tâm tiện ích",
        altitude = "ĐỘ CAO",
        speed = "TỐC ĐỘ",
        distance = "K/CÁCH",
        heading = "HƯỚNG",
        battery = "PIN",
        satellites = "GPS",
        cleanRecordingBadge = "QUAY SẠCH (CLEAN)",
        overlayRecordingBadge = "QUAY KÈM HUD",
        severeWeatherWarning = "CẢNH BÁO MÔ PHỎNG: Thời tiết khắc nghiệt, không an toàn cho bay thực tế.",
        disclaimerSimulation = "Phần mềm mô phỏng độc lập. Không kết nối hay điều khiển thiết bị bay thật.",
        catFlight = "BAY",
        catCamera = "CAMERA",
        catBattery = "PIN",
        catFailures = "SỰ CỐ",
        catEnvironment = "MÔI TRƯỜNG",
        catDrone = "DRONE",
        catMap = "BẢN ĐỒ",
        catMedia = "MEDIA",
        catSystem = "HỆ THỐNG",
        retryLoadLogo = "Tải lại Logo",
        logoUnavailable = "Logo Moon Studio",
        back = "Quay lại",
        save = "Lưu",
        delete = "Xóa",
        duplicate = "Nhân bản",
        edit = "Sửa",
        create = "Tạo kịch bản",
        replay = "Phát lại 3D",
        clearAllData = "Xóa toàn bộ dữ liệu & Media",
        languageLabel = "Ngôn ngữ"
    )

    fun strings(lang: UiLanguage): AppStrings = if (lang == UiLanguage.VIETNAMESE) vi else en

    fun environmentName(env: EnvironmentType, lang: UiLanguage): String = when (env) {
        EnvironmentType.MODERN_CITY -> if (lang == UiLanguage.VIETNAMESE) "Thành phố hiện đại" else "Modern City"
        EnvironmentType.RESIDENTIAL -> if (lang == UiLanguage.VIETNAMESE) "Khu dân cư" else "Residential Neighborhood"
        EnvironmentType.HIGHWAY -> if (lang == UiLanguage.VIETNAMESE) "Đường cao tốc" else "Highway"
        EnvironmentType.URBAN_INTERSECTION -> if (lang == UiLanguage.VIETNAMESE) "Ngã tư đô thị" else "Urban Intersection"
        EnvironmentType.COASTAL -> if (lang == UiLanguage.VIETNAMESE) "Vùng ven biển" else "Coastal Environment"
        EnvironmentType.BEACH -> if (lang == UiLanguage.VIETNAMESE) "Bãi biển" else "Beach"
        EnvironmentType.MOUNTAIN -> if (lang == UiLanguage.VIETNAMESE) "Núi cao" else "Mountain"
        EnvironmentType.FOREST -> if (lang == UiLanguage.VIETNAMESE) "Rừng rậm" else "Forest"
        EnvironmentType.COUNTRYSIDE -> if (lang == UiLanguage.VIETNAMESE) "Vùng nông thôn" else "Countryside"
        EnvironmentType.INDUSTRIAL -> if (lang == UiLanguage.VIETNAMESE) "Khu công nghiệp" else "Industrial Area"
        EnvironmentType.RIVERSIDE -> if (lang == UiLanguage.VIETNAMESE) "Ven sông" else "Riverside"
        EnvironmentType.LARGE_PARK -> if (lang == UiLanguage.VIETNAMESE) "Công viên lớn" else "Large Park"
        EnvironmentType.AIRPORT -> if (lang == UiLanguage.VIETNAMESE) "Sân bay giả lập" else "Airport-Inspired Zone"
        EnvironmentType.CUSTOM -> if (lang == UiLanguage.VIETNAMESE) "Môi trường tùy chỉnh" else "Custom Environment"
    }

    fun weatherName(w: WeatherPreset, lang: UiLanguage): String = when (w) {
        WeatherPreset.CLEAR -> if (lang == UiLanguage.VIETNAMESE) "Trời quang" else "Clear"
        WeatherPreset.PARTLY_CLOUDY -> if (lang == UiLanguage.VIETNAMESE) "Ít mây" else "Partly Cloudy"
        WeatherPreset.CLOUDY -> if (lang == UiLanguage.VIETNAMESE) "Nhiều mây" else "Cloudy"
        WeatherPreset.LIGHT_RAIN -> if (lang == UiLanguage.VIETNAMESE) "Mưa nhẹ" else "Light Rain"
        WeatherPreset.HEAVY_RAIN -> if (lang == UiLanguage.VIETNAMESE) "Mưa lớn" else "Heavy Rain"
        WeatherPreset.FOG -> if (lang == UiLanguage.VIETNAMESE) "Sương mù" else "Fog"
        WeatherPreset.WINDY -> if (lang == UiLanguage.VIETNAMESE) "Gió mạnh" else "Windy"
        WeatherPreset.STORM -> if (lang == UiLanguage.VIETNAMESE) "Mô phỏng bão" else "Storm Simulation"
    }

    fun timePresetName(t: TimeOfDayPreset, lang: UiLanguage): String = when (t) {
        TimeOfDayPreset.SUNRISE -> if (lang == UiLanguage.VIETNAMESE) "Bình minh" else "Sunrise"
        TimeOfDayPreset.MORNING -> if (lang == UiLanguage.VIETNAMESE) "Buổi sáng" else "Morning"
        TimeOfDayPreset.NOON -> if (lang == UiLanguage.VIETNAMESE) "Buổi trưa" else "Noon"
        TimeOfDayPreset.AFTERNOON -> if (lang == UiLanguage.VIETNAMESE) "Buổi chiều" else "Afternoon"
        TimeOfDayPreset.GOLDEN_HOUR -> if (lang == UiLanguage.VIETNAMESE) "Giờ vàng" else "Golden Hour"
        TimeOfDayPreset.SUNSET -> if (lang == UiLanguage.VIETNAMESE) "Hoàng hôn" else "Sunset"
        TimeOfDayPreset.DUSK -> if (lang == UiLanguage.VIETNAMESE) "Chạng vạng" else "Dusk"
        TimeOfDayPreset.EVENING -> if (lang == UiLanguage.VIETNAMESE) "Buổi tối" else "Evening"
        TimeOfDayPreset.NIGHT -> if (lang == UiLanguage.VIETNAMESE) "Ban đêm" else "Night"
        TimeOfDayPreset.MIDNIGHT -> if (lang == UiLanguage.VIETNAMESE) "Nửa đêm" else "Midnight"
    }

    fun flightModeName(m: FlightMode, lang: UiLanguage): String = when (m) {
        FlightMode.NORMAL -> if (lang == UiLanguage.VIETNAMESE) "Bình thường" else "Normal"
        FlightMode.CINEMATIC -> if (lang == UiLanguage.VIETNAMESE) "Điện ảnh" else "Cinematic"
        FlightMode.SPORT -> if (lang == UiLanguage.VIETNAMESE) "Thể thao" else "Sport"
        FlightMode.TRIPOD -> if (lang == UiLanguage.VIETNAMESE) "Chân máy" else "Tripod"
        FlightMode.FREE_FLIGHT -> if (lang == UiLanguage.VIETNAMESE) "Bay tự do" else "Free Flight"
        FlightMode.MANUAL -> if (lang == UiLanguage.VIETNAMESE) "Thủ công (Acro)" else "Manual"
    }

    fun failureName(f: FailureType, lang: UiLanguage): String = when (f) {
        FailureType.GPS_UNAVAILABLE -> if (lang == UiLanguage.VIETNAMESE) "Mất tín hiệu GPS" else "GPS Unavailable"
        FailureType.WEAK_GPS -> if (lang == UiLanguage.VIETNAMESE) "Tín hiệu GPS yếu" else "Weak GPS Signal"
        FailureType.COMPASS_WARNING -> if (lang == UiLanguage.VIETNAMESE) "Cảnh báo la bàn" else "Compass Warning"
        FailureType.IMU_WARNING -> if (lang == UiLanguage.VIETNAMESE) "Cảnh báo IMU" else "IMU Warning"
        FailureType.GIMBAL_MALFUNCTION -> if (lang == UiLanguage.VIETNAMESE) "Lỗi Gimbal" else "Gimbal Malfunction"
        FailureType.CAMERA_MALFUNCTION -> if (lang == UiLanguage.VIETNAMESE) "Lỗi Camera" else "Camera Malfunction"
        FailureType.MOTOR_WARNING -> if (lang == UiLanguage.VIETNAMESE) "Cảnh báo động cơ" else "Motor Warning"
        FailureType.BATTERY_COMM_ERROR -> if (lang == UiLanguage.VIETNAMESE) "Lỗi giao tiếp Pin" else "Battery Comm Error"
        FailureType.BATTERY_TEMP_WARNING -> if (lang == UiLanguage.VIETNAMESE) "Cảnh báo nhiệt độ Pin" else "Battery Temp Warning"
        FailureType.RC_SIGNAL_INTERRUPTION -> if (lang == UiLanguage.VIETNAMESE) "Gián đoạn tín hiệu RC" else "RC Signal Interruption"
        FailureType.VIDEO_TX_INTERRUPTION -> if (lang == UiLanguage.VIETNAMESE) "Gián đoạn truyền hình ảnh" else "Video TX Interruption"
        FailureType.STORAGE_FULL -> if (lang == UiLanguage.VIETNAMESE) "Bộ nhớ đầy" else "Storage Full"
        FailureType.SENSOR_MALFUNCTION -> if (lang == UiLanguage.VIETNAMESE) "Lỗi cảm biến tránh vật cản" else "Sensor Malfunction"
        FailureType.NAVIGATION_UNAVAILABLE -> if (lang == UiLanguage.VIETNAMESE) "Mất hệ thống dẫn đường" else "Navigation Unavailable"
        FailureType.TELEMETRY_INTERRUPTION -> if (lang == UiLanguage.VIETNAMESE) "Gián đoạn dữ liệu bay" else "Telemetry Interruption"
    }

    fun graphicsPresetName(p: GraphicsPreset): String = when (p) {
        GraphicsPreset.LOW -> "Low"
        GraphicsPreset.MEDIUM -> "Medium"
        GraphicsPreset.HIGH -> "High"
        GraphicsPreset.ULTRA -> "Ultra"
        GraphicsPreset.CINEMATIC -> "Cinematic"
    }
}
