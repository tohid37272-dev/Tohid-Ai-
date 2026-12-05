package com.example.data.remote

data class GeminiModelOption(
    val id: String,
    val displayName: String,
    val description: String,
    val badge: String
)

val supportedGeminiModels: List<GeminiModelOption> = listOf(
    GeminiModelOption(
        id = "gemini-2.5-flash",
        displayName = "Gemini 2.5 Flash",
        description = "Fast & balanced for natural Bengali and English chat",
        badge = "Recommended"
    ),
    GeminiModelOption(
        id = "gemini-2.5-pro",
        displayName = "Gemini 2.5 Pro",
        description = "Deep reasoning, coding & complex explanations",
        badge = "Pro"
    ),
    GeminiModelOption(
        id = "gemini-2.5-flash-lite",
        displayName = "Gemini 2.5 Flash-Lite",
        description = "Ultra-fast responses for lightweight questions",
        badge = "Fast"
    ),
    GeminiModelOption(
        id = "gemini-2.0-flash",
        displayName = "Gemini 2.0 Flash",
        description = "Stable general-purpose Gemini model",
        badge = "Classic"
    )
)

data class GeminiTurn(
    val role: String, // "user" or "model"
    val text: String
)

sealed interface GeminiStreamEvent {
    data class Delta(val text: String) : GeminiStreamEvent
    data class Completed(val fullText: String) : GeminiStreamEvent
}

sealed class GeminiException(val userMessageBn: String, cause: Throwable? = null) :
    Exception(userMessageBn, cause) {

    class MissingApiKey : GeminiException(
        "Gemini API Key সেট করা নেই। অনুগ্রহ করে Settings-এ গিয়ে আপনার API Key সেভ করুন।"
    )

    class InvalidApiKey(cause: Throwable? = null) : GeminiException(
        "আপনার Gemini API Key-টি সঠিক নয় বা অনুমোদিত নয়। দয়া করে Settings থেকে সঠিক কী যাচাই করুন।",
        cause
    )

    class NoInternet(cause: Throwable? = null) : GeminiException(
        "ইন্টারনেট সংযোগ পাওয়া যাচ্ছে না। Wi-Fi বা মোবাইল ডেটা চালু করে আবার চেষ্টা করুন।",
        cause
    )

    class QuotaExceeded(cause: Throwable? = null) : GeminiException(
        "API ব্যবহারের সীমা (Quota) অতিক্রম হয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।",
        cause
    )

    class Timeout(cause: Throwable? = null) : GeminiException(
        "সার্ভার থেকে উত্তর আসতে বেশি সময় লাগছে (Timeout)। অনুগ্রহ করে আবার চেষ্টা করুন।",
        cause
    )

    class UnsupportedModel(cause: Throwable? = null) : GeminiException(
        "নির্বাচিত Gemini মডেলটি সমর্থিত নয় বা বর্তমানে উপলব্ধ নয়। Settings থেকে অন্য মডেল বেছে নিন।",
        cause
    )

    class ServerError(cause: Throwable? = null) : GeminiException(
        "Gemini সার্ভারে সাময়িক ত্রুটি হয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।",
        cause
    )

    class MalformedResponse(cause: Throwable? = null) : GeminiException(
        "সার্ভার থেকে অপ্রত্যাশিত বা অসম্পূর্ণ উত্তর এসেছে। দয়া করে আবার চেষ্টা করুন।",
        cause
    )

    class EmptyMessage : GeminiException(
        "খালি বার্তা পাঠানো যাবে না। অনুগ্রহ করে কিছু লিখুন।"
    )
}
