@file:Suppress("PackageDirectoryMismatch")

package androidx.preference

import android.content.Context
import android.widget.EditText

// The settings an extension describes, which the app shows in its own way.
public open class Preference(private val context: Context) {
    public open fun getContext(): Context = context

    private var key: String? = null
    private var title: CharSequence? = null
    private var summary: CharSequence? = null
    internal var default: Any? = null
    internal var enabled = true
    internal var visible = true
    internal var onChange: OnPreferenceChangeListener? = null
    internal var onClick: OnPreferenceClickListener? = null

    public open fun getKey(): String? = key

    public open fun setKey(value: String?) {
        key = value
    }

    public open fun getTitle(): CharSequence? = title

    public open fun setTitle(value: CharSequence?) {
        title = value
    }

    public open fun getSummary(): CharSequence? = summary

    public open fun setSummary(value: CharSequence?) {
        summary = value
    }

    public open fun setDefaultValue(value: Any?) {
        default = value
    }

    public open fun setEnabled(value: Boolean) {
        enabled = value
    }

    public open fun setVisible(value: Boolean) {
        visible = value
    }

    public open fun setOnPreferenceChangeListener(value: OnPreferenceChangeListener?) {
        onChange = value
    }

    public open fun setOnPreferenceClickListener(value: OnPreferenceClickListener?) {
        onClick = value
    }

    public interface OnPreferenceChangeListener {
        public fun onPreferenceChange(preference: Preference, value: Any?): Boolean
    }

    public interface OnPreferenceClickListener {
        public fun onPreferenceClick(preference: Preference): Boolean
    }
}

public abstract class DialogPreference(context: Context) : Preference(context) {
    private var dialogTitle: CharSequence? = null
    private var dialogMessage: CharSequence? = null

    public open fun getDialogTitle(): CharSequence? = dialogTitle

    public open fun setDialogTitle(value: CharSequence?) {
        dialogTitle = value
    }

    public open fun getDialogMessage(): CharSequence? = dialogMessage

    public open fun setDialogMessage(value: CharSequence?) {
        dialogMessage = value
    }
}

public open class EditTextPreference(context: Context) : DialogPreference(context) {
    private var text: String? = null

    public open fun getText(): String? = text

    public open fun setText(value: String?) {
        text = value
    }

    public open fun setOnBindEditTextListener(value: OnBindEditTextListener?) {}

    public interface OnBindEditTextListener {
        public fun onBindEditText(field: EditText)
    }
}

public open class ListPreference(context: Context) : Preference(context) {
    private var entries: Array<CharSequence> = emptyArray()
    private var entryValues: Array<CharSequence> = emptyArray()
    private var value: String? = null

    public open fun getEntries(): Array<CharSequence> = entries

    public open fun setEntries(value: Array<CharSequence>) {
        entries = value
    }

    public open fun getEntryValues(): Array<CharSequence> = entryValues

    public open fun setEntryValues(value: Array<CharSequence>) {
        entryValues = value
    }

    public open fun getValue(): String? = value

    public open fun setValue(value: String?) {
        this.value = value
    }

    public open fun setValueIndex(index: Int) {
        value = entryValues[index].toString()
    }

    public open fun findIndexOfValue(value: String?): Int = entryValues.indexOfFirst { it.toString() == value }
}

public open class MultiSelectListPreference(context: Context) : DialogPreference(context) {
    private var entries: Array<CharSequence> = emptyArray()
    private var entryValues: Array<CharSequence> = emptyArray()
    private var values: Set<String> = emptySet()

    public open fun getEntries(): Array<CharSequence> = entries

    public open fun setEntries(value: Array<CharSequence>) {
        entries = value
    }

    public open fun getEntryValues(): Array<CharSequence> = entryValues

    public open fun setEntryValues(value: Array<CharSequence>) {
        entryValues = value
    }

    public open fun getValues(): Set<String> = values

    public open fun setValues(value: Set<String>) {
        values = value
    }

    public open fun findIndexOfValue(value: String?): Int = entryValues.indexOfFirst { it.toString() == value }
}

public open class TwoStatePreference(context: Context) : Preference(context) {
    private var checked = false
    private var summaryOn: CharSequence? = null
    private var summaryOff: CharSequence? = null
    private var disableDependentsState = false

    public open fun isChecked(): Boolean = checked

    public open fun setChecked(value: Boolean) {
        checked = value
    }

    public open fun getSummaryOn(): CharSequence? = summaryOn

    public open fun setSummaryOn(value: CharSequence?) {
        summaryOn = value
    }

    public open fun getSummaryOff(): CharSequence? = summaryOff

    public open fun setSummaryOff(value: CharSequence?) {
        summaryOff = value
    }

    public open fun getDisableDependentsState(): Boolean = disableDependentsState

    public open fun setDisableDependentsState(value: Boolean) {
        disableDependentsState = value
    }
}

public open class CheckBoxPreference(context: Context) : TwoStatePreference(context)

public open class SwitchPreferenceCompat(context: Context) : TwoStatePreference(context)

public open class PreferenceScreen(private val context: Context) {
    internal val all = ArrayList<Preference>()

    public open fun getContext(): Context = context

    public open fun addPreference(preference: Preference): Boolean = all.add(preference)
}
