package m.m;

import android.Manifest;
import android.app.*;
import android.app.role.RoleManager;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.*;
import android.net.Uri;
import android.os.*;
import android.provider.Telephony;
import android.util.SparseBooleanArray;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class M extends Activity {
    ListView lv;
    ArrayAdapter<String> ad;
    final ArrayList<Long> ids = new ArrayList<>();
    final ArrayList<String> items = new ArrayList<>();
    final SimpleDateFormat df = new SimpleDateFormat("dd MMM HH:mm", Locale.US);
    boolean sel;
    final ContentObserver obs = new ContentObserver(new Handler(Looper.getMainLooper())) {
        public void onChange(boolean s) { if (!sel) load(); }
    };

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        lv = new ListView(this);
        final int p = (int) (8 * getResources().getDisplayMetrics().density);
        ad = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_activated_1, items) {
            public View getView(int pos, View cv, ViewGroup par) {
                View v = super.getView(pos, cv, par);
                v.setPadding(p * 2, p, p * 2, p);
                return v;
            }
        };
        lv.setAdapter(ad);
        lv.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE_MODAL);
        lv.setMultiChoiceModeListener(new AbsListView.MultiChoiceModeListener() {
            public void onItemCheckedStateChanged(ActionMode m, int pos, long id, boolean c) {
                m.setTitle(String.valueOf(lv.getCheckedItemCount()));
            }
            public boolean onCreateActionMode(ActionMode m, Menu menu) {
                sel = true;
                menu.add(0, 1, 0, "Del").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
                return true;
            }
            public boolean onPrepareActionMode(ActionMode m, Menu menu) { return false; }
            public boolean onActionItemClicked(ActionMode m, MenuItem item) {
                if (item.getItemId() == 1) {
                    SparseBooleanArray sp = lv.getCheckedItemPositions();
                    ContentResolver cr = getContentResolver();
                    for (int i = 0; i < sp.size(); i++) {
                        if (sp.valueAt(i)) {
                            int pos = sp.keyAt(i);
                            if (pos >= 0 && pos < ids.size()) {
                                try {
                                    cr.delete(Uri.parse("content://sms/" + ids.get(pos)), null, null);
                                } catch (Throwable ignored) {}
                            }
                        }
                    }
                    m.finish();
                    return true;
                }
                return false;
            }
            public void onDestroyActionMode(ActionMode m) {
                sel = false;
                load();
            }
        });
        setContentView(lv);
        ask();
    }

    void ask() {
        RoleManager rm = getSystemService(RoleManager.class);
        if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_SMS) && !rm.isRoleHeld(RoleManager.ROLE_SMS)) {
            startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_SMS), 1);
        } else {
            askPerm();
        }
    }

    void askPerm() {
        if (checkSelfPermission(Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS}, 2);
        }
    }

    protected void onActivityResult(int req, int res, Intent d) {
        askPerm();
        load();
    }

    public void onRequestPermissionsResult(int req, String[] p, int[] g) {
        load();
    }

    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (!sel) load();
    }

    protected void onResume() {
        super.onResume();
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) nm.cancelAll();
        try { getContentResolver().registerContentObserver(Telephony.Sms.CONTENT_URI, true, obs); } catch (Throwable ignored) {}
        if (!sel) load();
    }

    protected void onPause() {
        super.onPause();
        try { getContentResolver().unregisterContentObserver(obs); } catch (Throwable ignored) {}
    }

    void load() {
        if (checkSelfPermission(Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) return;
        ids.clear();
        items.clear();
        try (Cursor c = getContentResolver().query(
                Telephony.Sms.Inbox.CONTENT_URI,
                new String[]{"_id", "address", "body", "date"},
                null, null, "date DESC")) {
            if (c != null) {
                while (c.moveToNext()) {
                    ids.add(c.getLong(0));
                    String a = c.getString(1);
                    String t = c.getString(2);
                    items.add((a != null ? a : "") + "  " + df.format(new Date(c.getLong(3))) + "\n" + (t != null ? t : ""));
                }
            }
        } catch (Throwable ignored) {}
        ad.notifyDataSetChanged();
    }
}
