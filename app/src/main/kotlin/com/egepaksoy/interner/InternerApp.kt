package com.egepaksoy.interner

import android.app.Application
import com.egepaksoy.interner.data.AppDatabase
import com.egepaksoy.interner.widget.Widgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class InternerApp : Application() {
    val db: AppDatabase by lazy {
        AppDatabase.build(this)
    }

    override fun onCreate() {
        super.onCreate()
        // Kayıtlar, vardiyalar ya da staj bilgileri her değiştiğinde ana ekran widget'larını güncelle.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val dao = db.dao()
            dao.normalizeAircraftValues()
            combine(dao.entries(), dao.internship(), dao.shifts()) { _, _, _ -> }
                .drop(1) // ilk değer mevcut durumdur, değişiklik değil
                .collect { Widgets.updateAll(this@InternerApp) }
        }
    }
}
