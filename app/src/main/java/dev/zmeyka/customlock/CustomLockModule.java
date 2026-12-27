package dev.zmeyka.customlock;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.WeakHashMap;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * CustomLock: reshuffles the RedMagic OS 11 lock-screen PIN keypad once per
 * unlock and optionally hides parts of the keyguard UI.
 *
 * On the first resume of the PIN view we add two extra NumPadKey cells to the
 * last row, making a fixed 3x4 grid. Later resumes only change each cell's
 * digit and visibility. The PIN-screen ECA/fingerprint views and the
 * lock-screen up-arrow/camera shortcuts are hidden with plain visibility
 * overrides controlled by the settings app.
 */
public final class CustomLockModule implements IXposedHookLoadPackage {
    private static final String TAG = "CustomLock";
    private static final String SYSTEMUI_PACKAGE = "com.android.systemui";
    private static final String KEYGUARD_PIN_VIEW = "com.android.keyguard.KeyguardPINView";
    private static final String BOTTOM_BUTTON_VIEW =
            "com.zte.mifavor.keyguard.KeyguardBottomButtonView";
    private static final String NUM_PAD_KEY = "com.android.keyguard.NumPadKey";
    private static final String MFV_KEYGUARD_FEATURE =
            "com.zte.feature.keyguard.MfvKeyguardFeature";
    private static final String FINGERPRINT_FEATURE =
            "com.zte.feature.fingerprintlcd.FingerprintUnderLcdFeature";
    private static final String FACE_DETECT_FEATURE =
            "com.zte.feature.face.FaceDetectFeature";

    private static final int ROWS = 4;
    private static final int COLUMNS = 3;
    private static final int CELL_COUNT = ROWS * COLUMNS;
    private static final int DIGIT_COUNT = 10;

    private static final String[] PIN_EXTRA_IDS = {
            "emergency_call_button",
            "keyguard_bouncer_cancel",
            "delete_button",
            "fingerprint_icon"
    };
    private static final String[] LOCK_SHORTCUT_IDS = {
            "left_button",
            "camera_button"
    };
    private static final String[] LOCK_ICON_IDS = {
            "face_verify_keyguard_id",
            "face_verify_id"
    };

    private static final WeakHashMap<View, GridState> GRIDS = new WeakHashMap<>();
    private static final WeakHashMap<View, Integer> HIDDEN_PIN_EXTRAS = new WeakHashMap<>();
    private static final WeakHashMap<View, Integer> HIDDEN_LOCK_ICONS = new WeakHashMap<>();
    private static WeakReference<ViewGroup> currentPinView = new WeakReference<>(null);

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!SYSTEMUI_PACKAGE.equals(lpparam.packageName)) {
            return;
        }

        hookPinView(lpparam.classLoader);
        hookBottomButtons(lpparam.classLoader);
        hookPinExtraControllers(lpparam.classLoader);
        hookFaceDetect(lpparam.classLoader);
    }

    private static void hookPinView(ClassLoader classLoader) {
        try {
            XposedHelpers.findAndHookMethod(
                    KEYGUARD_PIN_VIEW,
                    classLoader,
                    "onResume",
                    int.class,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            if (!(param.thisObject instanceof ViewGroup)) {
                                return;
                            }
                            final ViewGroup pinView = (ViewGroup) param.thisObject;
                            if (Looper.myLooper() == Looper.getMainLooper()) {
                                scramble(pinView);
                            } else {
                                pinView.post(new Runnable() {
                                    @Override
                                    public void run() {
                                        scramble(pinView);
                                    }
                                });
                            }
                        }
                    });
            XposedBridge.log(TAG + ": hooked " + KEYGUARD_PIN_VIEW + ".onResume");
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": failed to hook keyguard: " + t);
        }
    }

    private static void hookBottomButtons(ClassLoader classLoader) {
        XC_MethodHook visibilityHook = new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (!(param.thisObject instanceof View)) {
                    return;
                }
                try {
                    hideLockShortcuts((View) param.thisObject);
                } catch (Throwable t) {
                    XposedBridge.log(TAG + ": shortcut hide failed: " + t);
                }
            }
        };

        hookBottomMethod(classLoader, "updateCameraVisibility", visibilityHook);
        hookBottomMethod(classLoader, "updateRightAffordanceIcon", visibilityHook);
        hookBottomMethod(classLoader, "updateLeftAffordanceIcon", visibilityHook);
    }

    private static void hookBottomMethod(ClassLoader classLoader, String methodName,
            XC_MethodHook callback) {
        try {
            XposedHelpers.findAndHookMethod(
                    BOTTOM_BUTTON_VIEW, classLoader, methodName, callback);
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": failed to hook " + methodName + ": " + t);
        }
    }

    private static void hookPinExtraControllers(ClassLoader classLoader) {
        XC_MethodHook cancelHook = new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                rehideCurrentPinExtras();
            }
        };
        hookNoArgMethod(classLoader, MFV_KEYGUARD_FEATURE, "setDeletBtnVisible", cancelHook);
        hookNoArgMethod(classLoader, MFV_KEYGUARD_FEATURE, "resetCancelButton", cancelHook);

        try {
            XposedHelpers.findAndHookMethod(
                    FINGERPRINT_FEATURE,
                    classLoader,
                    "setFingerprintIconVisibility",
                    int.class,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            rehideCurrentPinExtras();
                        }
                    });
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": failed to hook fingerprint icon: " + t);
        }
    }

    private static void hookNoArgMethod(ClassLoader classLoader, String className,
            String methodName, XC_MethodHook callback) {
        try {
            XposedHelpers.findAndHookMethod(className, classLoader, methodName, callback);
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": failed to hook " + methodName + ": " + t);
        }
    }

    private static void hookFaceDetect(ClassLoader classLoader) {
        hookNoArgMethod(classLoader, FACE_DETECT_FEATURE,
                "updateFaceVerifyContainerVisibility",
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        try {
                            handleFaceDetectVisibility(param.thisObject);
                        } catch (Throwable t) {
                            XposedBridge.log(TAG + ": face icon hide failed: " + t);
                        }
                    }
                });
    }

    private static void handleFaceDetectVisibility(Object feature) {
        if (feature == null) {
            return;
        }
        View keyguardButton = getViewField(feature, "mKeyguardFaceButton");
        View bouncerButton = getViewField(feature, "mBouncerFaceButton");
        View contextView = keyguardButton != null ? keyguardButton : bouncerButton;
        if (contextView == null) {
            return;
        }
        Options options = Options.get(contextView.getContext());
        if (options.hideLockIcon) {
            if (keyguardButton != null) {
                setLockIconHidden(keyguardButton, true);
            }
            if (bouncerButton != null) {
                setLockIconHidden(bouncerButton, true);
            }
        } else {
            // The original method just set the desired visibility; do not
            // restore the old value over it.
            if (keyguardButton != null) {
                HIDDEN_LOCK_ICONS.remove(keyguardButton);
            }
            if (bouncerButton != null) {
                HIDDEN_LOCK_ICONS.remove(bouncerButton);
            }
        }
    }

    private static View getViewField(Object owner, String fieldName) {
        try {
            Field field = findField(owner.getClass(), fieldName);
            if (field == null) {
                return null;
            }
            Object value = field.get(owner);
            return value instanceof View ? (View) value : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void applyLockIcons(View root, boolean hide) {
        if (root == null) {
            return;
        }
        Resources res = root.getResources();
        for (String name : LOCK_ICON_IDS) {
            int id = res.getIdentifier(name, "id", SYSTEMUI_PACKAGE);
            if (id == 0) {
                continue;
            }
            View view = root.findViewById(id);
            if (view != null) {
                setLockIconHidden(view, hide);
            }
        }
    }

    private static void setLockIconHidden(View view, boolean hide) {
        if (hide) {
            if (!HIDDEN_LOCK_ICONS.containsKey(view)) {
                HIDDEN_LOCK_ICONS.put(view, view.getVisibility());
            }
            view.setVisibility(View.GONE);
        } else {
            Integer original = HIDDEN_LOCK_ICONS.remove(view);
            if (original != null) {
                view.setVisibility(original);
            }
        }
    }

    private static void rehideCurrentPinExtras() {
        ViewGroup pinView = currentPinView.get();
        if (pinView == null || pinView.getParent() == null) {
            return;
        }
        Options options = Options.get(pinView.getContext());
        if (!options.hidePinExtras) {
            return;
        }
        applyPinExtras(pinView, true);
    }

    private static void hideLockShortcuts(View bottomView) {
        Options options = Options.get(bottomView.getContext());
        applyLockIcons(bottomView.getRootView(), options.hideLockIcon);
        if (!options.hideLockShortcuts) {
            return;
        }
        Resources res = bottomView.getResources();
        for (String name : LOCK_SHORTCUT_IDS) {
            int id = res.getIdentifier(name, "id", SYSTEMUI_PACKAGE);
            if (id == 0) {
                continue;
            }
            View view = bottomView.findViewById(id);
            if (view != null) {
                view.setVisibility(View.GONE);
            }
        }
    }

    private static void scramble(ViewGroup pinView) {
        try {
            Options options = Options.get(pinView.getContext());
            currentPinView = new WeakReference<>(pinView);
            applyPinExtras(pinView, options.hidePinExtras);
            applyLockIcons(pinView.getRootView(), options.hideLockIcon);

            GridState state = GRIDS.get(pinView);
            if (state != null && !isStateValid(state)) {
                GRIDS.remove(pinView);
                state = null;
            }
            if (state == null) {
                state = setupGrid(pinView);
                if (state == null) {
                    return;
                }
                GRIDS.put(pinView, state);
                XposedBridge.log(TAG + ": 3x4 grid ready");
            }

            applyGrid(pinView, state, options);
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": scramble failed: " + t);
        }
    }

    private static void applyPinExtras(ViewGroup pinView, boolean hide) {
        Resources res = pinView.getResources();
        for (String name : PIN_EXTRA_IDS) {
            int id = res.getIdentifier(name, "id", SYSTEMUI_PACKAGE);
            if (id == 0) {
                continue;
            }
            View view = pinView.findViewById(id);
            if (view == null) {
                continue;
            }
            if (hide) {
                hideView(view);
            } else {
                restoreView(view);
            }
        }
    }

    private static void hideView(View view) {
        if (!HIDDEN_PIN_EXTRAS.containsKey(view)) {
            HIDDEN_PIN_EXTRAS.put(view, view.getVisibility());
        }
        view.setVisibility(View.GONE);
    }

    private static void restoreView(View view) {
        Integer original = HIDDEN_PIN_EXTRAS.remove(view);
        if (original != null) {
            view.setVisibility(original);
        }
    }

    private static boolean isStateValid(GridState state) {
        for (View cell : state.cells) {
            if (cell.getParent() == null) {
                return false;
            }
        }
        return true;
    }

    private static GridState setupGrid(ViewGroup pinView) {
        Resources res = pinView.getResources();
        int containerId = res.getIdentifier(
                "pin_container_parent", "id", SYSTEMUI_PACKAGE);
        if (containerId == 0) {
            // Not the MFV keyguard layout.
            return null;
        }
        View containerView = pinView.findViewById(containerId);
        if (!(containerView instanceof ViewGroup)) {
            return null;
        }
        ViewGroup container = (ViewGroup) containerView;
        if (container.getChildCount() != ROWS) {
            XposedBridge.log(TAG + ": expected " + ROWS + " keypad rows, found "
                    + container.getChildCount());
            return null;
        }

        ViewGroup[] rows = new ViewGroup[ROWS];
        for (int r = 0; r < ROWS; r++) {
            View row = container.getChildAt(r);
            if (!(row instanceof LinearLayout)) {
                XposedBridge.log(TAG + ": keypad row " + r + " is not a LinearLayout");
                return null;
            }
            rows[r] = (ViewGroup) row;
        }
        for (int r = 0; r < ROWS - 1; r++) {
            if (rows[r].getChildCount() != COLUMNS) {
                XposedBridge.log(TAG + ": row " + r + " has "
                        + rows[r].getChildCount() + " cells");
                return null;
            }
        }
        int lastRowCount = rows[ROWS - 1].getChildCount();
        if (lastRowCount != 1 && lastRowCount != COLUMNS) {
            XposedBridge.log(TAG + ": last row has " + lastRowCount + " cells");
            return null;
        }

        View sample = rows[0].getChildAt(0);
        Field digitField = findField(sample.getClass(), "mDigit");
        Field digitTextField = findField(sample.getClass(), "mDigitText");
        Field klondikeTextField = findField(sample.getClass(), "mKlondikeText");
        Field textViewResIdField = findField(sample.getClass(), "mTextViewResId");
        Field buttonsField = findField(pinView.getClass(), "mButtons");
        if (digitField == null || digitTextField == null || klondikeTextField == null
                || textViewResIdField == null || buttonsField == null) {
            XposedBridge.log(TAG + ": could not resolve NumPadKey fields");
            return null;
        }

        // Reuse the layout's own key size and horizontal gap.
        int sampleWidth = 0;
        int sampleHeight = 0;
        int gap = 0;
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < rows[r].getChildCount(); c++) {
                View cell = rows[r].getChildAt(c);
                ViewGroup.LayoutParams lp = cell.getLayoutParams();
                if (lp != null) {
                    if (sampleWidth <= 0 && lp.width > 0) {
                        sampleWidth = lp.width;
                    }
                    if (sampleHeight <= 0 && lp.height > 0) {
                        sampleHeight = lp.height;
                    }
                }
                if (lp instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
                    gap = Math.max(gap, Math.max(mlp.leftMargin, mlp.rightMargin));
                }
            }
        }
        if (sampleWidth <= 0) {
            sampleWidth = dp(pinView, 60);
        }
        if (sampleHeight <= 0) {
            sampleHeight = dp(pinView, 60);
        }
        if (gap <= 0) {
            gap = dp(pinView, 30);
        }

        // Add the two missing cells only once. The last row originally holds
        // key0 alone; the two new cells make it 3 wide.
        if (lastRowCount == 1) {
            View first = createClone(pinView, sample, digitTextField,
                    klondikeTextField, textViewResIdField);
            View second = createClone(pinView, sample, digitTextField,
                    klondikeTextField, textViewResIdField);
            if (first == null || second == null) {
                return null;
            }
            rows[ROWS - 1].addView(first);
            rows[ROWS - 1].addView(second);
        }

        View[] cells = new View[CELL_COUNT];
        int index = 0;
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLUMNS; c++) {
                View cell = rows[r].getChildAt(c);
                if (findField(cell.getClass(), "mDigit") == null
                        || findField(cell.getClass(), "mDigitText") == null) {
                    XposedBridge.log(TAG + ": unexpected cell in row " + r);
                    return null;
                }
                cells[index++] = cell;
            }
        }

        // Give the last row the same horizontal spacing as the other rows.
        for (int c = 0; c < COLUMNS; c++) {
            View cell = rows[ROWS - 1].getChildAt(c);
            ViewGroup.LayoutParams oldLp = cell.getLayoutParams();
            int width = oldLp != null && oldLp.width > 0 ? oldLp.width : sampleWidth;
            int height = oldLp != null && oldLp.height > 0 ? oldLp.height : sampleHeight;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(width, height);
            if (c < COLUMNS - 1) {
                lp.rightMargin = gap;
            }
            cell.setLayoutParams(lp);
        }

        return new GridState(cells, digitField, digitTextField, klondikeTextField,
                textViewResIdField, buttonsField);
    }

    private static View createClone(ViewGroup pinView, View sample,
            Field digitTextField, Field klondikeTextField,
            Field textViewResIdField) {
        try {
            Class<?> clazz = Class.forName(
                    NUM_PAD_KEY, true, pinView.getClass().getClassLoader());
            Constructor<?> constructor = clazz.getDeclaredConstructor(
                    Context.class, AttributeSet.class);
            constructor.setAccessible(true);
            View clone = (View) constructor.newInstance(pinView.getContext(), null);

            int textViewId = textViewResIdField.getInt(sample);
            if (textViewId == 0) {
                textViewId = pinView.getResources().getIdentifier(
                        "pinEntry", "id", SYSTEMUI_PACKAGE);
            }
            textViewResIdField.setInt(clone, textViewId);

            Drawable background = sample.getBackground();
            if (background != null) {
                Drawable.ConstantState state = background.getConstantState();
                clone.setBackground(state != null
                        ? state.newDrawable(pinView.getResources())
                        : background);
            }

            TextView sampleDigit = (TextView) digitTextField.get(sample);
            TextView cloneDigit = (TextView) digitTextField.get(clone);
            cloneDigit.setTextColor(sampleDigit.getTextColors());
            TextView sampleKlondike = (TextView) klondikeTextField.get(sample);
            TextView cloneKlondike = (TextView) klondikeTextField.get(clone);
            cloneKlondike.setTextColor(sampleKlondike.getTextColors());

            clone.setId(View.generateViewId());
            return clone;
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": could not create extra cell: " + t);
            return null;
        }
    }

    private static void applyGrid(ViewGroup pinView, GridState state, Options options) {
        int[] values = new int[CELL_COUNT];
        Arrays.fill(values, -1);

        boolean repeats = options.replaceBlanksWithRepeats;
        boolean fixedHoles = false;
        int fixedFirst = -1;
        int fixedSecond = -1;

        if (repeats) {
            Random random = new Random();
            int first = random.nextInt(DIGIT_COUNT);
            int second;
            do {
                second = random.nextInt(DIGIT_COUNT);
            } while (second == first);

            List<Integer> digits = new ArrayList<>(CELL_COUNT);
            for (int d = 0; d < DIGIT_COUNT; d++) {
                digits.add(d);
            }
            digits.add(first);
            digits.add(second);
            Collections.shuffle(digits);
            for (int i = 0; i < CELL_COUNT; i++) {
                values[i] = digits.get(i);
            }
        } else {
            int first = options.blankCell1;
            int second = options.blankCell2;
            boolean validFixed = options.forceSpecificBlanks
                    && first >= 0 && first < CELL_COUNT
                    && second >= 0 && second < CELL_COUNT
                    && first != second;
            if (validFixed) {
                fixedHoles = true;
                fixedFirst = first;
                fixedSecond = second;
                List<Integer> positions = new ArrayList<>(DIGIT_COUNT);
                for (int i = 0; i < CELL_COUNT; i++) {
                    if (i != first && i != second) {
                        positions.add(i);
                    }
                }
                Collections.shuffle(positions);
                List<Integer> digits = new ArrayList<>(DIGIT_COUNT);
                for (int d = 0; d < DIGIT_COUNT; d++) {
                    digits.add(d);
                }
                Collections.shuffle(digits);
                for (int i = 0; i < DIGIT_COUNT; i++) {
                    values[positions.get(i)] = digits.get(i);
                }
            } else {
                List<Integer> order = new ArrayList<>(CELL_COUNT);
                for (int i = 0; i < CELL_COUNT; i++) {
                    order.add(i);
                }
                Collections.shuffle(order);
                List<Integer> digits = new ArrayList<>(DIGIT_COUNT);
                for (int d = 0; d < DIGIT_COUNT; d++) {
                    digits.add(d);
                }
                Collections.shuffle(digits);
                for (int i = 0; i < DIGIT_COUNT; i++) {
                    values[order.get(i)] = digits.get(i);
                }
            }
        }

        Object[] mapping = new Object[DIGIT_COUNT];
        for (int i = 0; i < CELL_COUNT; i++) {
            int digit = values[i];
            if (digit >= 0 && mapping[digit] == null) {
                mapping[digit] = state.cells[i];
            }
        }
        for (int d = 0; d < DIGIT_COUNT; d++) {
            if (mapping[d] == null) {
                XposedBridge.log(TAG + ": could not map digit " + d);
                return;
            }
        }

        Object buttonsValue;
        try {
            buttonsValue = state.buttonsField.get(pinView);
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": could not read mButtons: " + t);
            return;
        }
        if (!(buttonsValue instanceof Object[])) {
            XposedBridge.log(TAG + ": mButtons has unexpected type");
            return;
        }
        Object[] buttons = (Object[]) buttonsValue;

        for (int i = 0; i < CELL_COUNT; i++) {
            int digit = values[i];
            if (digit < 0) {
                setHole(state.cells[i], state);
            } else {
                setDigit(state.cells[i], state, digit);
            }
        }
        for (int d = 0; d < DIGIT_COUNT; d++) {
            Array.set(buttons, d, mapping[d]);
        }

        pinView.requestLayout();
        String mode;
        if (repeats) {
            mode = "repeats";
        } else if (fixedHoles) {
            mode = "fixed holes " + fixedFirst + "," + fixedSecond;
        } else {
            mode = "holes";
        }
        XposedBridge.log(TAG + ": " + mode + " " + Arrays.toString(values));
    }

    private static void setDigit(View cell, GridState state, int digit) {
        try {
            state.digitField.setInt(cell, digit);
            TextView text = (TextView) state.digitTextField.get(cell);
            text.setText(Integer.toString(digit));
            cell.setContentDescription(Integer.toString(digit));
            cell.setVisibility(View.VISIBLE);
            cell.setEnabled(true);
            cell.setClickable(true);
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": could not set digit " + digit + ": " + t);
        }
    }

    private static void setHole(View cell, GridState state) {
        try {
            state.digitField.setInt(cell, -1);
            TextView text = (TextView) state.digitTextField.get(cell);
            text.setText("");
            cell.setContentDescription("");
            cell.setVisibility(View.INVISIBLE);
            cell.setEnabled(false);
            cell.setClickable(false);
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": could not blank cell: " + t);
        }
    }

    private static Field findField(Class<?> clazz, String name) {
        for (Class<?> current = clazz; current != null; current = current.getSuperclass()) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                // Keep looking up the hierarchy.
            }
        }
        return null;
    }

    private static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }

    private static final class GridState {
        final View[] cells;
        final Field digitField;
        final Field digitTextField;
        final Field klondikeTextField;
        final Field textViewResIdField;
        final Field buttonsField;

        GridState(View[] cells, Field digitField, Field digitTextField,
                Field klondikeTextField, Field textViewResIdField, Field buttonsField) {
            this.cells = cells;
            this.digitField = digitField;
            this.digitTextField = digitTextField;
            this.klondikeTextField = klondikeTextField;
            this.textViewResIdField = textViewResIdField;
            this.buttonsField = buttonsField;
        }
    }
}
