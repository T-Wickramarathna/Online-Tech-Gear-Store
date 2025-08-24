package lk.javainstitute.technestadmin;

import android.app.Application;
import com.cloudinary.android.MediaManager;
import java.util.HashMap;
import java.util.Map;

public class MyApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();

        // Cloudinary Configuration
        Map<String, Object> config = new HashMap<>();
        config.put("cloud_name", "dlsqo6zep");
        config.put("api_key", "117721748155151");
        config.put("api_secret", "sR40W9J5rDvcTnSnDllfuxYdH_g");

        // Initialize Cloudinary
        MediaManager.init(this, config);
    }
}
