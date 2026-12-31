package net.akiwave.akarifetch.ui.more.settings.updating.gallerydl

import android.os.Bundle
import androidx.navigation.fragment.findNavController
import androidx.preference.Preference
import androidx.preference.PreferenceManager
import net.akiwave.akarifetch.R
import net.akiwave.akarifetch.ui.more.settings.BaseSettingsFragment
import net.akiwave.akarifetch.ui.more.settings.SettingsRegistry
import net.akiwave.akarifetch.util.UiUtil


class GalleryDlUpdateSettingsFragment : BaseSettingsFragment() {
    override val title: Int = R.string.gallerydl

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        val preferenceXMLRes = R.xml.gallerydl_update_preferences
        setPreferencesFromResource(preferenceXMLRes, rootKey)
        SettingsRegistry.bindFragment(this, preferenceXMLRes)

        val preferences = PreferenceManager.getDefaultSharedPreferences(requireContext())
        findPreference<Preference>("reset_preferences")?.setOnPreferenceClickListener {
            UiUtil.showGenericConfirmDialog(requireContext(), getString(R.string.reset), getString(R.string.reset_preferences_in_screen)) {
                resetPreferences(preferences.edit(), preferenceXMLRes)
                requireActivity().recreate()
                findNavController().currentDestination?.id?.apply {
                    findNavController().popBackStack(this,true)
                    findNavController().navigate(this)
                }
            }
            true
        }
    }
}
