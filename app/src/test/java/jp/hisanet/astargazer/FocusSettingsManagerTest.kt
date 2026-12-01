package jp.hisanet.astargazer

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import jp.hisanet.astargazer.util.FocusSettingsManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap

class FocusSettingsManagerTest {

    private class FakeSharedPreferences : SharedPreferences {
        val map = ConcurrentHashMap<String, Any>()

        override fun getAll(): Map<String, *> = map
        override fun getString(key: String?, defValue: String?): String? = map[key] as? String ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = defValues
        override fun getInt(key: String?, defValue: Int): Int = (map[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (map[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (map[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (map[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = map.containsKey(key)

        override fun edit(): SharedPreferences.Editor = FakeEditor(this)

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    }

    private class FakeEditor(val prefs: FakeSharedPreferences) : SharedPreferences.Editor {
        override fun putString(key: String?, value: String?): SharedPreferences.Editor { if (key != null && value != null) prefs.map[key] = value; return this }
        override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = this
        override fun putInt(key: String?, value: Int): SharedPreferences.Editor { if (key != null) prefs.map[key] = value; return this }
        override fun putLong(key: String?, value: Long): SharedPreferences.Editor { if (key != null) prefs.map[key] = value; return this }
        override fun putFloat(key: String?, value: Float): SharedPreferences.Editor { if (key != null) prefs.map[key] = value; return this }
        override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor { if (key != null) prefs.map[key] = value; return this }
        override fun remove(key: String?): SharedPreferences.Editor { if (key != null) prefs.map.remove(key); return this }
        override fun clear(): SharedPreferences.Editor { prefs.map.clear(); return this }
        override fun commit(): Boolean = true
        override fun apply() {}
    }

    private class FakeContext(val prefs: FakeSharedPreferences) : ContextWrapper(null) {
        override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = prefs
        override fun getApplicationContext(): Context = this
    }

    private lateinit var context: Context

    @Before
    fun setUp() {
        val fakePrefs = FakeSharedPreferences()
        context = FakeContext(fakePrefs)
        FocusSettingsManager.reset(context)
    }

    @Test
    fun testLoadWhenUnset() {
        assertNull(FocusSettingsManager.load(context))
    }

    @Test
    fun testSaveAndLoad() {
        val testDistance = 0.019f
        FocusSettingsManager.save(context, testDistance)

        val loaded = FocusSettingsManager.load(context)
        assertEquals(testDistance, loaded!!, 0.0001f)
    }

    @Test
    fun testReset() {
        FocusSettingsManager.save(context, 0.050f)
        FocusSettingsManager.reset(context)

        assertNull(FocusSettingsManager.load(context))
    }
}
