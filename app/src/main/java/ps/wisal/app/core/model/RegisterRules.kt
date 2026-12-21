package ps.wisal.app.core.model

/**
 * Pure validation for account registration. Returns the first Arabic error
 * message, or null when the required fields are filled.
 */
object RegisterRules {
    fun firstError(
        displayName: String,
        email: String,
        phone: String,
        password: String,
    ): String? = when {
        displayName.isBlank() -> "أدخل الاسم الكامل."
        email.isBlank() -> "أدخل البريد الإلكتروني."
        phone.isBlank() -> "أدخل رقم الهاتف."
        password.isBlank() -> "أدخل كلمة المرور."
        else -> null
    }

    /**
     * The confirmation field is optional. When the user fills it, it must
     * match the password.
     */
    fun confirmError(password: String, confirmPassword: String): String? =
        if (confirmPassword.isNotEmpty() && password != confirmPassword) {
            "كلمتا المرور غير متطابقتين."
        } else {
            null
        }
}
