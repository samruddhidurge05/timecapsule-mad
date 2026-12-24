package com.timecapsule.app;

import android.app.Application;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.utils.NotificationHelper;

public class TimeCapsuleApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        NotificationHelper.createChannel(this);
        ServiceLocator.init(this);
    }
}
