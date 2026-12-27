package com.northfield.stoichlab

import android.app.Application
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.google.firebase.FirebaseApp

class StoichLabApp : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }
        publishDynamicShortcuts()
    }

    private fun publishDynamicShortcuts() {
        runCatching {
            val shortcuts = listOf(
                ShortcutInfoCompat.Builder(this, "dynamic_molar_mass")
                    .setShortLabel(getString(R.string.shortcut_molar_short))
                    .setLongLabel(getString(R.string.shortcut_molar_long))
                    .setIcon(IconCompat.createWithResource(this, R.drawable.ic_shortcut_molar))
                    .setIntent(
                        Intent(this, MainActivity::class.java).apply {
                            action = ACTION_MOLAR_MASS
                        },
                    )
                    .build(),
                ShortcutInfoCompat.Builder(this, "dynamic_limiting_reagent")
                    .setShortLabel(getString(R.string.shortcut_limiting_short))
                    .setLongLabel(getString(R.string.shortcut_limiting_long))
                    .setIcon(IconCompat.createWithResource(this, R.drawable.ic_shortcut_limiting))
                    .setIntent(
                        Intent(this, MainActivity::class.java).apply {
                            action = ACTION_LIMITING_REAGENT
                        },
                    )
                    .build(),
                ShortcutInfoCompat.Builder(this, "dynamic_orbital_lab")
                    .setShortLabel(getString(R.string.shortcut_orbital_short))
                    .setLongLabel(getString(R.string.shortcut_orbital_long))
                    .setIcon(IconCompat.createWithResource(this, R.drawable.ic_shortcut_orbital))
                    .setIntent(
                        Intent(this, MainActivity::class.java).apply {
                            action = ACTION_ORBITAL_LAB
                        },
                    )
                    .build(),
            )
            ShortcutManagerCompat.setDynamicShortcuts(this, shortcuts)
        }
    }

    companion object {
        const val ACTION_MOLAR_MASS = "com.northfield.stoichlab.SHORTCUT_MOLAR_MASS"
        const val ACTION_LIMITING_REAGENT = "com.northfield.stoichlab.SHORTCUT_LIMITING_REAGENT"
        const val ACTION_ORBITAL_LAB = "com.northfield.stoichlab.SHORTCUT_ORBITAL_LAB"
        const val ACTION_TITRATION = "com.northfield.stoichlab.SHORTCUT_TITRATION"
    }
}
