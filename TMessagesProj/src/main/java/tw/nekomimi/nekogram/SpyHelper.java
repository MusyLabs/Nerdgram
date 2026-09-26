package tw.nekomimi.nekogram;

import android.content.Context;
import android.text.TextUtils;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;

import java.util.ArrayList;

/**
 * Small glue helpers for "spy mode" (NekoConfig.spyMode): deleted/edited
 * message recovery.
 *
 * Every method checks the spyMode flag itself and is null-safe, so call sites
 * stay minimal. When the toggle is OFF these are all no-ops and behavior is
 * exactly the old behavior.
 */
public class SpyHelper {

    /** Text used to compare message versions (message text or media caption). */
    public static String getContentText(MessageObject object) {
        if (object == null || object.messageOwner == null) {
            return "";
        }
        String text = object.messageOwner.message;
        if (TextUtils.isEmpty(text) && object.caption != null) {
            text = object.caption.toString();
        }
        return text == null ? "" : text;
    }

    /**
     * Called when a message object is replaced by a newer version (edit
     * update). If the visible text changed, the previous version is saved into
     * SpyStore and the new object is flagged so the UI can show an
     * edit-history affordance.
     */
    public static void checkEditHistory(int currentAccount, MessageObject oldObject, MessageObject newObject) {
        if (!NekoConfig.spyMode.Bool() || oldObject == null || newObject == null || oldObject == newObject) {
            return;
        }
        try {
            String oldText = getContentText(oldObject);
            String newText = getContentText(newObject);
            if (oldText.isEmpty() || oldText.equals(newText)) {
                return;
            }
            long dialogId = newObject.getDialogId();
            int mid = newObject.getId();
            if (dialogId == 0 || mid <= 0) {
                return;
            }
            int date = oldObject.messageOwner != null ? oldObject.messageOwner.date : 0;
            SpyStore.getInstance(currentAccount).saveEditHistory(dialogId, mid, oldText, date);
            newObject.spyEdited = true;
            newObject.spyDeleted = newObject.spyDeleted || oldObject.spyDeleted;
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    /**
     * Re-applies spy flags to freshly loaded message objects (e.g. chat
     * opened after an app restart), based on the persisted SpyStore state.
     */
    public static void applySpyFlags(int currentAccount, ArrayList<MessageObject> messages) {
        if (!NekoConfig.spyMode.Bool() || messages == null || messages.isEmpty()) {
            return;
        }
        try {
            SpyStore store = SpyStore.getInstance(currentAccount);
            for (int i = 0, n = messages.size(); i < n; i++) {
                MessageObject object = messages.get(i);
                if (object == null || object.getId() <= 0) {
                    continue;
                }
                long dialogId = object.getDialogId();
                if (!object.spyDeleted && store.isMarkedDeleted(dialogId, object.getId())) {
                    object.spyDeleted = true;
                }
                if (dialogId != 0 && !object.spyEdited && store.hasEditHistory(dialogId, object.getId())) {
                    object.spyEdited = true;
                }
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    /** Shows a dialog with the saved previous versions of a message. */
    public static void showEditHistoryDialog(Context context, int currentAccount, MessageObject messageObject) {
        if (context == null || messageObject == null) {
            return;
        }
        try {
            ArrayList<SpyStore.EditEntry> history = SpyStore.getInstance(currentAccount)
                    .getEditHistory(messageObject.getDialogId(), messageObject.getId());
            StringBuilder sb = new StringBuilder();
            if (history.isEmpty()) {
                sb.append(LocaleController.getString("SpyNoEditHistory"));
            } else {
                for (int i = history.size() - 1; i >= 0; i--) {
                    SpyStore.EditEntry entry = history.get(i);
                    if (sb.length() > 0) {
                        sb.append("\n\n\u2014\u2014\u2014\u2014\u2014\u2014\u2014\u2014\u2014\u2014\n\n");
                    }
                    if (entry.date > 0) {
                        sb.append(LocaleController.getInstance().getFormatterDay().format((long) entry.date * 1000));
                        sb.append("\n");
                    }
                    sb.append(entry.text);
                }
            }
            new AlertDialog.Builder(context)
                    .setTitle(LocaleController.getString("SpyViewEditHistory"))
                    .setMessage(sb.toString())
                    .setPositiveButton(LocaleController.getString(R.string.OK), null)
                    .show();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }
}
