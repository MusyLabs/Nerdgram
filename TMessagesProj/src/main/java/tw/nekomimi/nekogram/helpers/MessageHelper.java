package tw.nekomimi.nekogram.helpers;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.util.Base64;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.collection.MutableLongSet;
import androidx.core.content.FileProvider;
import androidx.core.text.HtmlCompat;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BaseController;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.Emoji;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.AnimatedEmojiDrawable;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Components.ColoredImageSpan;
import org.telegram.ui.Components.Forum.ForumUtilities;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.TranscribeButton;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import tw.nekomimi.nekogram.NekoConfig;


public class MessageHelper extends BaseController {
    public MessageHelper(int num) {
        super(num);
    }

    public static String getDCLocation(int dc) {
        switch (dc) {
            case 1:
            case 3:
                return "Miami";
            case 2:
            case 4:
                return "Amsterdam";
            case 5:
                return "Singapore";
            default:
                return "Unknown";
        }
    }

    public static String getDCName(int dc) {
        switch (dc) {
            case 1:
                return "Pluto";
            case 2:
                return "Venus";
            case 3:
                return "Aurora";
            case 4:
                return "Vesta";
            case 5:
                return "Flora";
            default:
                return "Unknown";
        }
    }

    public void resetMessageContent(long dialogId, MessageObject messageObject, boolean translated) {
        resetMessageContent(dialogId, messageObject, translated, false);
    }

    public void resetMessageContent(long dialogId, MessageObject messageObject, boolean translated, boolean translating) {
        TLRPC.Message message = messageObject.messageOwner;

        MessageObject obj = new MessageObject(currentAccount, message, true, true);
        obj.messageBlocked = messageObject.messageBlocked;
        obj.translating = translating;
        obj.manually = translated;

        replaceMessagesObject(dialogId, obj);
    }

    private void replaceMessagesObject(long dialogId, MessageObject messageObject) {
        ArrayList<MessageObject> arrayList = new ArrayList<>();
        arrayList.add(messageObject);
        getNotificationCenter().postNotificationName(NotificationCenter.replaceMessagesObjects, dialogId, arrayList, false);
    }

    public void deleteUserHistoryWithSearch(BaseFragment fragment, final long dialogId) {
        deleteUserHistoryWithSearch(fragment, dialogId, 0, 0, -1, null);
    }

    private void deleteUserHistoryWithSearch(BaseFragment fragment, final long dialogId, int replyMessageId, final long mergeDialogId, int before, SearchMessagesResultCallback callback) {
        Utilities.globalQueue.postRunnable(() -> {
            ArrayList<Integer> messageIds = new ArrayList<>();
            var latch = new CountDownLatch(1);
            var peer = getMessagesController().getInputPeer(dialogId);
            var fromId = MessagesController.getInputPeer(getUserConfig().getCurrentUser());
            doSearchMessages(fragment, latch, messageIds, peer, replyMessageId, fromId, before, Integer.MAX_VALUE, 0);
            try {
                latch.await();
            } catch (Exception e) {
                FileLog.e(e);
            }
            if (!messageIds.isEmpty()) {
                ArrayList<ArrayList<Integer>> lists = new ArrayList<>();
                final int N = messageIds.size();
                for (int i = 0; i < N; i += 100) {
                    lists.add(new ArrayList<>(messageIds.subList(i, Math.min(N, i + 100))));
                }
                Runnable deleteAction = () -> {
                    for (ArrayList<Integer> list : lists) {
                        getMessagesController().deleteMessages(list, null, null, dialogId, replyMessageId, true, 0);
                    }
                };
                AndroidUtilities.runOnUIThread(callback != null ? () -> callback.run(messageIds.size(), deleteAction) : deleteAction);
            }
            if (mergeDialogId != 0) {
                deleteUserHistoryWithSearch(fragment, mergeDialogId, 0, 0, before, null);
            }
        });
    }

    private interface SearchMessagesResultCallback {
        void run(int count, Runnable deleteAction);
    }

    private void doSearchMessages(BaseFragment fragment, CountDownLatch latch, ArrayList<Integer> messageIds, TLRPC.InputPeer peer, int replyMessageId, TLRPC.InputPeer fromId, int before, int offsetId, long hash) {
        var req = new TLRPC.TL_messages_search();
        req.peer = peer;
        req.limit = 100;
        req.q = "";
        req.offset_id = offsetId;
        req.from_id = fromId;
        req.flags |= 1;
        req.filter = new TLRPC.TL_inputMessagesFilterEmpty();
        if (replyMessageId != 0) {
            req.top_msg_id = replyMessageId;
            req.flags |= 2;
        }
        req.hash = hash;
        getConnectionsManager().sendRequest(req, (response, error) -> {
            if (response instanceof TLRPC.messages_Messages res) {
                if (response instanceof TLRPC.TL_messages_messagesNotModified || res.messages.isEmpty()) {
                    latch.countDown();
                    return;
                }
                var newOffsetId = offsetId;
                for (TLRPC.Message message : res.messages) {
                    newOffsetId = Math.min(newOffsetId, message.id);
                    if (!message.out || message.post || message.date >= before) {
                        continue;
                    }
                    messageIds.add(message.id);
                }
                doSearchMessages(fragment, latch, messageIds, peer, replyMessageId, fromId, before, newOffsetId, calcMessagesHash(res.messages));
            } else {
                if (error != null) {
                    AndroidUtilities.runOnUIThread(() -> AlertsCreator.showSimpleAlert(fragment, LocaleController.getString(R.string.ErrorOccurred) + "\n" + error.text));
                }
                latch.countDown();
            }
        }, ConnectionsManager.RequestFlagFailOnServerErrors);
    }

    private long calcMessagesHash(ArrayList<TLRPC.Message> messages) {
        if (messages == null || messages.isEmpty()) {
            return 0;
        }
        long acc = 0;
        for (TLRPC.Message message : messages) {
            acc = MediaDataController.calcHash(acc, message.id);
        }
        return acc;
    }

    public static boolean isLocalCustomEmoji(TLRPC.MessageEntity entity) {
        var url = entity.url;
        return url != null && url.length() > 14 && url.startsWith("tg://emoji?id=");
    }

    @Nullable
    public static TLRPC.TL_messageEntityCustomEmoji parseLocalCustomEmoji(Spannable spannable, TLRPC.MessageEntity entity) {
        if (!isLocalCustomEmoji(entity) || spannable.length() < entity.offset + entity.length) {
            return null;
        }
        try {
            var emojiOnly = new int[1];
            var emojis = Emoji.parseEmojis(spannable.subSequence(entity.offset, entity.offset + entity.length), emojiOnly);
            if (emojiOnly[0] > 0 && emojis.size() == 1) {
                var documentId = Long.parseLong(entity.url.substring(14));
                var customEmojiEntity = new TLRPC.TL_messageEntityCustomEmoji();
                customEmojiEntity.offset = entity.offset;
                customEmojiEntity.length = entity.length;
                customEmojiEntity.document_id = documentId;
                return customEmojiEntity;
            }
        } catch (Exception e) {
            FileLog.e("Failed to parse custom emoji id: " + entity.url, e);
        }
        return null;
    }

    public static boolean canUseLocalCustomEmojis(int account) {
        return NekoConfig.localCustomEmoji && !UserConfig.getInstance(account).isPremium();
    }

    public ArrayList<TLRPC.MessageEntity> replaceCustomEmojis(long dialogId, ArrayList<TLRPC.MessageEntity> entities) {
        if (!canUseLocalCustomEmojis(currentAccount) || dialogId == getUserConfig().getClientUserId()) {
            return entities;
        }
        var set = getGroupEmojis(dialogId);
        var list = new ArrayList<TLRPC.MessageEntity>(entities.size());
        for (var entity : entities) {
            if (entity instanceof TLRPC.TL_messageEntityCustomEmoji customEmoji) {
                if (set == null || !set.contains(customEmoji.document_id)) {
                    var document = customEmoji.document == null ?
                            AnimatedEmojiDrawable.findDocument(currentAccount, customEmoji.document_id) :
                            customEmoji.document;
                    if (!MessageObject.isFreeEmoji(document)) {
                        list.add(toCustomEmojiLink(customEmoji));
                        continue;
                    }
                }
            }
            list.add(entity);
        }
        return list;
    }

    private MutableLongSet getGroupEmojis(long dialogId) {
        if (dialogId > 0) {
            return null;
        }
        var chatFull = getMessagesController().getChatFull(-dialogId);
        if (chatFull == null || chatFull.emojiset == null) {
            return null;
        }
        var groupStickerSet = getMediaDataController().getGroupStickerSetById(chatFull.emojiset);
        if (groupStickerSet == null || groupStickerSet.documents == null) {
            return null;
        }
        var documents = groupStickerSet.documents;
        var set = new MutableLongSet(documents.size());
        for (var document : documents) {
            set.add(document.id);
        }
        return set;
    }

    private static TLRPC.TL_messageEntityTextUrl toCustomEmojiLink(TLRPC.TL_messageEntityCustomEmoji entity) {
        var newEntity = new TLRPC.TL_messageEntityTextUrl();
        newEntity.offset = entity.offset;
        newEntity.length = entity.length;
        newEntity.url = "tg://emoji?id=" + entity.document_id;
        return newEntity;
    }

    public static void addFileToClipboard(File file, Runnable callback) {
        try {
            var context = ApplicationLoader.applicationContext;
            var clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            var uri = FileProvider.getUriForFile(context, ApplicationLoader.getApplicationId() + ".provider", file);
            var clip = ClipData.newUri(context.getContentResolver(), "label", uri);
            clipboard.setPrimaryClip(clip);
            callback.run();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }
}
