package net.akiwave.akarifetch.ui.more.settings.gallery

import androidx.preference.Preference
import net.akiwave.akarifetch.ui.more.settings.SettingHost
import net.akiwave.akarifetch.ui.more.settings.SettingModule
import net.akiwave.akarifetch.ui.more.settings.folder.FolderSettingsModule

object GallerySettingsModule : SettingModule {
    override fun bindLogic(pref: Preference, host: SettingHost) {
        when (pref.key) {
            // same folder picker as the other download folders
            "gallery_path" -> FolderSettingsModule.bindLogic(pref, host)
        }
    }
}
