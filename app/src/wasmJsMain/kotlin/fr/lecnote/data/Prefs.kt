package fr.lecnote.data

import fr.lecnote.platform.Storage

/** Équivalent minimal des SharedPreferences Android, sur localStorage. */
class Prefs(private val name: String) {
    private fun k(key: String) = "$name.$key"
    fun getString(key: String, def: String?): String? = Storage.get(k(key)) ?: def
    fun getInt(key: String, def: Int): Int = Storage.get(k(key))?.toIntOrNull() ?: def
    fun getFloat(key: String, def: Float): Float = Storage.get(k(key))?.toFloatOrNull() ?: def
    fun getBoolean(key: String, def: Boolean): Boolean = Storage.get(k(key))?.toBooleanStrictOrNull() ?: def

    fun edit() = Editor()

    inner class Editor {
        private val values = LinkedHashMap<String, String>()
        fun putString(key: String, v: String) = apply { values[key] = v }
        fun putInt(key: String, v: Int) = apply { values[key] = v.toString() }
        fun putFloat(key: String, v: Float) = apply { values[key] = v.toString() }
        fun putBoolean(key: String, v: Boolean) = apply { values[key] = v.toString() }
        fun apply() { values.forEach { (key, v) -> Storage.set(k(key), v) } }
    }
}
