package net.akiwave.akarifetch.ui.more.settings.gallery

import android.os.Bundle
import net.akiwave.akarifetch.R
import net.akiwave.akarifetch.ui.more.settings.BaseSettingsFragment
import net.akiwave.akarifetch.ui.more.settings.SettingsRegistry

class GallerySettingsFragment : BaseSettingsFragment() {
    override val title: Int = R.string.gallery

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.gallery_preferences, rootKey)
        SettingsRegistry.bindFragment(this, R.xml.gallery_preferences)
    }
}
