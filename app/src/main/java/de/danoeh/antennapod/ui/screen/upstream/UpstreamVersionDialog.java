package de.danoeh.antennapod.ui.screen.upstream;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import de.danoeh.antennapod.BuildConfig;
import de.danoeh.antennapod.R;

public class UpstreamVersionDialog {

    public static void show(Activity activity, UpstreamVersionChecker.Release release, boolean newer) {
        String installed = BuildConfig.VERSION_NAME;
        String title = activity.getString(newer ? R.string.upstream_version_available
                : R.string.upstream_version_latest, release.version);
        String changes = toPlainText(release.changes);
        if (changes.isEmpty()) {
            changes = activity.getString(R.string.upstream_version_no_changes);
        }
        String message = activity.getString(R.string.upstream_version_installed, installed) + "\n\n" + changes;
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(R.string.upstream_version_copy_prompt, null)
                .setNegativeButton(R.string.upstream_version_skip,
                        (d, which) -> UpstreamVersionChecker.skip(activity, release.version))
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String prompt = activity.getString(R.string.upstream_version_prompt, release.version, installed);
            ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newPlainText("AntennaPod", prompt));
            Toast.makeText(activity, R.string.upstream_version_prompt_copied, Toast.LENGTH_SHORT).show();
        });
    }

    static String toPlainText(String markdown) {
        String text = markdown.replace("\r", "");
        text = text.replaceAll("(?s)<!--.*?-->", "");
        text = text.replaceAll("!?\\[([^\\]]*)\\]\\([^)]*\\)", "$1");
        text = text.replaceAll("(?m)^\\s{0,3}#+\\s*", "");
        text = text.replaceAll("(?m)^(\\s*)[-*+]\\s+", "$1• ");
        text = text.replaceAll("\\*\\*|__|`", "");
        text = text.replaceAll("\n{3,}", "\n\n");
        return text.trim();
    }
}
