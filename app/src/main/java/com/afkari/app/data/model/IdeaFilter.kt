package com.afkari.app.data.model

enum class IdeaFilter(val label: String) {
    ALL("كل الأفكار"),
    OVERDUE("القديمة للمراجعة"),
    WITH_AUDIO("تسجيلات صوتية"),
    WITH_IMAGES("صور"),
    WITH_FILES("ملفات")
}

enum class IdeaSortOrder(val label: String) {
    NEWEST("الأحدث تعديلاً"),
    OLDEST("الأقدم تعديلاً"),
    TITLE("حسب الاسم")
}
