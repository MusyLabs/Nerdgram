package tw.nekomimi.nekogram;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.UserConfig;

import java.util.ArrayList;

/**
 * Tiny local store backing "spy mode" (NekoConfig.spyMode).
 *
 * Remembers which messages were deleted by their sender and keeps previous
 * versions of edited messages, so the kept data survives app restarts.
 * The messages themselves stay in the main messages database (spy mode skips
 * the normal mark-as-deleted path); this store only keeps the small
 * markers/history rows.
 *
 * Every method is crash-safe and never throws.
 */
public class SpyStore extends SQLiteOpenHelper {

    public static final int KIND_DELETED = 1;
    public static final int KIND_EDIT = 2;

    private static final int DB_VERSION = 1;
    private static final int MAX_ROWS_PER_DIALOG = 400;

    private static final SpyStore[] instances = new SpyStore[UserConfig.MAX_ACCOUNT_COUNT];

    public static class EditEntry {
        public final String text;
        public final int date;

        public EditEntry(String text, int date) {
            this.text = text;
            this.date = date;
        }
    }

    public static SpyStore getInstance(int account) {
        SpyStore store = instances[account];
        if (store == null) {
            synchronized (SpyStore.class) {
                store = instances[account];
                if (store == null) {
                    store = new SpyStore(ApplicationLoader.applicationContext, account);
                    instances[account] = store;
                }
            }
        }
        return store;
    }

    private SpyStore(Context context, int account) {
        super(context, "spystore" + account + ".db", null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS spy_events (_id INTEGER PRIMARY KEY AUTOINCREMENT, dialog_id INTEGER, mid INTEGER, kind INTEGER, text TEXT, date INTEGER)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_spy ON spy_events (dialog_id, mid, kind)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // no migrations yet
    }

    private SQLiteDatabase readable() {
        try {
            return getReadableDatabase();
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    private SQLiteDatabase writable() {
        try {
            return getWritableDatabase();
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    private static void closeQuietly(Cursor cursor) {
        if (cursor != null) {
            try {
                cursor.close();
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * Remember that a message was deleted by its sender.
     * dialogId == 0 is a wildcard marker (Telegram delete updates carry no
     * dialog for non-channel chats); it matches any dialog on lookup.
     */
    public void markDeleted(long dialogId, int mid) {
        if (mid <= 0 || isMarkedDeleted(dialogId, mid)) {
            return;
        }
        try {
            SQLiteDatabase db = writable();
            if (db == null) {
                return;
            }
            ContentValues values = new ContentValues();
            values.put("dialog_id", dialogId);
            values.put("mid", mid);
            values.put("kind", KIND_DELETED);
            values.put("date", (int) (System.currentTimeMillis() / 1000));
            db.insert("spy_events", null, values);
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    public boolean isMarkedDeleted(long dialogId, int mid) {
        if (mid <= 0) {
            return false;
        }
        Cursor cursor = null;
        try {
            SQLiteDatabase db = readable();
            if (db == null) {
                return false;
            }
            cursor = db.rawQuery("SELECT _id FROM spy_events WHERE mid = ? AND kind = ? AND (dialog_id = ? OR dialog_id = 0) LIMIT 1",
                    new String[]{String.valueOf(mid), String.valueOf(KIND_DELETED), String.valueOf(dialogId)});
            return cursor != null && cursor.moveToFirst();
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        } finally {
            closeQuietly(cursor);
        }
    }

    /**
     * Save a previous version of an edited message. Consecutive duplicates are
     * skipped and each dialog is pruned to MAX_ROWS_PER_DIALOG rows.
     */
    public void saveEditHistory(long dialogId, int mid, String text, int date) {
        if (dialogId == 0 || mid <= 0 || text == null || text.isEmpty()) {
            return;
        }
        try {
            SQLiteDatabase db = writable();
            if (db == null) {
                return;
            }
            String latest = null;
            Cursor cursor = null;
            try {
                cursor = db.rawQuery("SELECT text FROM spy_events WHERE dialog_id = ? AND mid = ? AND kind = ? ORDER BY date DESC, _id DESC LIMIT 1",
                        new String[]{String.valueOf(dialogId), String.valueOf(mid), String.valueOf(KIND_EDIT)});
                if (cursor != null && cursor.moveToFirst()) {
                    latest = cursor.getString(0);
                }
            } finally {
                closeQuietly(cursor);
            }
            if (text.equals(latest)) {
                return;
            }
            ContentValues values = new ContentValues();
            values.put("dialog_id", dialogId);
            values.put("mid", mid);
            values.put("kind", KIND_EDIT);
            values.put("text", text);
            values.put("date", date);
            db.insert("spy_events", null, values);
            db.execSQL("DELETE FROM spy_events WHERE dialog_id = ? AND _id NOT IN (SELECT _id FROM spy_events WHERE dialog_id = ? ORDER BY date DESC, _id DESC LIMIT " + MAX_ROWS_PER_DIALOG + ")",
                    new String[]{String.valueOf(dialogId), String.valueOf(dialogId)});
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    public boolean hasEditHistory(long dialogId, int mid) {
        if (dialogId == 0 || mid <= 0) {
            return false;
        }
        Cursor cursor = null;
        try {
            SQLiteDatabase db = readable();
            if (db == null) {
                return false;
            }
            cursor = db.rawQuery("SELECT _id FROM spy_events WHERE dialog_id = ? AND mid = ? AND kind = ? LIMIT 1",
                    new String[]{String.valueOf(dialogId), String.valueOf(mid), String.valueOf(KIND_EDIT)});
            return cursor != null && cursor.moveToFirst();
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        } finally {
            closeQuietly(cursor);
        }
    }

    /** Previous versions of a message, oldest first. */
    public ArrayList<EditEntry> getEditHistory(long dialogId, int mid) {
        ArrayList<EditEntry> result = new ArrayList<>();
        if (dialogId == 0 || mid <= 0) {
            return result;
        }
        Cursor cursor = null;
        try {
            SQLiteDatabase db = readable();
            if (db == null) {
                return result;
            }
            cursor = db.rawQuery("SELECT text, date FROM spy_events WHERE dialog_id = ? AND mid = ? AND kind = ? ORDER BY date ASC, _id ASC",
                    new String[]{String.valueOf(dialogId), String.valueOf(mid), String.valueOf(KIND_EDIT)});
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    String text = cursor.getString(0);
                    int date = cursor.getInt(1);
                    if (text != null) {
                        result.add(new EditEntry(text, date));
                    }
                }
            }
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            closeQuietly(cursor);
        }
        return result;
    }
}
