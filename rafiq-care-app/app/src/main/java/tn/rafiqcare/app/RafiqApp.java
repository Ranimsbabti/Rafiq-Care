package tn.rafiqcare.app;

import android.app.Application;

import tn.rafiqcare.app.data.OfflineStore;
import tn.rafiqcare.app.data.TokenStore;

public class RafiqApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        OfflineStore.init(this);
        TokenStore.init(this);
    }
}
