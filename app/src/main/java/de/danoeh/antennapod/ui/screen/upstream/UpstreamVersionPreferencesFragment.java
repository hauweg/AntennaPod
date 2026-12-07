package de.danoeh.antennapod.ui.screen.upstream;

import android.os.Bundle;

import de.danoeh.antennapod.R;
import de.danoeh.antennapod.ui.preferences.screen.AnimatedPreferenceFragment;
import de.danoeh.antennapod.ui.screen.preferences.PreferenceActivity;

public class UpstreamVersionPreferencesFragment extends AnimatedPreferenceFragment {
    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        addPreferencesFromResource(R.xml.preferences_upstream_version);
        findPreference(UpstreamVersionChecker.PREF_CHECK_NOW).setOnPreferenceClickListener(preference -> {
            UpstreamVersionChecker.checkNow(requireActivity());
            return true;
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        ((PreferenceActivity) getActivity()).getSupportActionBar().setTitle(R.string.pref_upstream_version_screen_title);
    }
}
