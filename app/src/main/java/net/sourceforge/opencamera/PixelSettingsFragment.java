package net.sourceforge.opencamera;

import android.app.AlertDialog;
import android.app.Fragment;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.hardware.camera2.CameraExtensionCharacteristics;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.widget.SwitchCompat;

import net.sourceforge.opencamera.cameracontroller.CameraController;
import net.sourceforge.opencamera.preview.Preview;
import net.sourceforge.opencamera.ui.FolderChooserDialog;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Acreetion Camera 1.1: the Pixel Camera-style settings screen.
 *
 * This replaces Open Camera's preference-tree settings UI (MyPreferenceFragment
 * and the PreferenceSub* screens, now removed) with a single native screen in
 * the Pixel Camera's structure: a "Settings" top bar, grouped sections of rows
 * (icon, title, subtitle showing the current value), switches for boolean
 * settings and option dialogs for value settings.
 *
 * Every row is wired to the same SharedPreferences key the old settings used,
 * so behaviour is unchanged - only the surface is new. Rows are only shown
 * when the capability behind them exists on this device (the same bundle of
 * support flags MainActivity.openSettings() computed for the old settings).
 * Returning from this screen runs MainActivity.settingsClosing(), exactly as
 * the old settings fragment did, so changed preferences are applied through
 * the same update path.
 */
public class PixelSettingsFragment extends Fragment {
    private static final String TAG = "PixelSettingsFragment";

    private static final int COLOR_BACKGROUND = Color.rgb(32, 33, 36); // Pixel settings dark surface
    private static final int COLOR_TITLE = Color.rgb(232, 234, 237);
    private static final int COLOR_SUBTITLE = Color.rgb(154, 160, 166);
    private static final int COLOR_SECTION = Color.rgb(167, 139, 250); // lightened Acreetion purple, readable on the dark surface
    private static final int COLOR_DIVIDER = Color.rgb(60, 64, 67);

    private MainActivity main_activity;
    private Bundle bundle;
    private LinearLayout rows_view;
    private float scale;

    private interface BoolGetter {
        boolean get();
    }
    private interface BoolSetter {
        void set(boolean value);
    }
    private interface StringGetter {
        String get();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.bundle = getArguments();
        this.main_activity = (MainActivity)getActivity();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        scale = getResources().getDisplayMetrics().density;

        LinearLayout root = new LinearLayout(main_activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COLOR_BACKGROUND);
        root.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // top bar: back arrow + "Settings"
        LinearLayout top_bar = new LinearLayout(main_activity);
        top_bar.setOrientation(LinearLayout.HORIZONTAL);
        top_bar.setGravity(android.view.Gravity.CENTER_VERTICAL);
        top_bar.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)));
        ImageButton back = new ImageButton(main_activity);
        back.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        back.setImageResource(R.drawable.ic_pixel_back);
        back.setBackgroundColor(Color.TRANSPARENT);
        back.setScaleType(ImageView.ScaleType.CENTER);
        back.setContentDescription(getResources().getString(R.string.app_name));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                getFragmentManager().popBackStack();
            }
        });
        top_bar.addView(back);
        TextView title = new TextView(main_activity);
        title.setText(R.string.pixel_settings_title);
        title.setTextColor(COLOR_TITLE);
        title.setTextSize(20);
        LinearLayout.LayoutParams title_lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        title_lp.leftMargin = dp(4);
        title.setLayoutParams(title_lp);
        top_bar.addView(title);
        root.addView(top_bar);

        ScrollView scroll = new ScrollView(main_activity);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f));
        rows_view = new LinearLayout(main_activity);
        rows_view.setOrientation(LinearLayout.VERTICAL);
        rows_view.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        scroll.addView(rows_view);
        root.addView(scroll);

        buildRows();
        return root;
    }

    @Override
    public void onDestroy() {
        if( MyDebug.LOG )
            Log.d(TAG, "onDestroy, isRemoving: " + isRemoving());
        super.onDestroy();
        if( isRemoving() ) {
            // mirror MyPreferenceFragment: returning to the camera applies any
            // changed preferences through MainActivity.settingsClosing()
            MainActivity activity = (MainActivity)getActivity();
            if( activity != null )
                activity.settingsClosing();
        }
    }

    private int dp(int value) {
        return (int)(value * scale + 0.5f);
    }

    private SharedPreferences prefs() {
        return PreferenceManager.getDefaultSharedPreferences(main_activity);
    }

    private void refresh() {
        if( rows_view != null ) {
            rows_view.removeAllViews();
            buildRows();
        }
    }

    // ------------------------------------------------------------------
    // row builders

    private void addSection(String title) {
        TextView view = new TextView(main_activity);
        view.setText(title);
        view.setTextColor(COLOR_SECTION);
        view.setTextSize(14);
        view.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(20);
        lp.rightMargin = dp(20);
        lp.topMargin = dp(22);
        lp.bottomMargin = dp(6);
        view.setLayoutParams(lp);
        rows_view.addView(view);
    }

    private LinearLayout startRow(int icon_res, String title_text) {
        LinearLayout row = new LinearLayout(main_activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        row.setMinimumHeight(dp(56));
        row.setPadding(dp(20), dp(10), dp(20), dp(10));
        if( icon_res != 0 ) {
            ImageView icon = new ImageView(main_activity);
            icon.setLayoutParams(new LinearLayout.LayoutParams(dp(24), dp(24)));
            icon.setImageResource(icon_res);
            icon.setScaleType(ImageView.ScaleType.CENTER);
            row.addView(icon);
        }
        LinearLayout texts = new LinearLayout(main_activity);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams texts_lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        texts_lp.leftMargin = icon_res != 0 ? dp(20) : 0;
        texts.setLayoutParams(texts_lp);
        TextView title = new TextView(main_activity);
        title.setText(title_text);
        title.setTextColor(COLOR_TITLE);
        title.setTextSize(16);
        texts.addView(title);
        row.addView(texts);
        row.setTag(texts); // texts container, for the subtitle
        rows_view.addView(row);
        return row;
    }

    private void setSubtitle(LinearLayout row, String subtitle_text) {
        LinearLayout texts = (LinearLayout)row.getTag();
        // remove any previous subtitle (the second child of the texts column)
        if( texts.getChildCount() > 1 )
            texts.removeViewAt(1);
        if( subtitle_text != null && !subtitle_text.isEmpty() ) {
            TextView subtitle = new TextView(main_activity);
            subtitle.setText(subtitle_text);
            subtitle.setTextColor(COLOR_SUBTITLE);
            subtitle.setTextSize(13);
            texts.addView(subtitle);
        }
    }

    private void addSwitchRow(int icon_res, String title_text, String subtitle_text, final BoolGetter getter, final BoolSetter setter) {
        final LinearLayout row = startRow(icon_res, title_text);
        setSubtitle(row, subtitle_text);
        final SwitchCompat switch_view = new SwitchCompat(main_activity);
        switch_view.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        switch_view.setChecked(getter.get());
        switch_view.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                setter.set(isChecked);
            }
        });
        row.addView(switch_view);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switch_view.setChecked(!switch_view.isChecked());
            }
        });
    }

    private void addValueRow(int icon_res, String title_text, final StringGetter subtitle_getter, View.OnClickListener on_click) {
        LinearLayout row = startRow(icon_res, title_text);
        setSubtitle(row, subtitle_getter.get());
        ImageView chevron = new ImageView(main_activity);
        chevron.setLayoutParams(new LinearLayout.LayoutParams(dp(24), dp(24)));
        chevron.setImageResource(R.drawable.ic_pixel_chevron_right);
        chevron.setScaleType(ImageView.ScaleType.CENTER);
        row.addView(chevron);
        row.setOnClickListener(on_click);
    }

    private void addPlainRow(int icon_res, String title_text, String subtitle_text, View.OnClickListener on_click) {
        LinearLayout row = startRow(icon_res, title_text);
        setSubtitle(row, subtitle_text);
        if( on_click != null )
            row.setOnClickListener(on_click);
    }

    /** Pixel-style single-choice option dialog for a value row. */
    private void showOptions(String title_text, final String [] entries, final String [] values, String current_value, final BoolSetter on_select) {
        int checked = -1;
        for(int i=0;i<values.length;i++) {
            if( values[i].equals(current_value) )
                checked = i;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(main_activity);
        builder.setTitle(title_text);
        builder.setSingleChoiceItems(entries, checked, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                SharedPreferences.Editor editor = prefs().edit();
                editor.putString(pending_options_key, values[which]);
                editor.apply();
                dialog.dismiss();
                refresh();
            }
        });
        builder.setNegativeButton(android.R.string.cancel, null);
        builder.show();
    }

    // set by showOptions callers before showing (the preference key being edited)
    private String pending_options_key;

    private void showOptionsForKey(String title_text, String pref_key, String [] entries, String [] values, String current_value) {
        this.pending_options_key = pref_key;
        showOptions(title_text, entries, values, current_value, null);
    }

    private void showTextDialog(String title_text, String text) {
        TextView view = new TextView(main_activity);
        view.setText(text);
        view.setTextSize(14);
        view.setPadding(dp(24), dp(16), dp(24), dp(8));
        ScrollView scroll = new ScrollView(main_activity);
        scroll.addView(view);
        AlertDialog.Builder builder = new AlertDialog.Builder(main_activity);
        builder.setTitle(title_text);
        builder.setView(scroll);
        builder.setPositiveButton(android.R.string.ok, null);
        builder.show();
    }

    // ------------------------------------------------------------------
    // the settings themselves

    private void buildRows() {
        final SharedPreferences sharedPreferences = prefs();
        final Bundle bundle = this.bundle;

        // ---- General ----
        addSection(getResources().getString(R.string.pixel_section_general));

        addSwitchRow(R.drawable.ic_pixel_location,
                getResources().getString(R.string.pixel_setting_location),
                getResources().getString(R.string.pixel_setting_location_sub),
                new BoolGetter() {
                    @Override
                    public boolean get() {
                        return sharedPreferences.getBoolean(PreferenceKeys.LocationPreferenceKey, false);
                    }
                },
                new BoolSetter() {
                    @Override
                    public void set(boolean value) {
                        SharedPreferences.Editor editor = sharedPreferences.edit();
                        editor.putBoolean(PreferenceKeys.LocationPreferenceKey, value);
                        editor.apply();
                    }
                });

        // grid type
        {
            final String [] entries = getResources().getStringArray(R.array.preference_grid_entries);
            final String [] values = getResources().getStringArray(R.array.preference_grid_values);
            addValueRow(R.drawable.ic_pixel_grid,
                    getResources().getString(R.string.pixel_setting_grid),
                    new StringGetter() {
                        @Override
                        public String get() {
                            String value = sharedPreferences.getString(PreferenceKeys.ShowGridPreferenceKey, "preference_grid_none");
                            for(int i=0;i<values.length;i++) {
                                if( values[i].equals(value) )
                                    return entries[i];
                            }
                            return value;
                        }
                    },
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            showOptionsForKey(getResources().getString(R.string.pixel_setting_grid),
                                    PreferenceKeys.ShowGridPreferenceKey, entries, values,
                                    sharedPreferences.getString(PreferenceKeys.ShowGridPreferenceKey, "preference_grid_none"));
                        }
                    });
        }

        // camera sounds - only when the device lets the shutter sound be disabled
        if( bundle.getBoolean("can_disable_shutter_sound") ) {
            addSwitchRow(0,
                    getResources().getString(R.string.pixel_setting_sounds),
                    null,
                    new BoolGetter() {
                        @Override
                        public boolean get() {
                            return sharedPreferences.getBoolean(PreferenceKeys.ShutterSoundPreferenceKey, true);
                        }
                    },
                    new BoolSetter() {
                        @Override
                        public void set(boolean value) {
                            SharedPreferences.Editor editor = sharedPreferences.edit();
                            editor.putBoolean(PreferenceKeys.ShutterSoundPreferenceKey, value);
                            editor.apply();
                        }
                    });
        }

        // storage location
        addValueRow(0,
                getResources().getString(R.string.pixel_setting_storage),
                new StringGetter() {
                    @Override
                    public String get() {
                        if( sharedPreferences.getBoolean(PreferenceKeys.UsingSAFPreferenceKey, false) ) {
                            String uri = sharedPreferences.getString(PreferenceKeys.SaveLocationSAFPreferenceKey, "");
                            return uri.isEmpty() ? "" : uri;
                        }
                        String path = main_activity.getApplicationInterface().getStorageUtils().getImageFolderPath();
                        return path == null ? "" : path;
                    }
                },
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if( sharedPreferences.getBoolean(PreferenceKeys.UsingSAFPreferenceKey, false) ) {
                            main_activity.openFolderChooserDialogSAF(true);
                        }
                        else {
                            File start_folder = main_activity.getApplicationInterface().getStorageUtils().getImageFolder();
                            SaveFolderChooserDialog dialog = new SaveFolderChooserDialog();
                            dialog.setStartFolder(start_folder);
                            dialog.setTargetFragment(PixelSettingsFragment.this, 0);
                            dialog.show(getFragmentManager(), "FOLDER_FRAGMENT");
                        }
                    }
                });

        // ---- Photo ----
        addSection(getResources().getString(R.string.pixel_section_photo));

        // photo resolution
        {
            final int [] widths = bundle.getIntArray("resolution_widths");
            final int [] heights = bundle.getIntArray("resolution_heights");
            final boolean [] supports_burst = bundle.getBooleanArray("resolution_supports_burst");
            if( widths != null && heights != null && supports_burst != null && widths.length > 0 ) {
                final int cameraId = bundle.getInt("cameraId");
                final String cameraIdSPhysical = bundle.getString("cameraIdSPhysical");
                final String pref_key = PreferenceKeys.getResolutionPreferenceKey(cameraId, cameraIdSPhysical);
                final String [] entries = new String[widths.length];
                final String [] values = new String[widths.length];
                for(int i=0;i<widths.length;i++) {
                    entries[i] = widths[i] + " x " + heights[i] + " " + Preview.getAspectRatioMPString(getResources(), widths[i], heights[i], supports_burst[i]);
                    values[i] = widths[i] + " " + heights[i];
                }
                addValueRow(R.drawable.ic_pixel_image,
                        getResources().getString(R.string.pixel_setting_photo_resolution),
                        new StringGetter() {
                            @Override
                            public String get() {
                                String value = sharedPreferences.getString(pref_key, "");
                                for(int i=0;i<values.length;i++) {
                                    if( values[i].equals(value) )
                                        return entries[i];
                                }
                                // no explicit choice yet: the engine uses the largest size
                                return entries[0];
                            }
                        },
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                showOptionsForKey(getResources().getString(R.string.pixel_setting_photo_resolution),
                                        pref_key, entries, values,
                                        sharedPreferences.getString(pref_key, ""));
                            }
                        });
            }
        }

        // timer - Pixel's choices: Off / 3s / 10s
        {
            final String [] entries = {getResources().getString(R.string.off), "3s", "10s"};
            final String [] values = {"0", "3", "10"};
            addValueRow(R.drawable.ic_timer_white_48dp,
                    getResources().getString(R.string.pixel_setting_timer),
                    new StringGetter() {
                        @Override
                        public String get() {
                            String value = sharedPreferences.getString(PreferenceKeys.TimerPreferenceKey, "0");
                            for(int i=0;i<values.length;i++) {
                                if( values[i].equals(value) )
                                    return entries[i];
                            }
                            return value + "s";
                        }
                    },
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            showOptionsForKey(getResources().getString(R.string.pixel_setting_timer),
                                    PreferenceKeys.TimerPreferenceKey, entries, values,
                                    sharedPreferences.getString(PreferenceKeys.TimerPreferenceKey, "0"));
                        }
                    });
        }

        // flash - the values this camera supports
        if( bundle.getBoolean("supports_flash") ) {
            final String [] flash_values = bundle.getStringArray("flash_values");
            if( flash_values != null && flash_values.length > 0 ) {
                final int cameraId = bundle.getInt("cameraId");
                final String pref_key = PreferenceKeys.getFlashPreferenceKey(cameraId);
                final String [] entries = new String[flash_values.length];
                for(int i=0;i<flash_values.length;i++)
                    entries[i] = flashEntryName(flash_values[i]);
                addValueRow(R.drawable.flash_on,
                        getResources().getString(R.string.pixel_setting_flash),
                        new StringGetter() {
                            @Override
                            public String get() {
                                return flashEntryName(sharedPreferences.getString(pref_key, ""));
                            }
                        },
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                showOptionsForKey(getResources().getString(R.string.pixel_setting_flash),
                                        pref_key, entries, flash_values,
                                        sharedPreferences.getString(pref_key, ""));
                            }
                        });
            }
        }

        // face detection
        if( bundle.getBoolean("supports_face_detection") ) {
            addSwitchRow(R.drawable.ic_face_white_48dp,
                    getResources().getString(R.string.pixel_setting_face_detection),
                    null,
                    new BoolGetter() {
                        @Override
                        public boolean get() {
                            return sharedPreferences.getBoolean(PreferenceKeys.FaceDetectionPreferenceKey, false);
                        }
                    },
                    new BoolSetter() {
                        @Override
                        public void set(boolean value) {
                            SharedPreferences.Editor editor = sharedPreferences.edit();
                            editor.putBoolean(PreferenceKeys.FaceDetectionPreferenceKey, value);
                            editor.apply();
                        }
                    });
        }

        // ---- Video ----
        addSection(getResources().getString(R.string.pixel_section_video));

        // video resolution (quality)
        {
            final String [] video_quality = bundle.getStringArray("video_quality");
            final String [] video_quality_string = bundle.getStringArray("video_quality_string");
            final String video_quality_pref_key = bundle.getString("video_quality_preference_key");
            if( video_quality != null && video_quality_string != null && video_quality_pref_key != null && video_quality.length > 0 ) {
                addValueRow(R.drawable.take_video,
                        getResources().getString(R.string.pixel_setting_video_resolution),
                        new StringGetter() {
                            @Override
                            public String get() {
                                String value = sharedPreferences.getString(video_quality_pref_key, "");
                                for(int i=0;i<video_quality.length;i++) {
                                    if( video_quality[i].equals(value) )
                                        return video_quality_string[i];
                                }
                                String current = bundle.getString("current_video_quality");
                                for(int i=0;i<video_quality.length;i++) {
                                    if( video_quality[i].equals(current) )
                                        return video_quality_string[i];
                                }
                                return video_quality_string[0];
                            }
                        },
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                showOptionsForKey(getResources().getString(R.string.pixel_setting_video_resolution),
                                        video_quality_pref_key, video_quality_string, video_quality,
                                        sharedPreferences.getString(video_quality_pref_key, ""));
                            }
                        });
            }
        }

        // video stabilization
        if( bundle.getBoolean("supports_video_stabilization") ) {
            addSwitchRow(R.drawable.ic_pixel_stabilization,
                    getResources().getString(R.string.pixel_setting_video_stabilization),
                    null,
                    new BoolGetter() {
                        @Override
                        public boolean get() {
                            return sharedPreferences.getBoolean(PreferenceKeys.VideoStabilizationPreferenceKey, false);
                        }
                    },
                    new BoolSetter() {
                        @Override
                        public void set(boolean value) {
                            SharedPreferences.Editor editor = sharedPreferences.edit();
                            editor.putBoolean(PreferenceKeys.VideoStabilizationPreferenceKey, value);
                            editor.apply();
                        }
                    });
        }

        // ---- Advanced ----
        addSection(getResources().getString(R.string.pixel_section_advanced));

        // photo mode: every mode the popup view offered, capability-gated the
        // same way - this keeps DRO, bracketing, burst etc. reachable now that
        // the popup view is gone from the experience
        {
            final List<String> mode_entries = new ArrayList<>();
            final List<String> mode_values = new ArrayList<>();
            mode_entries.add(getResources().getString(R.string.photo_mode_standard));
            mode_values.add("preference_photo_mode_std");
            if( main_activity.supportsNoiseReduction() ) {
                mode_entries.add(getResources().getString(R.string.photo_mode_noise_reduction));
                mode_values.add("preference_photo_mode_noise_reduction");
            }
            if( main_activity.supportsDRO() ) {
                mode_entries.add(getResources().getString(R.string.photo_mode_dro));
                mode_values.add("preference_photo_mode_dro");
            }
            if( main_activity.supportsHDR() ) {
                mode_entries.add(getResources().getString(R.string.photo_mode_hdr));
                mode_values.add("preference_photo_mode_hdr");
            }
            if( main_activity.supportsPanorama() ) {
                mode_entries.add(getResources().getString(R.string.photo_mode_panorama));
                mode_values.add("preference_photo_mode_panorama");
            }
            if( main_activity.supportsFastBurst() ) {
                mode_entries.add(getResources().getString(R.string.photo_mode_fast_burst));
                mode_values.add("preference_photo_mode_fast_burst");
            }
            if( main_activity.supportsExpoBracketing() ) {
                mode_entries.add(getResources().getString(R.string.photo_mode_expo_bracketing));
                mode_values.add("preference_photo_mode_expo_bracketing");
            }
            if( main_activity.supportsFocusBracketing() ) {
                mode_entries.add(getResources().getString(R.string.photo_mode_focus_bracketing));
                mode_values.add("preference_photo_mode_focus_bracketing");
            }
            if( main_activity.supportsCameraExtension(CameraExtensionCharacteristics.EXTENSION_AUTOMATIC) ) {
                mode_entries.add(getResources().getString(R.string.photo_mode_x_auto));
                mode_values.add("preference_photo_mode_x_auto");
            }
            if( main_activity.supportsCameraExtension(CameraExtensionCharacteristics.EXTENSION_HDR) ) {
                mode_entries.add(getResources().getString(R.string.photo_mode_x_hdr));
                mode_values.add("preference_photo_mode_x_hdr");
            }
            if( main_activity.supportsCameraExtension(CameraExtensionCharacteristics.EXTENSION_NIGHT) ) {
                mode_entries.add(getResources().getString(R.string.mode_carousel_night));
                mode_values.add("preference_photo_mode_x_night");
            }
            if( main_activity.supportsCameraExtension(CameraExtensionCharacteristics.EXTENSION_BOKEH) ) {
                mode_entries.add(getResources().getString(R.string.photo_mode_x_bokeh));
                mode_values.add("preference_photo_mode_x_bokeh");
            }
            if( main_activity.supportsCameraExtension(CameraExtensionCharacteristics.EXTENSION_BEAUTY) ) {
                mode_entries.add(getResources().getString(R.string.photo_mode_x_beauty));
                mode_values.add("preference_photo_mode_x_beauty");
            }
            final String [] entries_arr = mode_entries.toArray(new String[0]);
            final String [] values_arr = mode_values.toArray(new String[0]);
            addValueRow(0,
                    getResources().getString(R.string.pixel_setting_photo_mode),
                    new StringGetter() {
                        @Override
                        public String get() {
                            String value = sharedPreferences.getString(PreferenceKeys.PhotoModePreferenceKey, "preference_photo_mode_std");
                            for(int i=0;i<values_arr.length;i++) {
                                if( values_arr[i].equals(value) )
                                    return entries_arr[i];
                            }
                            return getResources().getString(R.string.pixel_setting_photo_mode_sub);
                        }
                    },
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            showOptionsForKey(getResources().getString(R.string.pixel_setting_photo_mode),
                                    PreferenceKeys.PhotoModePreferenceKey, entries_arr, values_arr,
                                    sharedPreferences.getString(PreferenceKeys.PhotoModePreferenceKey, "preference_photo_mode_std"));
                        }
                    });
        }

        // ---- About ----
        addSection(getResources().getString(R.string.pixel_section_about));

        String version_name = "";
        try {
            PackageInfo info = main_activity.getPackageManager().getPackageInfo(main_activity.getPackageName(), 0);
            version_name = info.versionName;
        }
        catch(PackageManager.NameNotFoundException e) {
            if( MyDebug.LOG )
                Log.e(TAG, "failed to read version name", e);
        }
        final String version_text = version_name;
        addPlainRow(0, getResources().getString(R.string.pixel_setting_version), version_text, null);
        addPlainRow(0, getResources().getString(R.string.pixel_setting_about_app), null, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showTextDialog(getResources().getString(R.string.pixel_setting_about_app), getResources().getString(R.string.pixel_about_text));
            }
        });
        addPlainRow(0, getResources().getString(R.string.pixel_setting_licenses), null, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showTextDialog(getResources().getString(R.string.pixel_setting_licenses), getResources().getString(R.string.pixel_licenses_text));
            }
        });

        // bottom padding
        View spacer = new View(main_activity);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(24)));
        rows_view.addView(spacer);
    }

    private String flashEntryName(String flash_value) {
        switch( flash_value ) {
            case "flash_off": return getResources().getString(R.string.flash_off);
            case "flash_auto": return getResources().getString(R.string.flash_auto);
            case "flash_on": return getResources().getString(R.string.flash_on);
            case "flash_torch": return getResources().getString(R.string.flash_torch);
            case "flash_red_eye": return getResources().getString(R.string.flash_red_eye);
            case "flash_frontscreen_auto": return getResources().getString(R.string.flash_frontscreen_auto);
            case "flash_frontscreen_on": return getResources().getString(R.string.flash_frontscreen_on);
            case "flash_frontscreen_torch": return getResources().getString(R.string.flash_frontscreen_torch);
            case "": return getResources().getString(R.string.flash_auto);
            default: return flash_value;
        }
    }

    /** The save-folder chooser, as in the old settings: on dismiss, the chosen
     * folder becomes the save location via MainActivity's SaveLocationHandler.
     */
    public static class SaveFolderChooserDialog extends FolderChooserDialog {
        @Override
        public void onDismiss(DialogInterface dialog) {
            MainActivity main_activity = (MainActivity)this.getActivity();
            if( main_activity != null ) {
                String new_save_location = this.getChosenFolder();
                if( new_save_location != null )
                    main_activity.getSaveLocationHandler().updateSaveFolder(new_save_location);
            }
            super.onDismiss(dialog);
            Fragment target = getTargetFragment();
            if( target instanceof PixelSettingsFragment )
                ((PixelSettingsFragment)target).refresh();
        }
    }
}
