package com.timecapsule.app.di;

import android.content.Context;
import com.timecapsule.app.data.local.DraftDao;
import com.timecapsule.app.data.local.TimeCapsuleDbHelper;
import com.timecapsule.app.data.remote.SessionManager;
import com.timecapsule.app.data.remote.SupabaseClient;
import com.timecapsule.app.data.repository.AuthRepository;
import com.timecapsule.app.data.repository.DraftRepository;
import com.timecapsule.app.data.repository.MemoryRepository;
import com.timecapsule.app.location.LocationHelper;
import com.timecapsule.app.utils.PrefsManager;

public final class ServiceLocator {
    private static volatile ServiceLocator instance;

    private final SessionManager sessionManager;
    private final SupabaseClient supabaseClient;
    private final AuthRepository authRepository;
    private final MemoryRepository memoryRepository;
    private final DraftRepository draftRepository;
    private final LocationHelper locationHelper;
    private final PrefsManager prefsManager;

    private ServiceLocator(Context context) {
        Context appContext = context.getApplicationContext();
        this.sessionManager = new SessionManager(appContext);
        this.supabaseClient = new SupabaseClient(sessionManager);
        this.authRepository = new AuthRepository(supabaseClient);
        this.memoryRepository = new MemoryRepository(appContext, supabaseClient, authRepository);
        TimeCapsuleDbHelper dbHelper = new TimeCapsuleDbHelper(appContext);
        this.draftRepository = new DraftRepository(new DraftDao(dbHelper), memoryRepository);
        this.locationHelper = new LocationHelper(appContext);
        this.prefsManager = new PrefsManager(appContext);
    }

    public static void init(Context context) {
        if (instance == null) {
            synchronized (ServiceLocator.class) {
                if (instance == null) {
                    instance = new ServiceLocator(context);
                }
            }
        }
    }

    public static ServiceLocator getInstance() {
        if (instance == null) {
            throw new IllegalStateException("ServiceLocator.init(context) must be called in Application.onCreate().");
        }
        return instance;
    }

    public AuthRepository getAuthRepository() { return authRepository; }
    public MemoryRepository getMemoryRepository() { return memoryRepository; }
    public DraftRepository getDraftRepository() { return draftRepository; }
    public LocationHelper getLocationHelper() { return locationHelper; }
    public PrefsManager getPrefsManager() { return prefsManager; }
}
