package de.danoeh.antennapod.ui.screen.upstream;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import android.widget.Toast;
import androidx.fragment.app.FragmentActivity;
import androidx.preference.PreferenceManager;

import org.json.JSONObject;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import de.danoeh.antennapod.BuildConfig;
import de.danoeh.antennapod.R;
import de.danoeh.antennapod.net.common.AntennapodHttpClient;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.schedulers.Schedulers;
import okhttp3.Request;
import okhttp3.Response;

public class UpstreamVersionChecker {
    public static final String PREF_ENABLED = "prefUpstreamVersionCheck";
    public static final String PREF_CHECK_NOW = "prefUpstreamVersionCheckNow";
    private static final String TAG = "UpstreamVersion";
    private static final String PREFS_NAME = "UpstreamVersionPrefs";
    private static final String KEY_LAST_CHECK = "lastCheck";
    private static final String KEY_SKIPPED_VERSION = "skippedVersion";
    private static final String LATEST_RELEASE_URL =
            "https://api.github.com/repos/AntennaPod/AntennaPod/releases/latest";
    private static final long CHECK_INTERVAL = TimeUnit.DAYS.toMillis(1);
    private static final Pattern VERSION_PATTERN = Pattern.compile("\\d+(\\.\\d+)*");

    private static Disposable disposable;

    public static class Release {
        public final String version;
        public final String changes;

        Release(String version, String changes) {
            this.version = version;
            this.changes = changes;
        }
    }

    public static void checkIfDue(FragmentActivity activity) {
        if (!PreferenceManager.getDefaultSharedPreferences(activity).getBoolean(PREF_ENABLED, true)) {
            return;
        }
        long lastCheck = getPrefs(activity).getLong(KEY_LAST_CHECK, 0);
        if (Math.abs(System.currentTimeMillis() - lastCheck) < CHECK_INTERVAL) {
            return;
        }
        check(activity, false);
    }

    public static void checkNow(FragmentActivity activity) {
        check(activity, true);
    }

    static void skip(Context context, String version) {
        getPrefs(context).edit().putString(KEY_SKIPPED_VERSION, version).apply();
    }

    private static void check(FragmentActivity activity, boolean manual) {
        if (disposable != null) {
            disposable.dispose();
        }
        Context context = activity.getApplicationContext();
        disposable = Single.fromCallable(UpstreamVersionChecker::fetchLatestRelease)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(release -> {
                    SharedPreferences prefs = getPrefs(context);
                    prefs.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply();
                    boolean newer = isNewer(release.version, BuildConfig.VERSION_NAME);
                    boolean skipped = release.version.equals(prefs.getString(KEY_SKIPPED_VERSION, null));
                    if (activity.isFinishing() || activity.isDestroyed()) {
                        return;
                    }
                    if (manual || (newer && !skipped)) {
                        UpstreamVersionDialog.show(activity, release, newer);
                    }
                }, error -> {
                    Log.e(TAG, Log.getStackTraceString(error));
                    if (manual) {
                        Toast.makeText(context, R.string.upstream_version_check_failed, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private static Release fetchLatestRelease() throws Exception {
        Request request = new Request.Builder()
                .url(LATEST_RELEASE_URL)
                .header("Accept", "application/vnd.github+json")
                .build();
        try (Response response = AntennapodHttpClient.getHttpClient().newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code());
            }
            JSONObject json = new JSONObject(response.body().string());
            String version = json.getString("tag_name").replaceFirst("^[vV]", "");
            String changes = json.isNull("body") ? "" : json.optString("body", "");
            return new Release(version, changes);
        }
    }

    static boolean isNewer(String candidate, String installed) {
        int[] a = parseVersion(candidate);
        int[] b = parseVersion(installed);
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int partA = i < a.length ? a[i] : 0;
            int partB = i < b.length ? b[i] : 0;
            if (partA != partB) {
                return partA > partB;
            }
        }
        return false;
    }

    private static int[] parseVersion(String version) {
        Matcher matcher = VERSION_PATTERN.matcher(version);
        if (!matcher.find()) {
            return new int[0];
        }
        String[] parts = matcher.group().split("\\.");
        int[] result = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                result[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException e) {
                result[i] = 0;
            }
        }
        return result;
    }

    private static SharedPreferences getPrefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
