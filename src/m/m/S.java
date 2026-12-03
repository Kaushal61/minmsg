package m.m;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

public class S extends Service {
    public IBinder onBind(Intent i) { return null; }
    public int onStartCommand(Intent i, int f, int id) { stopSelf(id); return START_NOT_STICKY; }
}
