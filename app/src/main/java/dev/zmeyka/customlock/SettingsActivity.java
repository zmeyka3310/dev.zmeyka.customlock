package dev.zmeyka.customlock;

import android.app.Activity;
import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.CompoundButton;

/** Minimal three-toggle configuration screen. */
public final class SettingsActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        CheckBox repeatCheckBox = findViewById(R.id.replace_blanks_with_repeats);
        CheckBox hidePinCheckBox = findViewById(R.id.hide_pin_extras);
        CheckBox hideLockCheckBox = findViewById(R.id.hide_lock_shortcuts);

        repeatCheckBox.setChecked(ConfigStore.getBoolean(
                this, ConfigStore.KEY_REPLACE_BLANKS_WITH_REPEATS));
        hidePinCheckBox.setChecked(ConfigStore.getBoolean(
                this, ConfigStore.KEY_HIDE_PIN_EXTRAS));
        hideLockCheckBox.setChecked(ConfigStore.getBoolean(
                this, ConfigStore.KEY_HIDE_LOCK_SHORTCUTS));

        bind(repeatCheckBox, ConfigStore.KEY_REPLACE_BLANKS_WITH_REPEATS);
        bind(hidePinCheckBox, ConfigStore.KEY_HIDE_PIN_EXTRAS);
        bind(hideLockCheckBox, ConfigStore.KEY_HIDE_LOCK_SHORTCUTS);
    }

    private void bind(CheckBox checkBox, final String key) {
        checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                ConfigStore.setBoolean(SettingsActivity.this, key, isChecked);
            }
        });
    }
}
