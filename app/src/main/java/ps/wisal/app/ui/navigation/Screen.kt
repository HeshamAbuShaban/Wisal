package ps.wisal.app.ui.navigation

sealed interface Screen {
    val key: String

    data object Auth : Screen {
        override val key: String = "auth"
    }

    data object Home : Screen {
        override val key: String = "home"
    }

    data object Map : Screen {
        override val key: String = "map"
    }

    data object Favorites : Screen {
        override val key: String = "favorites"
    }

    data object Profile : Screen {
        override val key: String = "profile"
    }

    data object Contribute : Screen {
        override val key: String = "contribute"
    }

    data object About : Screen {
        override val key: String = "about"
    }

    data class Detail(val placeId: String) : Screen {
        override val key: String = "detail/$placeId"
    }
}

enum class MainTab(val label: String) {
    HOME("الرئيسية"),
    MAP("الخريطة"),
    FAVORITES("المفضلة"),
    PROFILE("حسابي"),
}

fun Screen.tab(): MainTab? = when (this) {
    Screen.Home -> MainTab.HOME
    Screen.Map -> MainTab.MAP
    Screen.Favorites -> MainTab.FAVORITES
    Screen.Profile -> MainTab.PROFILE
    else -> null
}

val Screen.isTab: Boolean
    get() = tab() != null
