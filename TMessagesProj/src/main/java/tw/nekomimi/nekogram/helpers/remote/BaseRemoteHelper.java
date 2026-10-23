package tw.nekomimi.nekogram.helpers.remote;

import android.app.Activity;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.json.JSONException;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import tw.nekomimi.nekogram.NekoConfig;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.BuildConfig;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public abstract class BaseRemoteHelper {
    public static final int CHANNEL_METADATA_ID = 1471208507;
    public static final String CHANNEL_METADATA_NAME = "nagram_remote_metadata";

    protected static final SharedPreferences preferences = ApplicationLoader.applicationContext.getSharedPreferences("nekoremoteconfig", Activity.MODE_PRIVATE);

    public static final Gson GSON = new GsonBuilder().excludeFieldsWithoutExposeAnnotation().create();

    protected MessagesController getMessagesController() {
        return MessagesController.getInstance(UserConfig.selectedAccount);
    }

    protected ConnectionsManager getConnectionsManager() {
        return ConnectionsManager.getInstance(UserConfig.selectedAccount);
    }

    protected MessagesStorage getMessagesStorage() {
        return MessagesStorage.getInstance(UserConfig.selectedAccount);
    }

    protected FileLoader getFileLoader() {
        return FileLoader.getInstance(UserConfig.selectedAccount);
    }

    abstract protected void onError(String text, Delegate delegate);

    abstract protected String getTag();

    protected JSONObject getJSON() {
        var tag = getTag();
        var json = preferences.getString(tag, "");
        if (TextUtils.isEmpty(json)) {
            load();
            return null;
        }
        try {
            return new JSONObject(json);
        } catch (JSONException e) {
            FileLog.e(e);
            load();
            return null;
        }
    }

    protected void onLoadSuccess(ArrayList<JSONObject> responses, Delegate delegate) {
        var tag = getTag();
        var json = responses.size() > 0 ? responses.get(0) : null;
        if (json == null) {
            preferences.edit()
                    .remove(tag + "_update_time")
                    .remove(tag)
                    .apply();
        } else {
            preferences.edit()
                    .putLong(tag + "_update_time", System.currentTimeMillis())
                    .putString(tag, json.toString())
                    .apply();
        }
    }

    private void onGetMessageSuccess(TLObject response, Delegate delegate) {
        var tag = "#" + getTag();
        final var res = (TLRPC.messages_Messages) response;
        getMessagesController().removeDeletedMessagesFromArray(CHANNEL_METADATA_ID, res.messages);
        ArrayList<JSONObject> responses = new ArrayList<>();
        for (var message : res.messages) {
            if (TextUtils.isEmpty(message.message) || !message.message.startsWith(tag)) {
                continue;
            }
            try {
                responses.add(new JSONObject(message.message.substring(tag.length()).trim()));
            } catch (JSONException e) {
                FileLog.e(e);
            }
        }
        onLoadSuccess(responses, delegate);
    }

    public void load() {
        load(false, null);
    }

    public void load(Delegate delegate) {
        load(false, delegate);
    }

    private void load(boolean forceRefreshAccessHash, Delegate delegate) {
        var tag = "#" + getTag();
        TLRPC.TL_messages_search req = new TLRPC.TL_messages_search();
        req.limit = 10;
        req.offset_id = 0;
        req.filter = new TLRPC.TL_inputMessagesFilterEmpty();
        req.q = tag;
        req.peer = getMessagesController().getInputPeer(-CHANNEL_METADATA_ID);
        if (req.peer == null || req.peer.access_hash == 0 || forceRefreshAccessHash) {
            TLRPC.TL_contacts_resolveUsername req1 = new TLRPC.TL_contacts_resolveUsername();
            req1.username = CHANNEL_METADATA_NAME;
            getConnectionsManager().sendRequest(req1, (response1, error1) -> {
                if (error1 != null) {
                    return;
                }
                if (!(response1 instanceof TLRPC.TL_contacts_resolvedPeer)) {
                    return;
                }
                TLRPC.TL_contacts_resolvedPeer resolvedPeer = (TLRPC.TL_contacts_resolvedPeer) response1;
                getMessagesController().putUsers(resolvedPeer.users, false);
                getMessagesController().putChats(resolvedPeer.chats, false);
                getMessagesStorage().putUsersAndChats(resolvedPeer.users, resolvedPeer.chats, false, true);
                if ((resolvedPeer.chats == null || resolvedPeer.chats.size() == 0)) {
                    return;
                }
                req.peer = new TLRPC.TL_inputPeerChannel();
                req.peer.channel_id = resolvedPeer.chats.get(0).id;
                req.peer.access_hash = resolvedPeer.chats.get(0).access_hash;
                getConnectionsManager().sendRequest(req, (response, error) -> {
                    if (error == null) {
                        onGetMessageSuccess(response, delegate);
                    } else {
                        onError(error.text, delegate);
                    }
                });
            });
        } else {
            getConnectionsManager().sendRequest(req, (response, error) -> {
                if (error == null) {
                    onGetMessageSuccess(response, delegate);
                } else {
                    load(true, delegate);
                }
            });
        }
    }

    public interface Delegate {
        void onTLResponse(TLRPC.TL_help_appUpdate res, String error);
    }

    public static String getRequestExtra() {
        return " " +
                BuildConfig.VERSION_CODE +
                " " +
                BuildConfig.BUILD_TYPE +
                " " +
                LocaleController.getSystemLocaleStringIso639() +
                " " +
                NekoConfig.userMcc +
                " " +
                SharedConfig.pushString;
    }

    public static String getTextFromInlineResult(TLRPC.BotInlineResult result) {
        return result.send_message != null ? result.send_message.message : result.description;
    }

    protected static List<TLRPC.MessageEntity> parseBotAPIEntities(MessageEntity[] botEntities, boolean emojiOnly) {
        if (botEntities == null) {
            return Collections.emptyList();
        }
        return Arrays.stream(botEntities)
                .filter(e -> !emojiOnly || e.customEmojiId != null)
                .map(e -> {
                    var entity = switch (e.type) {
                        case "mention" -> new TLRPC.TL_messageEntityMention();
                        case "hashtag" -> new TLRPC.TL_messageEntityHashtag();
                        case "cashtag" -> new TLRPC.TL_messageEntityCashtag();
                        case "bot_command" -> new TLRPC.TL_messageEntityBotCommand();
                        case "url" -> new TLRPC.TL_messageEntityUrl();
                        case "email" -> new TLRPC.TL_messageEntityEmail();
                        case "phone_number" -> new TLRPC.TL_messageEntityPhone();
                        case "bold" -> new TLRPC.TL_messageEntityBold();
                        case "italic" -> new TLRPC.TL_messageEntityItalic();
                        case "underline" -> new TLRPC.TL_messageEntityUnderline();
                        case "strikethrough" -> new TLRPC.TL_messageEntityStrike();
                        case "spoiler" -> new TLRPC.TL_messageEntitySpoiler();
                        case "text_link" -> new TLRPC.TL_messageEntityTextUrl();
                        case "custom_emoji" -> {
                            var emoji = new TLRPC.TL_messageEntityCustomEmoji();
                            emoji.document_id = e.customEmojiId;
                            yield emoji;
                        }
                        default -> new TLRPC.TL_messageEntityUnknown();
                    };
                    entity.offset = e.offset;
                    entity.length = e.length;
                    entity.url = e.url;
                    return entity;
                })
                .toList();
    }

    public static class MessageEntity {
        @com.google.gson.annotations.SerializedName("type")
        @com.google.gson.annotations.Expose
        public String type;
        @com.google.gson.annotations.SerializedName("offset")
        @com.google.gson.annotations.Expose
        public Integer offset;
        @com.google.gson.annotations.SerializedName("length")
        @com.google.gson.annotations.Expose
        public Integer length;
        @com.google.gson.annotations.SerializedName("url")
        @com.google.gson.annotations.Expose
        public String url;
        @com.google.gson.annotations.SerializedName("custom_emoji_id")
        @com.google.gson.annotations.Expose
        public Long customEmojiId;
    }
}
