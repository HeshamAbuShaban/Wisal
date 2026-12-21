package ps.wisal.app.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RegisterRulesTest {
    @Test
    fun `valid fields have no error`() {
        assertNull(
            RegisterRules.firstError(
                displayName = "أحمد محمد",
                email = "ahmed@example.com",
                phone = "+970591234567",
                password = "StrongPassword123",
            ),
        )
    }

    @Test
    fun `first blank field reports its Arabic message`() {
        assertEquals(
            "أدخل الاسم الكامل.",
            RegisterRules.firstError(" ", "a@b.com", "123", "pass"),
        )
        assertEquals(
            "أدخل البريد الإلكتروني.",
            RegisterRules.firstError("أحمد", " ", "123", "pass"),
        )
        assertEquals(
            "أدخل رقم الهاتف.",
            RegisterRules.firstError("أحمد", "a@b.com", "", "pass"),
        )
        assertEquals(
            "أدخل كلمة المرور.",
            RegisterRules.firstError("أحمد", "a@b.com", "123", "  "),
        )
    }

    @Test
    fun `optional confirmation must match the password`() {
        assertNull(RegisterRules.confirmError("pass123", ""))
        assertNull(RegisterRules.confirmError("pass123", "pass123"))
        assertEquals(
            "كلمتا المرور غير متطابقتين.",
            RegisterRules.confirmError("pass123", "pass124"),
        )
    }
}
