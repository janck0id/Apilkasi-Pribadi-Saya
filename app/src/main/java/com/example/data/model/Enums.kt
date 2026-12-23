package com.example.data.model

enum class TransactionType(val label: String) {
    INCOME("Pemasukan"),
    EXPENSE("Pengeluaran")
}

enum class TransactionCategory(val label: String) {
    MAKAN("Makan"),
    TRANSPORT("Transport"),
    BELANJA("Belanja"),
    TAGIHAN("Tagihan"),
    KESEHATAN("Kesehatan"),
    HIBURAN("Hiburan"),
    LAINNYA("Lainnya");

    companion object {
        fun fromStored(value: String): TransactionCategory {
            return entries.firstOrNull { it.name == value || it.label.equals(value, ignoreCase = true) }
                ?: LAINNYA
        }
    }
}

enum class RepeatMode(val label: String) {
    ONCE("Sekali"),
    DAILY("Setiap hari")
}

enum class TaskPriority(val label: String, val sortOrder: Int) {
    HIGH("Tinggi", 0),
    MEDIUM("Sedang", 1),
    LOW("Rendah", 2)
}

enum class ThemeMode(val label: String) {
    SYSTEM("Ikuti sistem"),
    LIGHT("Terang"),
    DARK("Gelap")
}

enum class MainTab(val label: String) {
    TODAY("Hari ini"),
    MONEY("Uang"),
    SCHEDULE("Jadwal"),
    TASK("Tugas"),
    ASSISTANT("Asisten")
}

enum class MoneySection(val label: String) {
    SUMMARY("Ringkasan"),
    BILLS("Tagihan"),
    SAVINGS("Tabungan")
}

enum class ScheduleSection(val label: String) {
    EVENTS("Kegiatan"),
    ALARMS("Alarm"),
    ADZAN("Adzan")
}

enum class PrayerName(val label: String) {
    SUBUH("Subuh"),
    DZUHUR("Dzuhur"),
    ASHAR("Ashar"),
    MAGHRIB("Maghrib"),
    ISYA("Isya")
}

enum class PrayerAlertMode(val label: String) {
    ADHAN("Adzan"),
    NOTIFICATION("Notifikasi"),
    OFF("Mati");

    companion object {
        fun fromStored(value: String?): PrayerAlertMode {
            return entries.firstOrNull { it.name == value } ?: NOTIFICATION
        }
    }
}

