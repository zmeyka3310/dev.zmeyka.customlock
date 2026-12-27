package dev.zmeyka.customlock;

import android.app.Activity;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.GridLayout;

import java.util.ArrayList;
import java.util.List;

/** Configuration screen. */
public final class SettingsActivity extends Activity {
    private static final int CELL_COUNT = 12;
    private static final int DEFAULT_BLANK_1 = 9;
    private static final int DEFAULT_BLANK_2 = 11;

    private final List<CheckBox> blankCells = new ArrayList<>();
    private final List<Integer> selectedBlankCells = new ArrayList<>();

    private CheckBox replaceBlanksCheckBox;
    private CheckBox forceSpecificBlanksCheckBox;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        replaceBlanksCheckBox = findViewById(R.id.replace_blanks_with_repeats);
        forceSpecificBlanksCheckBox = findViewById(R.id.force_specific_blanks);
        CheckBox hidePinCheckBox = findViewById(R.id.hide_pin_extras);
        CheckBox hideLockCheckBox = findViewById(R.id.hide_lock_shortcuts);
        CheckBox hideLockIconCheckBox = findViewById(R.id.hide_lock_icon);
        CheckBox hideLauncherCheckBox = findViewById(R.id.hide_from_launcher);
        GridLayout blankGrid = findViewById(R.id.blank_cell_grid);

        boolean replaceBlanks = ConfigStore.getBoolean(
                this, ConfigStore.KEY_REPLACE_BLANKS_WITH_REPEATS);
        boolean forceSpecificBlanks = ConfigStore.getBoolean(
                this, ConfigStore.KEY_FORCE_SPECIFIC_BLANKS);
        boolean hidePin = ConfigStore.getBoolean(this, ConfigStore.KEY_HIDE_PIN_EXTRAS);
        boolean hideLock = ConfigStore.getBoolean(this, ConfigStore.KEY_HIDE_LOCK_SHORTCUTS);
        boolean hideLockIcon = ConfigStore.getBoolean(this, ConfigStore.KEY_HIDE_LOCK_ICON);
        boolean hideLauncher = ConfigStore.getBoolean(
                this, ConfigStore.KEY_HIDE_FROM_LAUNCHER);

        selectedBlankCells.clear();
        int blank1 = normalizeCell(ConfigStore.getInt(
                this, ConfigStore.KEY_BLANK_CELL_1, DEFAULT_BLANK_1));
        int blank2 = normalizeCell(ConfigStore.getInt(
                this, ConfigStore.KEY_BLANK_CELL_2, DEFAULT_BLANK_2));
        if (blank1 == blank2) {
            blank1 = DEFAULT_BLANK_1;
            blank2 = DEFAULT_BLANK_2;
        }
        selectedBlankCells.add(blank1);
        selectedBlankCells.add(blank2);

        blankCells.clear();
        for (int i = 0; i < CELL_COUNT; i++) {
            final int cellIndex = i;
            CheckBox checkBox = new CheckBox(this);
            checkBox.setText(String.valueOf(i + 1));
            checkBox.setGravity(Gravity.CENTER);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.height = GridLayout.LayoutParams.WRAP_CONTENT;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            lp.setMargins(4, 4, 4, 4);
            checkBox.setLayoutParams(lp);
            checkBox.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    onBlankCellClicked(cellIndex);
                }
            });
            blankGrid.addView(checkBox);
            blankCells.add(checkBox);
        }
        updateBlankCellChecks();

        replaceBlanksCheckBox.setChecked(replaceBlanks);
        forceSpecificBlanksCheckBox.setChecked(forceSpecificBlanks);
        hidePinCheckBox.setChecked(hidePin);
        hideLockCheckBox.setChecked(hideLock);
        hideLockIconCheckBox.setChecked(hideLockIcon);
        hideLauncherCheckBox.setChecked(hideLauncher);

        replaceBlanksCheckBox.setOnCheckedChangeListener(
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        ConfigStore.setBoolean(SettingsActivity.this,
                                ConfigStore.KEY_REPLACE_BLANKS_WITH_REPEATS, isChecked);
                        updateBlankControlsEnabled();
                    }
                });
        bind(forceSpecificBlanksCheckBox, ConfigStore.KEY_FORCE_SPECIFIC_BLANKS);
        bind(hidePinCheckBox, ConfigStore.KEY_HIDE_PIN_EXTRAS);
        bind(hideLockCheckBox, ConfigStore.KEY_HIDE_LOCK_SHORTCUTS);
        bind(hideLockIconCheckBox, ConfigStore.KEY_HIDE_LOCK_ICON);
        hideLauncherCheckBox.setOnCheckedChangeListener(
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        ConfigStore.setBoolean(SettingsActivity.this,
                                ConfigStore.KEY_HIDE_FROM_LAUNCHER, isChecked);
                        applyLauncherVisibility(isChecked);
                    }
                });

        updateBlankControlsEnabled();
        applyLauncherVisibility(hideLauncher);
    }

    private void bind(CheckBox checkBox, final String key) {
        checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                ConfigStore.setBoolean(SettingsActivity.this, key, isChecked);
            }
        });
    }

    private void onBlankCellClicked(int index) {
        if (selectedBlankCells.contains(index)) {
            // Keep exactly two selected cells; tapping a selected cell does nothing.
            updateBlankCellChecks();
            return;
        }
        if (selectedBlankCells.size() >= 2) {
            selectedBlankCells.remove(0);
        }
        selectedBlankCells.add(index);
        if (selectedBlankCells.size() == 2) {
            ConfigStore.setInt(this, ConfigStore.KEY_BLANK_CELL_1, selectedBlankCells.get(0));
            ConfigStore.setInt(this, ConfigStore.KEY_BLANK_CELL_2, selectedBlankCells.get(1));
        }
        updateBlankCellChecks();
    }

    private void updateBlankCellChecks() {
        for (int i = 0; i < blankCells.size(); i++) {
            blankCells.get(i).setChecked(selectedBlankCells.contains(i));
        }
    }

    private void updateBlankControlsEnabled() {
        boolean enabled = !replaceBlanksCheckBox.isChecked();
        forceSpecificBlanksCheckBox.setEnabled(enabled);
        for (CheckBox checkBox : blankCells) {
            checkBox.setEnabled(enabled);
        }
    }

    private static int normalizeCell(int value) {
        return Math.max(0, Math.min(CELL_COUNT - 1, value));
    }

    private void applyLauncherVisibility(boolean hide) {
        ComponentName alias = new ComponentName(
                this, getPackageName() + ".LauncherAlias");
        PackageManager packageManager = getPackageManager();
        int desired = hide
                ? PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                : PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
        try {
            if (packageManager.getComponentEnabledSetting(alias) != desired) {
                packageManager.setComponentEnabledSetting(
                        alias, desired, PackageManager.DONT_KILL_APP);
            }
        } catch (Throwable ignored) {
            // The alias is only an optional launcher entry.
        }
    }
}
