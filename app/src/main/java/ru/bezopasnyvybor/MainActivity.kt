package ru.bezopasnyvybor

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ru.bezopasnyvybor.ui.AppRoot
import ru.bezopasnyvybor.ui.SafeChoiceTheme

class MainActivity : ComponentActivity() {
    /** Интерфейс всегда на русском (в том числе системные подписи Compose/Material). */
    override fun attachBaseContext(newBase: Context) {
        val ru = Locale("ru", "RU")
        Locale.setDefault(ru)
        val cfg = Configuration(newBase.resources.configuration).apply { setLocale(ru) }
        super.attachBaseContext(newBase.createConfigurationContext(cfg))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SafeChoiceTheme { AppRoot() } }
    }
}
