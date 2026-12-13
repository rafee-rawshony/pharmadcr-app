package com.pharmadcr.app

import android.app.Application
import com.pharmadcr.app.data.local.SessionManager
import com.pharmadcr.app.data.local.db.PharmaDcrDatabase
import com.pharmadcr.app.data.remote.PharmaDcrApi
import com.pharmadcr.app.data.remote.RetrofitClient
import com.pharmadcr.app.data.repository.DoctorRepository
import com.pharmadcr.app.data.repository.PrescriptionRepository
import com.pharmadcr.app.data.repository.SyncRepository
import com.pharmadcr.app.data.repository.VisitRepository

// Application entry point that keeps shared instances alive across screens
class PharmaDcrApp : Application() {

    lateinit var sessionManager: SessionManager
        private set

    lateinit var api: PharmaDcrApi
        private set

    lateinit var database: PharmaDcrDatabase
        private set

    lateinit var syncRepository: SyncRepository
        private set

    lateinit var visitRepository: VisitRepository
        private set

    lateinit var doctorRepository: DoctorRepository
        private set

    lateinit var prescriptionRepository: PrescriptionRepository
        private set

    override fun onCreate() {
        super.onCreate()
        sessionManager = SessionManager(applicationContext)
        api = RetrofitClient.create(sessionManager)
        database = PharmaDcrDatabase.getInstance(applicationContext)
        syncRepository = SyncRepository(
            api = api,
            masterDataDao = database.masterDataDao(),
            pendingSyncDao = database.pendingSyncDao()
        )
        visitRepository = VisitRepository(
            api = api,
            masterDataDao = database.masterDataDao(),
            pendingSyncDao = database.pendingSyncDao(),
            syncRepository = syncRepository,
            appContext = applicationContext
        )
        doctorRepository = DoctorRepository(
            api = api,
            masterDataDao = database.masterDataDao(),
            pendingSyncDao = database.pendingSyncDao(),
            syncRepository = syncRepository,
            appContext = applicationContext
        )
        prescriptionRepository = PrescriptionRepository(
            api = api,
            pendingSyncDao = database.pendingSyncDao(),
            doctorRepository = doctorRepository,
            appContext = applicationContext
        )
    }
}
