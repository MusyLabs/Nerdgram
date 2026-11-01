package tw.nekomimi.nekogram;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.SharedPreferences;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildVars;

import java.io.ByteArrayInputStream;
import java.io.ObjectInputStream;
import java.util.ArrayList;
import java.util.Collections;
import android.util.Base64;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

import tw.nekomimi.nekogram.config.ConfigItem;
import tw.nekomimi.nekogram.helpers.AnalyticsHelper;
import tw.nekomimi.nekogram.helpers.CloudSettingsHelper;
import tw.nekomimi.nekogram.helpers.LensHelper;
import ir.pouyatx.nerdgram.NkmrConfig;
import ir.pouyatx.nerdgram.NaConfig;
import tw.nekomimi.nekogram.translator.TranslatorApps;

import static tw.nekomimi.nekogram.config.ConfigItem.*;

@SuppressLint("ApplySharedPref")
public class NekoConfig {

    public static final SharedPreferences preferences = NkmrConfig.preferences;
    public static final Object sync = new Object();
    public static boolean sendReadMessagePackets;
    public static boolean sendOnlinePackets;
    public static boolean sendOfflineAfterOnline;
    public static boolean sendUploadProgress;
    public static boolean sendReadStoryPackets;
    public static boolean markReadAfterSend;
    public static final String channelAliasPrefix = "channelAliasPrefix_";

    private static boolean configLoaded = false;
    private static final ArrayList<ConfigItem> configs = new ArrayList<>();
    public static final ArrayList<DatacenterInfo> datacenterInfos = new ArrayList<>(5);

    // Configs
    public static ConfigItem migrate = addConfig("NekoConfigMigrate", configTypeBool, false);
    public static ConfigItem largeAvatarInDrawer = addConfig("AvatarAsBackground", configTypeInt, 0); // 0:TG Default 1:NekoX Default 2:Large Avatar
    public static ConfigItem unreadBadgeOnBackButton = addConfig("unreadBadgeOnBackButton", configTypeBool, false);
//    public static ConfigItem customPublicProxyIP = addConfig("customPublicProxyIP", configTypeString, "");
    public static ConfigItem update_download_soucre = addConfig("update_download_soucre", configTypeInt, 0); // 0: Github 1: Channel 2:CDNDrive, removed
    public static ConfigItem useCustomEmoji = addConfig("useCustomEmoji", configTypeBool, false);
    public static ConfigItem repeatConfirm = addConfig("repeatConfirm", configTypeBool, false);
    public static ConfigItem disableInstantCamera = addConfig("DisableInstantCamera", configTypeBool, false);
    public static ConfigItem showSeconds = addConfig("showSeconds", configTypeBool, false);

    public static ConfigItem enablePublicProxy = addConfig("enablePublicProxy", configTypeBool, true);
    public static ConfigItem autoUpdateSubInfo = addConfig("autoUpdateSubInfo", configTypeBool, true);
    public static ConfigItem lastUpdateCheckTime = addConfig("lastUpdateCheckTime", configTypeLong, 0L);

    // From NekoConfig
//    public static ConfigItem useIPv6 = addConfig("IPv6", configTypeBool, false);
    public static ConfigItem hidePhone = addConfig("HidePhone", configTypeBool, true);
    public static ConfigItem ignoreBlocked = addConfig("IgnoreBlocked", configTypeBool, false);
    public static ConfigItem tabletMode = addConfig("TabletMode", configTypeInt, 0);
    public static ConfigItem inappCamera = addConfig("DebugMenuEnableCamera", configTypeBool, true); // fake
    public static ConfigItem smoothKeyboard = addConfig("DebugMenuEnableSmoothKeyboard", configTypeBool, false);// fake

    public static ConfigItem typeface = addConfig("TypefaceUseDefault", configTypeBool, false);
    public static ConfigItem vazirmatnFont = addConfig("VazirmatnFont", configTypeBool, true);
    public static ConfigItem nameOrder = addConfig("NameOrder", configTypeInt, 1);
    public static ConfigItem mapPreviewProvider = addConfig("MapPreviewProvider", configTypeInt, 0);
    public static ConfigItem transparentStatusBar = addConfig("TransparentStatusBar", configTypeBool, true);
    public static ConfigItem forceBlurInChat = addConfig("forceBlurInChat", configTypeBool, false);
    public static ConfigItem chatBlueAlphaValue = addConfig("forceBlurInChatAlphaValue", configTypeInt, 127);
    public static ConfigItem hideProxySponsorChannel = addConfig("HideProxySponsorChannel", configTypeBool, true);
    public static ConfigItem showAddToSavedMessages = addConfig("showAddToSavedMessages", configTypeBool, true);
    public static ConfigItem showReport = addConfig("showReport", configTypeBool, true);
    public static ConfigItem showViewHistory = addConfig("showViewHistory", configTypeBool, true);
    public static ConfigItem showAdminActions = addConfig("showAdminActions", configTypeBool, true);
    public static ConfigItem showChangePermissions = addConfig("showChangePermissions", configTypeBool, true);
    public static ConfigItem showDeleteDownloadedFile = addConfig("showDeleteDownloadedFile", configTypeBool, true);
    public static ConfigItem showMessageDetails = addConfig("showMessageDetails", configTypeBool, true);
    public static ConfigItem showTranslate = addConfig("showTranslate", configTypeBool, true);
    public static ConfigItem showRepeat = addConfig("showRepeat", configTypeBool, true);
    public static ConfigItem showShareMessages = addConfig("showShareMessages", configTypeBool, true);
    public static ConfigItem showMessageHide = addConfig("showMessageHide", configTypeBool, true);

    public static ConfigItem eventType = addConfig("eventType", configTypeInt, 0);
    public static ConfigItem actionBarDecoration = addConfig("ActionBarDecoration", configTypeInt, 0);
    public static ConfigItem newYear = addConfig("ChristmasHat", configTypeBool, false);
    public static ConfigItem stickerSize = addConfig("stickerSize", configTypeFloat, 14.0f);
    public static ConfigItem unlimitedFavedStickers = addConfig("UnlimitedFavoredStickers", configTypeBool, false);
    public static ConfigItem unlimitedPinnedDialogs = addConfig("UnlimitedPinnedDialogs", configTypeBool, false);
    public static ConfigItem disablePhotoSideAction = addConfig("DisablePhotoViewerSideAction", configTypeBool, false);
    public static ConfigItem openArchiveOnPull = addConfig("OpenArchiveOnPull", configTypeBool, false);
    public static ConfigItem disablePullDownSearch = addConfig("DisablePullDownSearch", configTypeBool, false);
    public static ConfigItem hideKeyboardOnChatScroll = addConfig("HideKeyboardOnChatScroll", configTypeBool, false);
    public static ConfigItem avatarBackgroundBlur = addConfig("BlurAvatarBackground", configTypeBool, false);
    public static ConfigItem avatarBackgroundDarken = addConfig("DarkenAvatarBackground", configTypeBool, false);
    public static ConfigItem useSystemEmoji = addConfig("EmojiUseDefault", configTypeBool, false);
    public static ConfigItem rearVideoMessages = addConfig("RearVideoMessages", configTypeBool, false);
    public static ConfigItem hideAllTab = addConfig("HideAllTab", configTypeBool, false);
//    public static ConfigItem pressTitleToOpenAllChats = addConfig("pressTitleToOpenAllChats", configTypeBool, false);

    public static ConfigItem disableChatAction = addConfig("DisableChatAction", configTypeBool, true);
    public static ConfigItem sortByUnread = addConfig("sort_by_unread", configTypeBool, false);
    public static ConfigItem sortByUnmuted = addConfig("sort_by_unmuted", configTypeBool, true);
    public static ConfigItem sortByUser = addConfig("sort_by_user", configTypeBool, true);
    public static ConfigItem sortByContacts = addConfig("sort_by_contacts", configTypeBool, true);

    public static ConfigItem disableUndo = addConfig("DisableUndo", configTypeBool, false);

    public static ConfigItem filterUsers = addConfig("filter_users", configTypeBool, true);
    public static ConfigItem filterContacts = addConfig("filter_contacts", configTypeBool, true);
    public static ConfigItem filterGroups = addConfig("filter_groups", configTypeBool, true);
    public static ConfigItem filterChannels = addConfig("filter_channels", configTypeBool, true);
    public static ConfigItem filterBots = addConfig("filter_bots", configTypeBool, true);
    public static ConfigItem filterAdmins = addConfig("filter_admins", configTypeBool, true);
    public static ConfigItem filterUnmuted = addConfig("filter_unmuted", configTypeBool, true);
    public static ConfigItem filterUnread = addConfig("filter_unread", configTypeBool, true);
    public static ConfigItem filterUnmutedAndUnread = addConfig("filter_unmuted_and_unread", configTypeBool, true);

    public static ConfigItem disableSystemAccount = addConfig("DisableSystemAccount", configTypeBool, false);
//    public static ConfigItem disableProxyWhenVpnEnabled = addConfig("DisableProxyWhenVpnEnabled", configTypeBool, false);
    public static ConfigItem skipOpenLinkConfirm = addConfig("SkipOpenLinkConfirm", configTypeBool, false);

    public static ConfigItem ignoreMutedCount = addConfig("IgnoreMutedCount", configTypeBool, true);
//    public static ConfigItem useDefaultTheme = addConfig("UseDefaultTheme", configTypeBool, false);
    public static ConfigItem showIdAndDc = addConfig("ShowIdAndDc", configTypeBool, true);

    public static ConfigItem cachePath = addConfig("cache_path", configTypeString, "");
    public static ConfigItem customSavePath = addConfig("customSavePath", configTypeString, "Nerdgram");

    public static ConfigItem translationProvider = addConfig("translationProvider", configTypeInt, 1);
    public static ConfigItem translateToLang = addConfig("TransToLang", configTypeString, ""); // "" -> translate to current language (MessageTrans.kt & Translator.kt)
    public static ConfigItem translateInputLang = addConfig("TransInputToLang", configTypeString, "en");
    public static ConfigItem useTelegramTranslateInChat = addConfig("useTelegramTranslateInChat", configTypeBool, false);
    public static ConfigItem googleCloudTranslateKey = addConfig("GoogleCloudTransKey", configTypeString, "");


    public static ConfigItem disableNotificationBubbles = addConfig("disableNotificationBubbles", configTypeBool, false);

    public static ConfigItem ccToLang = addConfig("opencc_to_lang", configTypeString, "");
    public static ConfigItem ccInputLang = addConfig("opencc_input_to_lang", configTypeString, "");

    public static ConfigItem tabsTitleType = addConfig("TabTitleType", configTypeInt, NekoXConfig.TITLE_TYPE_TEXT);
    public static ConfigItem confirmAVMessage = addConfig("ConfirmAVMessage", configTypeBool, false);
    public static ConfigItem askBeforeCall = addConfig("AskBeforeCalling", configTypeBool, false);
    public static ConfigItem disableNumberRounding = addConfig("DisableNumberRounding", configTypeBool, true);

    public static ConfigItem useSystemDNS = addConfig("useSystemDNS", configTypeBool, false);
    public static ConfigItem customDoH = addConfig("customDoH", configTypeString, "");

    public static ConfigItem disableAppBarShadow = addConfig("DisableAppBarShadow", configTypeBool, false);
    public static ConfigItem mediaPreview = addConfig("MediaPreview", configTypeBool, true);

    public static ConfigItem proxyAutoSwitch = addConfig("ProxyAutoSwitch", configTypeBool, false);

    public static ConfigItem usePersianCalendar = addConfig("UsePersiancalendar", configTypeBool, false);
    public static ConfigItem displayPersianCalendarByLatin = addConfig("DisplayPersianCalendarByLatin", configTypeBool, false);
    public static ConfigItem openPGPApp = addConfig("OpenPGPApp", configTypeString, "");
    public static ConfigItem openPGPKeyId = addConfig("OpenPGPKey", configTypeLong, 0L);

    public static ConfigItem disableVibration = addConfig("DisableVibration", configTypeBool, false);
    public static ConfigItem autoPauseVideo = addConfig("AutoPauseVideo", configTypeBool, true);
    public static ConfigItem disableProximityEvents = addConfig("DisableProximityEvents", configTypeBool, false);

    public static ConfigItem ignoreContentRestrictions = addConfig("ignoreContentRestrictions", configTypeBool, true);
    public static ConfigItem useChatAttachMediaMenu = addConfig("UseChatAttachEnterMenu", configTypeBool, true);
    public static ConfigItem disableLinkPreviewByDefault = addConfig("DisableLinkPreviewByDefault", configTypeBool, false);
    public static ConfigItem sendCommentAfterForward = addConfig("SendCommentAfterForward", configTypeBool, true);
    public static ConfigItem restrictedResendAsNewMessage = addConfig("RestrictedResendAsNewMessage", configTypeBool, false);
//    public static ConfigItem increaseVoiceMessageQuality = addConfig("IncreaseVoiceMessageQuality", configTypeBool, true);
//    public static ConfigItem disableTrending = addConfig("DisableTrending", configTypeBool, true);
    public static ConfigItem dontSendGreetingSticker = addConfig("DontSendGreetingSticker", configTypeBool, true);
    public static ConfigItem hideTimeForSticker = addConfig("HideTimeForSticker", configTypeBool, false);
    public static ConfigItem takeGIFasVideo = addConfig("TakeGIFasVideo", configTypeBool, false);
    public static ConfigItem maxRecentStickerCount = addConfig("maxRecentStickerCount", configTypeInt, 20);
    public static ConfigItem disableSwipeToNext = addConfig("disableSwipeToNextChannel", configTypeBool, true);
    public static ConfigItem disableRemoteEmojiInteractions = addConfig("disableRemoteEmojiInteractions", configTypeBool, true);
    public static ConfigItem disableChoosingSticker = addConfig("disableChoosingSticker", configTypeBool, false);
    public static ConfigItem hideGroupSticker = addConfig("hideGroupSticker", configTypeBool, false);
    public static ConfigItem disablePremiumStickerAnimation = addConfig("disablePremiumStickerAnimation", configTypeBool, false);
    public static ConfigItem hideSponsoredMessage = addConfig("hideSponsoredMessage", configTypeBool, true);
    public static ConfigItem spyMode = addConfig("spyMode", configTypeBool, true);
    public static ConfigItem rememberAllBackMessages = addConfig("rememberAllBackMessages", configTypeBool, false);
    public static ConfigItem hideSendAsChannel = addConfig("hideSendAsChannel", configTypeBool, false);
    public static ConfigItem showSpoilersDirectly = addConfig("showSpoilersDirectly", configTypeBool, false);
    public static ConfigItem reactions = addConfig("reactions", configTypeInt, 0);
    public static ConfigItem disableReactionsWhenSelecting = addConfig("disableReactionsWhenSelecting", configTypeBool, true);
    public static ConfigItem showBottomActionsWhenSelecting = addConfig("showBottomActionsWhenSelecting", configTypeBool, true);

    public static ConfigItem labelChannelUser = addConfig("labelChannelUser", configTypeBool, false);
    public static ConfigItem channelAlias = addConfig("channelAlias", configTypeBool, false);

    public static ConfigItem disableAutoDownloadingWin32Executable = addConfig("Win32ExecutableFiles", configTypeBool, true);
    public static ConfigItem disableAutoDownloadingArchive = addConfig("ArchiveFiles", configTypeBool, true);

    public static ConfigItem enableStickerPin = addConfig("EnableStickerPin", configTypeBool, false);
    public static ConfigItem useMediaStreamInVoip = addConfig("UseMediaStreamInVoip", configTypeBool, false);
    public static ConfigItem customAudioBitrate = addConfig("customAudioBitrate", configTypeInt, 32);
    public static ConfigItem disableGroupVoipAudioProcessing = addConfig("disableGroupVoipAudioProcessing", configTypeBool, false);
    public static ConfigItem enhancedFileLoader = addConfig("enhancedFileLoader", configTypeBool, false);
    public static ConfigItem useOSMDroidMap = addConfig("useOSMDroidMap", configTypeBool, false);
    public static ConfigItem mapDriftingFixForGoogleMaps = addConfig("mapDriftingFixForGoogleMaps", configTypeBool, true);

    // priv branch changes
    public static ConfigItem localPremium = addConfig("localPremium", configTypeBool, true);
    // Nerdgram: one-time restore marker (see checkMigrate below).
    public static ConfigItem localPremiumRestored = addConfig("localPremiumRestored", configTypeBool, false);
    // Nerdgram: one-time restore marker for DisableFlagSecure (see checkMigrate below).
    public static ConfigItem disableFlagSecureRestored = addConfig("disableFlagSecureRestored", configTypeBool, false);

    public static ConfigItem localeToDBC = addConfig("LocaleToDBC", configTypeBool, false);
    //TODO: refactor

    public static final int TITLE_TYPE_TEXT = 0;
    public static final int TITLE_TYPE_ICON = 1;
    public static final int TITLE_TYPE_MIX = 2;

    public static final int ID_TYPE_HIDDEN = 0;
    public static final int ID_TYPE_API = 1;
    public static final int ID_TYPE_BOTAPI = 2;

    public static final int TRANS_TYPE_NEKO = 0;
    public static final int TRANS_TYPE_TG = 1;
    public static final int TRANS_TYPE_EXTERNAL = 2;

    public static final int DOUBLE_TAP_ACTION_NONE = 0;
    public static final int DOUBLE_TAP_ACTION_REACTION = 1;
    public static final int DOUBLE_TAP_ACTION_TRANSLATE = 2;
    public static final int DOUBLE_TAP_ACTION_REPLY = 3;
    public static final int DOUBLE_TAP_ACTION_SAVE = 4;
    public static final int DOUBLE_TAP_ACTION_REPEAT = 5;
    public static final int DOUBLE_TAP_ACTION_EDIT = 6;

    public static final int TABLET_AUTO = 0;
    public static final int TABLET_ENABLE = 1;
    public static final int TABLET_DISABLE = 2;

    public static final int BOOST_NONE = 0;
    public static final int BOOST_AVERAGE = 1;
    public static final int BOOST_EXTREME = 2;

    public static final int TRANSCRIBE_AUTO = 0;
    public static final int TRANSCRIBE_PREMIUM = 1;
    public static final int TRANSCRIBE_WORKERSAI = 2;

    public static final int CAMERA_FRONT = 0;
    public static final int CAMERA_REAR = 1;
    public static final int CAMERA_ASK = 2;


    public static int cameraInVideoMessages = CAMERA_FRONT;
    public static int doubleTapInAction = DOUBLE_TAP_ACTION_REACTION;
    public static int doubleTapOutAction = DOUBLE_TAP_ACTION_REACTION;
    public static int downloadSpeedBoost = BOOST_NONE;
    public static int idType = ID_TYPE_API;
    public static int maxRecentStickers = 20;
    public static int transcribeProvider = TRANSCRIBE_PREMIUM;
    public static int transType = TRANS_TYPE_NEKO;


    public static boolean accentAsNotificationColor = false;
    public static boolean autoInlineBot = false;
    public static boolean autoTranslate = true;
    public static boolean bottomFilterTabs = false;
    public static boolean disableGreetingSticker = false;
    public static boolean disableJumpToNextChannel = false;
    public static boolean disableMarkdownByDefault = false;
    public static boolean disableVoiceMessageAutoPlay = false;
    public static boolean forceFontWeightFallback = false;
    public static boolean forceHttpStreaming = false;
    public static boolean formatTimeWithSeconds = false;
    public static boolean gooeyAvatarAnimation = true;
    public static boolean hideBottomNavigationBar = false;
    public static boolean hideChannelBottomButtons = false;
    public static boolean hideStories = false;
    public static boolean hideTimeOnSticker = false;
    public static boolean ignoreContentRestriction = false;
    public static boolean keepFormatting = true;
    public static boolean localCustomEmoji = false;
    public static boolean mapDriftingFix = false;
    public static boolean markdownParseLinks = true;
    public static boolean minimizedStickerCreator = false;
    public static boolean miniSenderAvatar = false;
    public static boolean newMarkdownParser = true;
    public static boolean predictiveBackAnimation = true;
    public static boolean preferIPv6 = false;
    public static boolean preferOriginalQuality = false;
    public static boolean quickForward = false;
    public static boolean reducedColors = false;
    public static boolean shouldNOTTrustMe = false;
    public static boolean showCopyPhoto = false;
    public static boolean showNoQuoteForward = false;
    public static boolean showOpenIn = false;
    public static boolean showOriginal = true;
    public static boolean showPrPr = false;
    public static boolean showQrCode = false;
    public static boolean showRPCError = false;
    public static boolean showSetReminder = false;
    public static boolean showTimeHint = false;
    public static boolean silenceNonContacts = false;
    public static boolean strokeOnViews = true;
    public static boolean tryToOpenAllLinksInIV = false;
    public static boolean unmuteVideosWithVolumeButtons = true;
    public static boolean voiceEnhancements = false;

    public static String cfAccountID = "";
    public static String cfApiToken = "";
    public static String externalTranslationProvider;
    public static String translationTarget = "app";

    public static Set<String> restrictedLanguages;

    public static int userMcc = 0;

    private static final SharedPreferences.OnSharedPreferenceChangeListener listener = (preferences, key) -> {
        var map = new HashMap<String, String>(1);
        map.put("key", key);
        AnalyticsHelper.trackEvent("neko_config_changed", map);

        CloudSettingsHelper.getInstance().doAutoSync();
    };

    static {
        loadConfig(false);
        checkMigrate(false);
    }

    public static ConfigItem addConfig(String k, int t, Object d) {
        ConfigItem a = new ConfigItem(k, t, d);
        configs.add(a);
        return a;
    }

    public static void loadConfig(boolean force) {
        synchronized (sync) {
            if (configLoaded && !force) {
                return;
            }
            for (int i = 0; i < configs.size(); i++) {
                ConfigItem o = configs.get(i);

                if (o.type == configTypeBool) {
                    o.value = preferences.getBoolean(o.key, (boolean) o.defaultValue);
                }
                if (o.type == configTypeInt) {
                    o.value = preferences.getInt(o.key, (int) o.defaultValue);
                }
                if (o.type == configTypeLong) {
                    o.value = preferences.getLong(o.key, (Long) o.defaultValue);
                }
                if (o.type == configTypeFloat) {
                    o.value = preferences.getFloat(o.key, (Float) o.defaultValue);
                }
                if (o.type == configTypeString) {
                    o.value = preferences.getString(o.key, (String) o.defaultValue);
                }
                if (o.type == configTypeSetInt) {
                    Set<String> ss = preferences.getStringSet(o.key, new HashSet<>());
                    HashSet<Integer> si = new HashSet<>();
                    for (String s : ss) {
                        si.add(Integer.parseInt(s));
                    }
                    o.value = si;
                }
                if (o.type == configTypeMapIntInt) {
                    String cv = preferences.getString(o.key, "");
                    // Log.e("NC", String.format("Getting pref %s val %s", o.key, cv));
                    if (cv.length() == 0) {
                        o.value = new HashMap<Integer, Integer>();
                    } else {
                        try {
                            byte[] data = Base64.decode(cv, Base64.DEFAULT);
                            ObjectInputStream ois = new ObjectInputStream(
                                    new ByteArrayInputStream(data));
                            o.value = (HashMap<Integer, Integer>) ois.readObject();
                            if (o.value == null) {
                                o.value = new HashMap<Integer, Integer>();
                            }
                            ois.close();
                        } catch (Exception e) {
                            o.value = new HashMap<Integer, Integer>();
                        }
                    }
                }
            }
            userMcc = ApplicationLoader.applicationContext.getResources().getConfiguration().mcc;

            cameraInVideoMessages = preferences.getInt("cameraInVideoMessages", CAMERA_FRONT);
            doubleTapInAction = preferences.getInt("doubleTapAction", DOUBLE_TAP_ACTION_REACTION);
            doubleTapOutAction = preferences.getInt("doubleTapOutAction", DOUBLE_TAP_ACTION_REACTION);
            downloadSpeedBoost = preferences.getInt("downloadSpeedBoost2", BOOST_NONE);
            idType = preferences.getInt("idType", ID_TYPE_API);
            maxRecentStickers = preferences.getInt("maxRecentStickers", 20);
            transcribeProvider = preferences.getInt("transcribeProvider", TRANSCRIBE_PREMIUM);
            transType = preferences.getInt("transType", TRANS_TYPE_NEKO);
            accentAsNotificationColor = preferences.getBoolean("accentAsNotificationColor", false);
            autoInlineBot = preferences.getBoolean("autoInlineBot", false);
            autoTranslate = preferences.getBoolean("autoTranslate", true);
            bottomFilterTabs = preferences.getBoolean("bottomFilterTabs", false);
            disableGreetingSticker = preferences.getBoolean("disableGreetingSticker", false);
            disableJumpToNextChannel = preferences.getBoolean("disableJumpToNextChannel", false);
            disableMarkdownByDefault = preferences.getBoolean("disableMarkdownByDefault", false);
            disableVoiceMessageAutoPlay = preferences.getBoolean("disableVoiceMessageAutoPlay", false);
            forceFontWeightFallback = preferences.getBoolean("forceFontWeightFallback", false);
            forceHttpStreaming = preferences.getBoolean("forceHttpStreaming", false);
            formatTimeWithSeconds = preferences.getBoolean("formatTimeWithSeconds", false);
            gooeyAvatarAnimation = preferences.getBoolean("gooeyAvatarAnimation", true);
            hideBottomNavigationBar = preferences.getBoolean("hideBottomNavigationBar", false);
            hideChannelBottomButtons = preferences.getBoolean("hideChannelBottomButtons", false);
            hideStories = preferences.getBoolean("hideStories", false);
            hideTimeOnSticker = preferences.getBoolean("hideTimeOnSticker", false);
            ignoreContentRestriction = preferences.getBoolean("ignoreContentRestriction", false);
            keepFormatting = preferences.getBoolean("keepFormatting", true);
            localCustomEmoji = preferences.getBoolean("localCustomEmoji", false);
            mapDriftingFix = preferences.getBoolean("mapDriftingFix", userMcc == 460);
            markdownParseLinks = preferences.getBoolean("markdownParseLinks", true);
            minimizedStickerCreator = preferences.getBoolean("minimizedStickerCreator", false);
            miniSenderAvatar = preferences.getBoolean("miniSenderAvatar", false);
            newMarkdownParser = preferences.getBoolean("newMarkdownParser", true);
            predictiveBackAnimation = preferences.getBoolean("predictiveBackAnimation", true);
            preferIPv6 = preferences.getBoolean("preferIPv6", false);
            preferOriginalQuality = preferences.getBoolean("preferOriginalQuality", false);
            quickForward = preferences.getBoolean("quickForward", false);
            reducedColors = preferences.getBoolean("reducedColors", false);
            shouldNOTTrustMe = preferences.getBoolean("shouldNOTTrustMe", false);
            showCopyPhoto = preferences.getBoolean("showCopyPhoto", false);
            showNoQuoteForward = preferences.getBoolean("showNoQuoteForward", false);
            showOpenIn = preferences.getBoolean("showOpenIn", false);
            showOriginal = preferences.getBoolean("showOriginal", true);
            showPrPr = preferences.getBoolean("showPrPr", false);
            showQrCode = preferences.getBoolean("showQrCode", false);
            showRPCError = preferences.getBoolean("showRPCError", false);
            showSetReminder = preferences.getBoolean("showSetReminder", false);
            showTimeHint = preferences.getBoolean("showTimeHint", false);
            silenceNonContacts = preferences.getBoolean("silenceNonContacts", false);
            strokeOnViews = preferences.getBoolean("strokeOnViews", true);
            tryToOpenAllLinksInIV = preferences.getBoolean("tryToOpenAllLinksInIV", false);
            unmuteVideosWithVolumeButtons = preferences.getBoolean("unmuteVideosWithVolumeButtons", true);
            voiceEnhancements = preferences.getBoolean("voiceEnhancements", false);
            cfAccountID = preferences.getString("cfAccountID", "");
            cfApiToken = preferences.getString("cfApiToken", "");
            externalTranslationProvider = preferences.getString("externalTranslationProvider", null);
            translationTarget = preferences.getString("translationTarget", "app");
            restrictedLanguages = preferences.getStringSet("restrictedLanguages", null);

            TranslatorApps.loadTranslatorAppsAsync();
            LensHelper.checkLensSupportAsync();
            preferences.registerOnSharedPreferenceChangeListener(listener);
            if (!configLoaded)
                preferences.registerOnSharedPreferenceChangeListener(CloudSettingsHelper.listener);
            for (int a = 1; a <= 5; a++) {
                datacenterInfos.add(new DatacenterInfo(a));
            }
            // ~ Ghost essentials
            sendReadMessagePackets = preferences.getBoolean("sendReadMessagePackets", true);
            sendOnlinePackets = preferences.getBoolean("sendOnlinePackets", true);
            sendUploadProgress = preferences.getBoolean("sendUploadProgress", true);
            sendReadStoryPackets = preferences.getBoolean("sendReadStoryPackets", true);
            sendOfflineAfterOnline = preferences.getBoolean("sendOfflineAfterOnline", false);
            markReadAfterSend = preferences.getBoolean("markReadAfterSend", true);

            NkmrConfig.compact();

            configLoaded = true;
        }
    }

    public static String exportConfigs() {
        var object = new JsonObject();
        if (preferences.contains("cameraInVideoMessages")) {
            object.addProperty("cameraInVideoMessages", preferences.getInt("cameraInVideoMessages", CAMERA_FRONT));
        }
        if (preferences.contains("doubleTapAction")) {
            object.addProperty("doubleTapAction", preferences.getInt("doubleTapAction", DOUBLE_TAP_ACTION_REACTION));
        }
        if (preferences.contains("doubleTapOutAction")) {
            object.addProperty("doubleTapOutAction", preferences.getInt("doubleTapOutAction", DOUBLE_TAP_ACTION_REACTION));
        }
        if (preferences.contains("downloadSpeedBoost2")) {
            object.addProperty("downloadSpeedBoost2", preferences.getInt("downloadSpeedBoost2", BOOST_NONE));
        }
        if (preferences.contains("idType")) {
            object.addProperty("idType", preferences.getInt("idType", ID_TYPE_API));
        }
        if (preferences.contains("maxRecentStickers")) {
            object.addProperty("maxRecentStickers", preferences.getInt("maxRecentStickers", 20));
        }
        if (preferences.contains("nameOrder")) {
            object.addProperty("nameOrder", preferences.getInt("nameOrder", 1));
        }
        if (preferences.contains("tabletMode")) {
            object.addProperty("tabletMode", preferences.getInt("tabletMode", TABLET_AUTO));
        }
        if (preferences.contains("tabsTitleType2")) {
            object.addProperty("tabsTitleType2", preferences.getInt("tabsTitleType2", TITLE_TYPE_MIX));
        }
        if (preferences.contains("transcribeProvider")) {
            object.addProperty("transcribeProvider", preferences.getInt("transcribeProvider", TRANSCRIBE_PREMIUM));
        }
        if (preferences.contains("transType")) {
            object.addProperty("transType", preferences.getInt("transType", TRANS_TYPE_NEKO));
        }
        if (preferences.contains("stickerSize")) {
            object.addProperty("stickerSize", preferences.getFloat("stickerSize", 14.0f));
        }
        if (preferences.contains("accentAsNotificationColor")) {
            object.addProperty("accentAsNotificationColor", preferences.getBoolean("accentAsNotificationColor", false));
        }
        if (preferences.contains("askBeforeCall")) {
            object.addProperty("askBeforeCall", preferences.getBoolean("askBeforeCall", true));
        }
        if (preferences.contains("autoInlineBot")) {
            object.addProperty("autoInlineBot", preferences.getBoolean("autoInlineBot", false));
        }
        if (preferences.contains("autoPauseVideo")) {
            object.addProperty("autoPauseVideo", preferences.getBoolean("autoPauseVideo", true));
        }
        if (preferences.contains("autoTranslate")) {
            object.addProperty("autoTranslate", preferences.getBoolean("autoTranslate", true));
        }
        if (preferences.contains("bottomFilterTabs")) {
            object.addProperty("bottomFilterTabs", preferences.getBoolean("bottomFilterTabs", false));
        }
        if (preferences.contains("confirmAVMessage")) {
            object.addProperty("confirmAVMessage", preferences.getBoolean("confirmAVMessage", false));
        }
        if (preferences.contains("disableAppBarShadow")) {
            object.addProperty("disableAppBarShadow", preferences.getBoolean("disableAppBarShadow", false));
        }
        if (preferences.contains("disableGreetingSticker")) {
            object.addProperty("disableGreetingSticker", preferences.getBoolean("disableGreetingSticker", false));
        }
        if (preferences.contains("disableInstantCamera")) {
            object.addProperty("disableInstantCamera", preferences.getBoolean("disableInstantCamera", false));
        }
        if (preferences.contains("disableJumpToNextChannel")) {
            object.addProperty("disableJumpToNextChannel", preferences.getBoolean("disableJumpToNextChannel", false));
        }
        if (preferences.contains("disableMarkdownByDefault")) {
            object.addProperty("disableMarkdownByDefault", preferences.getBoolean("disableMarkdownByDefault", false));
        }
        if (preferences.contains("disableNumberRounding")) {
            object.addProperty("disableNumberRounding", preferences.getBoolean("disableNumberRounding", false));
        }
        if (preferences.contains("disableProximityEvents")) {
            object.addProperty("disableProximityEvents", preferences.getBoolean("disableProximityEvents", false));
        }
        if (preferences.contains("disableVoiceMessageAutoPlay")) {
            object.addProperty("disableVoiceMessageAutoPlay", preferences.getBoolean("disableVoiceMessageAutoPlay", false));
        }
        if (preferences.contains("forceFontWeightFallback")) {
            object.addProperty("forceFontWeightFallback", preferences.getBoolean("forceFontWeightFallback", false));
        }
        if (preferences.contains("forceHttpStreaming")) {
            object.addProperty("forceHttpStreaming", preferences.getBoolean("forceHttpStreaming", false));
        }
        if (preferences.contains("formatTimeWithSeconds")) {
            object.addProperty("formatTimeWithSeconds", preferences.getBoolean("formatTimeWithSeconds", false));
        }
        if (preferences.contains("gooeyAvatarAnimation")) {
            object.addProperty("gooeyAvatarAnimation", preferences.getBoolean("gooeyAvatarAnimation", true));
        }
        if (preferences.contains("hideAllTab")) {
            object.addProperty("hideAllTab", preferences.getBoolean("hideAllTab", false));
        }
        if (preferences.contains("hideBottomNavigationBar")) {
            object.addProperty("hideBottomNavigationBar", preferences.getBoolean("hideBottomNavigationBar", false));
        }
        if (preferences.contains("hideChannelBottomButtons")) {
            object.addProperty("hideChannelBottomButtons", preferences.getBoolean("hideChannelBottomButtons", false));
        }
        if (preferences.contains("hideKeyboardOnChatScroll")) {
            object.addProperty("hideKeyboardOnChatScroll", preferences.getBoolean("hideKeyboardOnChatScroll", false));
        }
        if (preferences.contains("hideStories")) {
            object.addProperty("hideStories", preferences.getBoolean("hideStories", false));
        }
        if (preferences.contains("hideTimeOnSticker")) {
            object.addProperty("hideTimeOnSticker", preferences.getBoolean("hideTimeOnSticker", false));
        }
        if (preferences.contains("ignoreBlocked2")) {
            object.addProperty("ignoreBlocked2", preferences.getBoolean("ignoreBlocked2", false));
        }
        if (preferences.contains("ignoreContentRestriction")) {
            object.addProperty("ignoreContentRestriction", preferences.getBoolean("ignoreContentRestriction", false));
        }
        if (preferences.contains("keepFormatting")) {
            object.addProperty("keepFormatting", preferences.getBoolean("keepFormatting", true));
        }
        if (preferences.contains("localCustomEmoji")) {
            object.addProperty("localCustomEmoji", preferences.getBoolean("localCustomEmoji", false));
        }
        if (preferences.contains("mapDriftingFix")) {
            object.addProperty("mapDriftingFix", preferences.getBoolean("mapDriftingFix", false));
        }
        if (preferences.contains("markdownParseLinks")) {
            object.addProperty("markdownParseLinks", preferences.getBoolean("markdownParseLinks", true));
        }
        if (preferences.contains("mediaPreview")) {
            object.addProperty("mediaPreview", preferences.getBoolean("mediaPreview", true));
        }
        if (preferences.contains("minimizedStickerCreator")) {
            object.addProperty("minimizedStickerCreator", preferences.getBoolean("minimizedStickerCreator", false));
        }
        if (preferences.contains("miniSenderAvatar")) {
            object.addProperty("miniSenderAvatar", preferences.getBoolean("miniSenderAvatar", false));
        }
        if (preferences.contains("newMarkdownParser")) {
            object.addProperty("newMarkdownParser", preferences.getBoolean("newMarkdownParser", true));
        }
        if (preferences.contains("openArchiveOnPull")) {
            object.addProperty("openArchiveOnPull", preferences.getBoolean("openArchiveOnPull", false));
        }
        if (preferences.contains("predictiveBackAnimation")) {
            object.addProperty("predictiveBackAnimation", preferences.getBoolean("predictiveBackAnimation", true));
        }
        if (preferences.contains("preferIPv6")) {
            object.addProperty("preferIPv6", preferences.getBoolean("preferIPv6", false));
        }
        if (preferences.contains("preferOriginalQuality")) {
            object.addProperty("preferOriginalQuality", preferences.getBoolean("preferOriginalQuality", false));
        }
        if (preferences.contains("quickForward")) {
            object.addProperty("quickForward", preferences.getBoolean("quickForward", false));
        }
        if (preferences.contains("reducedColors")) {
            object.addProperty("reducedColors", preferences.getBoolean("reducedColors", false));
        }
        if (preferences.contains("shouldNOTTrustMe")) {
            object.addProperty("shouldNOTTrustMe", preferences.getBoolean("shouldNOTTrustMe", false));
        }
        if (preferences.contains("showAddToSavedMessages")) {
            object.addProperty("showAddToSavedMessages", preferences.getBoolean("showAddToSavedMessages", true));
        }
        if (preferences.contains("showCopyPhoto")) {
            object.addProperty("showCopyPhoto", preferences.getBoolean("showCopyPhoto", false));
        }
        if (preferences.contains("showDeleteDownloadedFile")) {
            object.addProperty("showDeleteDownloadedFile", preferences.getBoolean("showDeleteDownloadedFile", false));
        }
        if (preferences.contains("showMessageDetails")) {
            object.addProperty("showMessageDetails", preferences.getBoolean("showMessageDetails", false));
        }
        if (preferences.contains("showNoQuoteForward")) {
            object.addProperty("showNoQuoteForward", preferences.getBoolean("showNoQuoteForward", false));
        }
        if (preferences.contains("showOpenIn")) {
            object.addProperty("showOpenIn", preferences.getBoolean("showOpenIn", false));
        }
        if (preferences.contains("showOriginal")) {
            object.addProperty("showOriginal", preferences.getBoolean("showOriginal", true));
        }
        if (preferences.contains("showPrPr")) {
            object.addProperty("showPrPr", preferences.getBoolean("showPrPr", false));
        }
        if (preferences.contains("showQrCode")) {
            object.addProperty("showQrCode", preferences.getBoolean("showQrCode", false));
        }
        if (preferences.contains("showRepeat")) {
            object.addProperty("showRepeat", preferences.getBoolean("showRepeat", true));
        }
        if (preferences.contains("showReport")) {
            object.addProperty("showReport", preferences.getBoolean("showReport", false));
        }
        if (preferences.contains("showRPCError")) {
            object.addProperty("showRPCError", preferences.getBoolean("showRPCError", false));
        }
        if (preferences.contains("showSetReminder")) {
            object.addProperty("showSetReminder", preferences.getBoolean("showSetReminder", false));
        }
        if (preferences.contains("showTimeHint")) {
            object.addProperty("showTimeHint", preferences.getBoolean("showTimeHint", false));
        }
        if (preferences.contains("showTranslate")) {
            object.addProperty("showTranslate", preferences.getBoolean("showTranslate", true));
        }
        if (preferences.contains("silenceNonContacts")) {
            object.addProperty("silenceNonContacts", preferences.getBoolean("silenceNonContacts", false));
        }
        if (preferences.contains("strokeOnViews")) {
            object.addProperty("strokeOnViews", preferences.getBoolean("strokeOnViews", true));
        }
        if (preferences.contains("tryToOpenAllLinksInIV")) {
            object.addProperty("tryToOpenAllLinksInIV", preferences.getBoolean("tryToOpenAllLinksInIV", false));
        }
        if (preferences.contains("unmuteVideosWithVolumeButtons")) {
            object.addProperty("unmuteVideosWithVolumeButtons", preferences.getBoolean("unmuteVideosWithVolumeButtons", true));
        }
        if (preferences.contains("useSystemEmoji")) {
            object.addProperty("useSystemEmoji", preferences.getBoolean("useSystemEmoji", false));
        }
        if (preferences.contains("voiceEnhancements")) {
            object.addProperty("voiceEnhancements", preferences.getBoolean("voiceEnhancements", false));
        }
        if (preferences.contains("cfAccountID")) {
            object.addProperty("cfAccountID", preferences.getString("cfAccountID", ""));
        }
        if (preferences.contains("cfApiToken")) {
            object.addProperty("cfApiToken", preferences.getString("cfApiToken", ""));
        }
        if (preferences.contains("externalTranslationProvider")) {
            object.addProperty("externalTranslationProvider", preferences.getString("externalTranslationProvider", null));
        }
        if (preferences.contains("translationTarget")) {
            object.addProperty("translationTarget", preferences.getString("translationTarget", "app"));
        }
        if (preferences.contains("restrictedLanguages")) {
            var array = new JsonArray();
            for (var language : preferences.getStringSet("restrictedLanguages", Collections.emptySet())) {
                array.add(language);
            }
            object.add("restrictedLanguages", array);
        }

        return object.toString();
    }

    public static void importConfigs(String config) {
        var map = JsonParser.parseString(config);
        if (!map.isJsonObject()) {
            throw new IllegalStateException("INVALID_BACKUP");
        }
        var object = map.getAsJsonObject();
        preferences.unregisterOnSharedPreferenceChangeListener(listener);
        var editor = preferences.edit();
        editor.clear();
        if (object.has("cameraInVideoMessages")) {
            editor.putInt("cameraInVideoMessages", object.get("cameraInVideoMessages").getAsInt());
        }
        if (object.has("doubleTapAction")) {
            editor.putInt("doubleTapAction", object.get("doubleTapAction").getAsInt());
        }
        if (object.has("doubleTapOutAction")) {
            editor.putInt("doubleTapOutAction", object.get("doubleTapOutAction").getAsInt());
        }
        if (object.has("downloadSpeedBoost2")) {
            editor.putInt("downloadSpeedBoost2", object.get("downloadSpeedBoost2").getAsInt());
        }
        if (object.has("idType")) {
            editor.putInt("idType", object.get("idType").getAsInt());
        }
        if (object.has("maxRecentStickers")) {
            editor.putInt("maxRecentStickers", object.get("maxRecentStickers").getAsInt());
        }
        if (object.has("nameOrder")) {
            editor.putInt("nameOrder", object.get("nameOrder").getAsInt());
        }
        if (object.has("tabletMode")) {
            editor.putInt("tabletMode", object.get("tabletMode").getAsInt());
        }
        if (object.has("tabsTitleType2")) {
            editor.putInt("tabsTitleType2", object.get("tabsTitleType2").getAsInt());
        }
        if (object.has("transcribeProvider")) {
            editor.putInt("transcribeProvider", object.get("transcribeProvider").getAsInt());
        }
        if (object.has("transType")) {
            editor.putInt("transType", object.get("transType").getAsInt());
        }
        if (object.has("stickerSize")) {
            editor.putFloat("stickerSize", object.get("stickerSize").getAsFloat());
        }
        if (object.has("accentAsNotificationColor")) {
            editor.putBoolean("accentAsNotificationColor", object.get("accentAsNotificationColor").getAsBoolean());
        }
        if (object.has("askBeforeCall")) {
            editor.putBoolean("askBeforeCall", object.get("askBeforeCall").getAsBoolean());
        }
        if (object.has("autoInlineBot")) {
            editor.putBoolean("autoInlineBot", object.get("autoInlineBot").getAsBoolean());
        }
        if (object.has("autoPauseVideo")) {
            editor.putBoolean("autoPauseVideo", object.get("autoPauseVideo").getAsBoolean());
        }
        if (object.has("autoTranslate")) {
            editor.putBoolean("autoTranslate", object.get("autoTranslate").getAsBoolean());
        }
        if (object.has("bottomFilterTabs")) {
            editor.putBoolean("bottomFilterTabs", object.get("bottomFilterTabs").getAsBoolean());
        }
        if (object.has("confirmAVMessage")) {
            editor.putBoolean("confirmAVMessage", object.get("confirmAVMessage").getAsBoolean());
        }
        if (object.has("disableAppBarShadow")) {
            editor.putBoolean("disableAppBarShadow", object.get("disableAppBarShadow").getAsBoolean());
        }
        if (object.has("disableGreetingSticker")) {
            editor.putBoolean("disableGreetingSticker", object.get("disableGreetingSticker").getAsBoolean());
        }
        if (object.has("disableInstantCamera")) {
            editor.putBoolean("disableInstantCamera", object.get("disableInstantCamera").getAsBoolean());
        }
        if (object.has("disableJumpToNextChannel")) {
            editor.putBoolean("disableJumpToNextChannel", object.get("disableJumpToNextChannel").getAsBoolean());
        }
        if (object.has("disableMarkdownByDefault")) {
            editor.putBoolean("disableMarkdownByDefault", object.get("disableMarkdownByDefault").getAsBoolean());
        }
        if (object.has("disableNumberRounding")) {
            editor.putBoolean("disableNumberRounding", object.get("disableNumberRounding").getAsBoolean());
        }
        if (object.has("disableProximityEvents")) {
            editor.putBoolean("disableProximityEvents", object.get("disableProximityEvents").getAsBoolean());
        }
        if (object.has("disableVoiceMessageAutoPlay")) {
            editor.putBoolean("disableVoiceMessageAutoPlay", object.get("disableVoiceMessageAutoPlay").getAsBoolean());
        }
        if (object.has("forceFontWeightFallback")) {
            editor.putBoolean("forceFontWeightFallback", object.get("forceFontWeightFallback").getAsBoolean());
        }
        if (object.has("forceHttpStreaming")) {
            editor.putBoolean("forceHttpStreaming", object.get("forceHttpStreaming").getAsBoolean());
        }
        if (object.has("formatTimeWithSeconds")) {
            editor.putBoolean("formatTimeWithSeconds", object.get("formatTimeWithSeconds").getAsBoolean());
        }
        if (object.has("gooeyAvatarAnimation")) {
            editor.putBoolean("gooeyAvatarAnimation", object.get("gooeyAvatarAnimation").getAsBoolean());
        }
        if (object.has("hideAllTab")) {
            editor.putBoolean("hideAllTab", object.get("hideAllTab").getAsBoolean());
        }
        if (object.has("hideBottomNavigationBar")) {
            editor.putBoolean("hideBottomNavigationBar", object.get("hideBottomNavigationBar").getAsBoolean());
        }
        if (object.has("hideChannelBottomButtons")) {
            editor.putBoolean("hideChannelBottomButtons", object.get("hideChannelBottomButtons").getAsBoolean());
        }
        if (object.has("hideKeyboardOnChatScroll")) {
            editor.putBoolean("hideKeyboardOnChatScroll", object.get("hideKeyboardOnChatScroll").getAsBoolean());
        }
        if (object.has("hideStories")) {
            editor.putBoolean("hideStories", object.get("hideStories").getAsBoolean());
        }
        if (object.has("hideTimeOnSticker")) {
            editor.putBoolean("hideTimeOnSticker", object.get("hideTimeOnSticker").getAsBoolean());
        }
        if (object.has("ignoreBlocked2")) {
            editor.putBoolean("ignoreBlocked2", object.get("ignoreBlocked2").getAsBoolean());
        }
        if (object.has("ignoreContentRestriction")) {
            editor.putBoolean("ignoreContentRestriction", object.get("ignoreContentRestriction").getAsBoolean());
        }
        if (object.has("keepFormatting")) {
            editor.putBoolean("keepFormatting", object.get("keepFormatting").getAsBoolean());
        }
        if (object.has("localCustomEmoji")) {
            editor.putBoolean("localCustomEmoji", object.get("localCustomEmoji").getAsBoolean());
        }
        if (object.has("mapDriftingFix")) {
            editor.putBoolean("mapDriftingFix", object.get("mapDriftingFix").getAsBoolean());
        }
        if (object.has("markdownParseLinks")) {
            editor.putBoolean("markdownParseLinks", object.get("markdownParseLinks").getAsBoolean());
        }
        if (object.has("mediaPreview")) {
            editor.putBoolean("mediaPreview", object.get("mediaPreview").getAsBoolean());
        }
        if (object.has("minimizedStickerCreator")) {
            editor.putBoolean("minimizedStickerCreator", object.get("minimizedStickerCreator").getAsBoolean());
        }
        if (object.has("miniSenderAvatar")) {
            editor.putBoolean("miniSenderAvatar", object.get("miniSenderAvatar").getAsBoolean());
        }
        if (object.has("newMarkdownParser")) {
            editor.putBoolean("newMarkdownParser", object.get("newMarkdownParser").getAsBoolean());
        }
        if (object.has("openArchiveOnPull")) {
            editor.putBoolean("openArchiveOnPull", object.get("openArchiveOnPull").getAsBoolean());
        }
        if (object.has("predictiveBackAnimation")) {
            editor.putBoolean("predictiveBackAnimation", object.get("predictiveBackAnimation").getAsBoolean());
        }
        if (object.has("preferIPv6")) {
            editor.putBoolean("preferIPv6", object.get("preferIPv6").getAsBoolean());
        }
        if (object.has("preferOriginalQuality")) {
            editor.putBoolean("preferOriginalQuality", object.get("preferOriginalQuality").getAsBoolean());
        }
        if (object.has("quickForward")) {
            editor.putBoolean("quickForward", object.get("quickForward").getAsBoolean());
        }
        if (object.has("reducedColors")) {
            editor.putBoolean("reducedColors", object.get("reducedColors").getAsBoolean());
        }
        if (object.has("shouldNOTTrustMe")) {
            editor.putBoolean("shouldNOTTrustMe", object.get("shouldNOTTrustMe").getAsBoolean());
        }
        if (object.has("showAddToSavedMessages")) {
            editor.putBoolean("showAddToSavedMessages", object.get("showAddToSavedMessages").getAsBoolean());
        }
        if (object.has("showCopyPhoto")) {
            editor.putBoolean("showCopyPhoto", object.get("showCopyPhoto").getAsBoolean());
        }
        if (object.has("showDeleteDownloadedFile")) {
            editor.putBoolean("showDeleteDownloadedFile", object.get("showDeleteDownloadedFile").getAsBoolean());
        }
        if (object.has("showMessageDetails")) {
            editor.putBoolean("showMessageDetails", object.get("showMessageDetails").getAsBoolean());
        }
        if (object.has("showNoQuoteForward")) {
            editor.putBoolean("showNoQuoteForward", object.get("showNoQuoteForward").getAsBoolean());
        }
        if (object.has("showOpenIn")) {
            editor.putBoolean("showOpenIn", object.get("showOpenIn").getAsBoolean());
        }
        if (object.has("showOriginal")) {
            editor.putBoolean("showOriginal", object.get("showOriginal").getAsBoolean());
        }
        if (object.has("showPrPr")) {
            editor.putBoolean("showPrPr", object.get("showPrPr").getAsBoolean());
        }
        if (object.has("showQrCode")) {
            editor.putBoolean("showQrCode", object.get("showQrCode").getAsBoolean());
        }
        if (object.has("showRepeat")) {
            editor.putBoolean("showRepeat", object.get("showRepeat").getAsBoolean());
        }
        if (object.has("showReport")) {
            editor.putBoolean("showReport", object.get("showReport").getAsBoolean());
        }
        if (object.has("showRPCError")) {
            editor.putBoolean("showRPCError", object.get("showRPCError").getAsBoolean());
        }
        if (object.has("showSetReminder")) {
            editor.putBoolean("showSetReminder", object.get("showSetReminder").getAsBoolean());
        }
        if (object.has("showTimeHint")) {
            editor.putBoolean("showTimeHint", object.get("showTimeHint").getAsBoolean());
        }
        if (object.has("showTranslate")) {
            editor.putBoolean("showTranslate", object.get("showTranslate").getAsBoolean());
        }
        if (object.has("silenceNonContacts")) {
            editor.putBoolean("silenceNonContacts", object.get("silenceNonContacts").getAsBoolean());
        }
        if (object.has("strokeOnViews")) {
            editor.putBoolean("strokeOnViews", object.get("strokeOnViews").getAsBoolean());
        }
        if (object.has("tryToOpenAllLinksInIV")) {
            editor.putBoolean("tryToOpenAllLinksInIV", object.get("tryToOpenAllLinksInIV").getAsBoolean());
        }
        if (object.has("unmuteVideosWithVolumeButtons")) {
            editor.putBoolean("unmuteVideosWithVolumeButtons", object.get("unmuteVideosWithVolumeButtons").getAsBoolean());
        }
        if (object.has("useSystemEmoji")) {
            editor.putBoolean("useSystemEmoji", object.get("useSystemEmoji").getAsBoolean());
        }
        if (object.has("voiceEnhancements")) {
            editor.putBoolean("voiceEnhancements", object.get("voiceEnhancements").getAsBoolean());
        }
        if (object.has("cfAccountID")) {
            editor.putString("cfAccountID", object.get("cfAccountID").getAsString());
        }
        if (object.has("cfApiToken")) {
            editor.putString("cfApiToken", object.get("cfApiToken").getAsString());
        }
        if (object.has("externalTranslationProvider")) {
            editor.putString("externalTranslationProvider", object.get("externalTranslationProvider").getAsString());
        }
        if (object.has("translationTarget")) {
            editor.putString("translationTarget", object.get("translationTarget").getAsString());
        }
        if (object.has("restrictedLanguages")) {
            var set = new HashSet<String>();
            var array = object.get("restrictedLanguages").getAsJsonArray();
            for (var element : array) {
                set.add(element.getAsString());
            }
            editor.putStringSet("restrictedLanguages", set);
        }

        editor.apply();
        loadConfig(true);
    }

    public static void setTabsTitleType(int value) {
        tabsTitleType.setConfigInt(value);
    }

    public static void setTranscribeProvider(int value) {
        transcribeProvider = value;
        preferences.edit().putInt("transcribeProvider", value).apply();
    }

    public static void setTransType(int value) {
        transType = value;
        preferences.edit().putInt("transType", value).apply();
    }

    public static void setStickerSize(float value) {
        stickerSize.setConfigFloat(value);
    }

    public static void toggleAccentAsNotificationColor() {
        accentAsNotificationColor = !accentAsNotificationColor;
        preferences.edit().putBoolean("accentAsNotificationColor", accentAsNotificationColor).apply();
    }

    public static void toggleAskBeforeCall() {
        askBeforeCall.toggleConfigBool();
    }

    public static void toggleAutoInlineBot() {
        autoInlineBot = !autoInlineBot;
        preferences.edit().putBoolean("autoInlineBot", autoInlineBot).apply();
    }

    public static void toggleAutoPauseVideo() {
        autoPauseVideo.toggleConfigBool();
    }

    public static void toggleAutoTranslate() {
        autoTranslate = !autoTranslate;
        preferences.edit().putBoolean("autoTranslate", autoTranslate).apply();
    }

    public static void setBottomFilterTabs(boolean value) {
        bottomFilterTabs = value;
        preferences.edit().putBoolean("bottomFilterTabs", value).apply();
    }

    public static void toggleConfirmAVMessage() {
        confirmAVMessage.toggleConfigBool();
    }

    public static void toggleDisableAppBarShadow() {
        disableAppBarShadow.toggleConfigBool();
    }

    public static void toggleDisableGreetingSticker() {
        disableGreetingSticker = !disableGreetingSticker;
        preferences.edit().putBoolean("disableGreetingSticker", disableGreetingSticker).apply();
    }

    public static void toggleDisableInstantCamera() {
        disableInstantCamera.toggleConfigBool();
    }

    public static void toggleDisableJumpToNextChannel() {
        disableJumpToNextChannel = !disableJumpToNextChannel;
        preferences.edit().putBoolean("disableJumpToNextChannel", disableJumpToNextChannel).apply();
    }

    public static void toggleDisableMarkdownByDefault() {
        disableMarkdownByDefault = !disableMarkdownByDefault;
        preferences.edit().putBoolean("disableMarkdownByDefault", disableMarkdownByDefault).apply();
    }

    public static void toggleDisableNumberRounding() {
        disableNumberRounding.toggleConfigBool();
    }

    public static void toggleDisableProximityEvents() {
        disableProximityEvents.toggleConfigBool();
    }

    public static void toggleDisableVoiceMessageAutoPlay() {
        disableVoiceMessageAutoPlay = !disableVoiceMessageAutoPlay;
        preferences.edit().putBoolean("disableVoiceMessageAutoPlay", disableVoiceMessageAutoPlay).apply();
    }

    public static void toggleForceFontWeightFallback() {
        forceFontWeightFallback = !forceFontWeightFallback;
        preferences.edit().putBoolean("forceFontWeightFallback", forceFontWeightFallback).apply();
    }

    public static void setForceHttpStreaming(boolean value) {
        forceHttpStreaming = value;
        preferences.edit().putBoolean("forceHttpStreaming", value).apply();
    }

    public static void setExternalTranslationProvider(String value) {
        externalTranslationProvider = value;
        preferences.edit().putString("externalTranslationProvider", value).apply();
    }

    public static void toggleFormatTimeWithSeconds() {
        formatTimeWithSeconds = !formatTimeWithSeconds;
        preferences.edit().putBoolean("formatTimeWithSeconds", formatTimeWithSeconds).apply();
    }

    public static void toggleGooeyAvatarAnimation() {
        gooeyAvatarAnimation = !gooeyAvatarAnimation;
        preferences.edit().putBoolean("gooeyAvatarAnimation", gooeyAvatarAnimation).apply();
    }

    public static void toggleHideAllTab() {
        hideAllTab.toggleConfigBool();
    }

    public static void toggleHideBottomNavigationBar() {
        hideBottomNavigationBar = !hideBottomNavigationBar;
        preferences.edit().putBoolean("hideBottomNavigationBar", hideBottomNavigationBar).apply();
    }

    public static void toggleHideChannelBottomButtons() {
        hideChannelBottomButtons = !hideChannelBottomButtons;
        preferences.edit().putBoolean("hideChannelBottomButtons", hideChannelBottomButtons).apply();
    }

    public static void toggleHideKeyboardOnChatScroll() {
        hideKeyboardOnChatScroll.toggleConfigBool();
    }

    public static void toggleHideStories() {
        hideStories = !hideStories;
        preferences.edit().putBoolean("hideStories", hideStories).apply();
    }

    public static void toggleHideTimeOnSticker() {
        hideTimeOnSticker = !hideTimeOnSticker;
        preferences.edit().putBoolean("hideTimeOnSticker", hideTimeOnSticker).apply();
    }

    public static void toggleIgnoreBlocked() {
        ignoreBlocked.toggleConfigBool();
    }

    public static void toggleIgnoreContentRestriction() {
        ignoreContentRestriction = !ignoreContentRestriction;
        preferences.edit().putBoolean("ignoreContentRestriction", ignoreContentRestriction).apply();
    }

    public static void toggleKeepFormatting() {
        keepFormatting = !keepFormatting;
        preferences.edit().putBoolean("keepFormatting", keepFormatting).apply();
    }

    public static void toggleLocalCustomEmoji() {
        localCustomEmoji = !localCustomEmoji;
        preferences.edit().putBoolean("localCustomEmoji", localCustomEmoji).apply();
    }

    public static void putBoolean(String key, boolean value) {
        preferences.edit().putBoolean(key, value).apply();
    }

    public static void checkMigrate(boolean force) {
        // TODO remove this after some versions.
        // Nerdgram: localPremium was force-disabled by
        // NekoExperimentalSettingsActivity.setCanNotChange() while its toggle was
        // hidden from settings. Restore the intended default (on) exactly once;
        // any later user choice is preserved.
        if (!localPremiumRestored.Bool()) {
            localPremiumRestored.setConfigBool(true);
            localPremium.setConfigBool(true);
        }
        // Nerdgram: DisableFlagSecure was force-disabled by
        // NekoExperimentalSettingsActivity.setCanNotChange() while its toggle was
        // hidden from settings. Restore the intended default (on) exactly once;
        // any later user choice is preserved.
        // NOTE: do NOT touch NaConfig/NekoXConfig here. This runs inside
        // NekoConfig.<clinit>, before the native library is loaded, and
        // NaConfig's static init calls LocaleController.getString() which
        // needs native code -> instant UnsatisfiedLinkError at startup.
        // Write the underlying "nkmrcfg" preference directly instead;
        // NaConfig/NekoXConfig pick the restored value up on their first
        // (later, safe) initialization.
        if (!disableFlagSecureRestored.Bool()) {
            disableFlagSecureRestored.setConfigBool(true);
            ApplicationLoader.applicationContext
                    .getSharedPreferences("nkmrcfg", Activity.MODE_PRIVATE)
                    .edit()
                    .putBoolean("DisableFlagSecure", true)
                    .apply();
        }
        if (migrate.Bool() || force)
            return;

        migrate.setConfigBool(true);

        // NekoConfig.java read & migrate
        SharedPreferences preferences = ApplicationLoader.applicationContext.getSharedPreferences("nekoconfig", Activity.MODE_PRIVATE);

        if (preferences.contains("typeface"))
            typeface.setConfigBool(preferences.getInt("typeface", 0) != 0);
        if (preferences.contains("vazirmatnFont"))
            vazirmatnFont.setConfigBool(preferences.getBoolean("vazirmatnFont", true));
        if (preferences.contains("nameOrder"))
            nameOrder.setConfigInt(preferences.getInt("nameOrder", 1));
        if (preferences.contains("mapPreviewProvider"))
            mapPreviewProvider.setConfigInt(preferences.getInt("mapPreviewProvider", 0));
        if (preferences.contains("transparentStatusBar"))
            transparentStatusBar.setConfigBool(preferences.getBoolean("transparentStatusBar", false));
        if (preferences.contains("hideProxySponsorChannel"))
            hideProxySponsorChannel.setConfigBool(preferences.getBoolean("hideProxySponsorChannel", false));
        if (preferences.contains("showAddToSavedMessages"))
            showAddToSavedMessages.setConfigBool(preferences.getBoolean("showAddToSavedMessages", true));
        if (preferences.contains("showReport"))
            showReport.setConfigBool(preferences.getBoolean("showReport", true));
        if (preferences.contains("showViewHistory"))
            showViewHistory.setConfigBool(preferences.getBoolean("showViewHistory", true));
        if (preferences.contains("showAdminActions"))
            showAdminActions.setConfigBool(preferences.getBoolean("showAdminActions", true));
        if (preferences.contains("showChangePermissions"))
            showChangePermissions.setConfigBool(preferences.getBoolean("showChangePermissions", true));
        if (preferences.contains("showDeleteDownloadedFile"))
            showDeleteDownloadedFile.setConfigBool(preferences.getBoolean("showDeleteDownloadedFile", true));
        if (preferences.contains("showMessageDetails"))
            showMessageDetails.setConfigBool(preferences.getBoolean("showMessageDetails", false));
        if (preferences.contains("showTranslate"))
            showTranslate.setConfigBool(preferences.getBoolean("showTranslate", true));
        if (preferences.contains("showRepeat"))
            showRepeat.setConfigBool(preferences.getBoolean("showRepeat", false));
        if (preferences.contains("showShareMessages"))
            showShareMessages.setConfigBool(preferences.getBoolean("showShareMessages", false));
        if (preferences.contains("showMessageHide"))
            showMessageHide.setConfigBool(preferences.getBoolean("showMessageHide", false));

        if (preferences.contains("eventType"))
            eventType.setConfigInt(preferences.getInt("eventType", 0));
        if (preferences.contains("actionBarDecoration"))
            actionBarDecoration.setConfigInt(preferences.getInt("actionBarDecoration", 0));
        if (preferences.contains("newYear"))
            newYear.setConfigBool(preferences.getBoolean("newYear", false));
        if (preferences.contains("stickerSize"))
            stickerSize.setConfigFloat(preferences.getFloat("stickerSize", 14.0f));
        if (preferences.contains("unlimitedFavedStickers"))
            unlimitedFavedStickers.setConfigBool(preferences.getBoolean("unlimitedFavedStickers", false));
        if (preferences.contains("unlimitedPinnedDialogs"))
            unlimitedPinnedDialogs.setConfigBool(preferences.getBoolean("unlimitedPinnedDialogs", false));
        if (preferences.contains("translationProvider"))
            translationProvider.setConfigInt(preferences.getInt("translationProvider", 1));
        if (preferences.contains("disablePhotoSideAction"))
            disablePhotoSideAction.setConfigBool(preferences.getBoolean("disablePhotoSideAction", true));
        if (preferences.contains("openArchiveOnPull"))
            openArchiveOnPull.setConfigBool(preferences.getBoolean("openArchiveOnPull", false));
        if (preferences.contains("showHiddenFeature"))             //showHiddenFeature.setConfigBool(preferences.getBoolean("showHiddenFeature", false));
            if (preferences.contains("hideKeyboardOnChatScroll"))
                hideKeyboardOnChatScroll.setConfigBool(preferences.getBoolean("hideKeyboardOnChatScroll", false));
        if (preferences.contains("avatarBackgroundBlur"))
            avatarBackgroundBlur.setConfigBool(preferences.getBoolean("avatarBackgroundBlur", false));
        if (preferences.contains("avatarBackgroundDarken"))
            avatarBackgroundDarken.setConfigBool(preferences.getBoolean("avatarBackgroundDarken", false));
        if (preferences.contains("useSystemEmoji"))
            useSystemEmoji.setConfigBool(preferences.getBoolean("useSystemEmoji", false));
        if (preferences.contains("rearVideoMessages"))
            rearVideoMessages.setConfigBool(preferences.getBoolean("rearVideoMessages", false));
        if (preferences.contains("hideAllTab"))
            hideAllTab.setConfigBool(preferences.getBoolean("hideAllTab", false));
        if (preferences.contains("disable_chat_action"))
            disableChatAction.setConfigBool(preferences.getBoolean("disable_chat_action", true));
        if (preferences.contains("sort_by_unread"))
            sortByUnread.setConfigBool(preferences.getBoolean("sort_by_unread", false));
        if (preferences.contains("sort_by_unmuted"))
            sortByUnmuted.setConfigBool(preferences.getBoolean("sort_by_unmuted", true));
        if (preferences.contains("sort_by_user"))
            sortByUser.setConfigBool(preferences.getBoolean("sort_by_user", true));
        if (preferences.contains("sort_by_contacts"))
            sortByContacts.setConfigBool(preferences.getBoolean("sort_by_contacts", true));

        if (preferences.contains("disable_undo"))
            disableUndo.setConfigBool(preferences.getBoolean("disable_undo", false));

        if (preferences.contains("filter_users"))
            filterUsers.setConfigBool(preferences.getBoolean("filter_users", true));
        if (preferences.contains("filter_contacts"))
            filterContacts.setConfigBool(preferences.getBoolean("filter_contacts", true));
        if (preferences.contains("filter_groups"))
            filterGroups.setConfigBool(preferences.getBoolean("filter_groups", true));
        if (preferences.contains("filter_channels"))
            filterChannels.setConfigBool(preferences.getBoolean("filter_channels", true));
        if (preferences.contains("filter_bots"))
            filterBots.setConfigBool(preferences.getBoolean("filter_bots", true));
        if (preferences.contains("filter_admins"))
            filterAdmins.setConfigBool(preferences.getBoolean("filter_admins", true));
        if (preferences.contains("filter_unmuted"))
            filterUnmuted.setConfigBool(preferences.getBoolean("filter_unmuted", true));
        if (preferences.contains("filter_unread"))
            filterUnread.setConfigBool(preferences.getBoolean("filter_unread", true));
        if (preferences.contains("filter_unmuted_and_unread"))
            filterUnmutedAndUnread.setConfigBool(preferences.getBoolean("filter_unmuted_and_unread", true));

        if (preferences.contains("disable_system_account"))
            disableSystemAccount.setConfigBool(preferences.getBoolean("disable_system_account", false));
        if (preferences.contains("skip_open_link_confirm"))
            skipOpenLinkConfirm.setConfigBool(preferences.getBoolean("skip_open_link_confirm", false));

        if (preferences.contains("ignore_muted_count"))
            ignoreMutedCount.setConfigBool(preferences.getBoolean("ignore_muted_count", true));
//        if (preferences.contains("use_default_theme"))
//            useDefaultTheme.setConfigBool(preferences.getBoolean("use_default_theme", false));
        if (preferences.contains("show_id_and_dc"))
            showIdAndDc.setConfigBool(preferences.getBoolean("show_id_and_dc", false));

        if (preferences.contains("google_cloud_translate_key"))
            googleCloudTranslateKey.setConfigString(preferences.getString("google_cloud_translate_key", null));
        if (preferences.contains("cache_path"))
            cachePath.setConfigString(preferences.getString("cache_path", null));

        if (preferences.contains("trans_to_lang"))
            translateToLang.setConfigString(preferences.getString("trans_to_lang", ""));
        if (preferences.contains("trans_input_to_lang"))
            translateInputLang.setConfigString(preferences.getString("trans_input_to_lang", "en"));

        if (preferences.contains("opencc_to_lang"))
            ccToLang.setConfigString(preferences.getString("opencc_to_lang", null));
        if (preferences.contains("opencc_input_to_lang"))
            ccInputLang.setConfigString(preferences.getString("opencc_input_to_lang", null));

        if (preferences.contains("tabsTitleType"))
            tabsTitleType.setConfigInt(preferences.getInt("tabsTitleType", NekoXConfig.TITLE_TYPE_TEXT));
        if (preferences.contains("confirmAVMessage"))
            confirmAVMessage.setConfigBool(preferences.getBoolean("confirmAVMessage", false));
        if (preferences.contains("askBeforeCall"))
            askBeforeCall.setConfigBool(preferences.getBoolean("askBeforeCall", false));
        if (preferences.contains("disableNumberRounding"))
            disableNumberRounding.setConfigBool(preferences.getBoolean("disableNumberRounding", false));

        if (preferences.contains("useSystemDNS"))
            useSystemDNS.setConfigBool(preferences.getBoolean("useSystemDNS", false));
        if (preferences.contains("customDoH"))
            customDoH.setConfigString(preferences.getString("customDoH", ""));

        if (preferences.contains("disableAppBarShadow"))
            disableAppBarShadow.setConfigBool(preferences.getBoolean("disableAppBarShadow", false));
        if (preferences.contains("mediaPreview"))
            mediaPreview.setConfigBool(preferences.getBoolean("mediaPreview", true));

        if (preferences.contains("proxy_auto_switch"))
            proxyAutoSwitch.setConfigBool(preferences.getBoolean("proxy_auto_switch", false));

        if (preferences.contains("openPGPApp"))
            openPGPApp.setConfigString(preferences.getString("openPGPApp", ""));
        if (preferences.contains("openPGPKeyId"))
            openPGPKeyId.setConfigLong(preferences.getLong("openPGPKeyId", 0L));

        if (preferences.contains("disableVibration"))
            disableVibration.setConfigBool(preferences.getBoolean("disableVibration", false));
        if (preferences.contains("autoPauseVideo"))
            autoPauseVideo.setConfigBool(preferences.getBoolean("autoPauseVideo", false));
        if (preferences.contains("disableProximityEvents"))
            disableProximityEvents.setConfigBool(preferences.getBoolean("disableProximityEvents", false));

        if (preferences.contains("ignoreContentRestrictions"))
            ignoreContentRestrictions.setConfigBool(preferences.getBoolean("ignoreContentRestrictions", true));
        if (preferences.contains("useChatAttachMediaMenu"))
            useChatAttachMediaMenu.setConfigBool(preferences.getBoolean("useChatAttachMediaMenu", true));
        if (preferences.contains("disableLinkPreviewByDefault"))
            disableLinkPreviewByDefault.setConfigBool(preferences.getBoolean("disableLinkPreviewByDefault", false));
        if (preferences.contains("sendCommentAfterForward"))
            sendCommentAfterForward.setConfigBool(preferences.getBoolean("sendCommentAfterForward", true));
        if (preferences.contains("restrictedResendAsNewMessage"))
            restrictedResendAsNewMessage.setConfigBool(preferences.getBoolean("restrictedResendAsNewMessage", false));
        if (preferences.contains("spyMode"))
            spyMode.setConfigBool(preferences.getBoolean("spyMode", true));
//        if (preferences.contains("increaseVoiceMessageQuality"))
//            increaseVoiceMessageQuality.setConfigBool(preferences.getBoolean("increaseVoiceMessageQuality", true));
//        if (preferences.contains("disableTrending"))
//            disableTrending.setConfigBool(preferences.getBoolean("disableTrending", true));
        if (preferences.contains("dontSendGreetingSticker"))
            dontSendGreetingSticker.setConfigBool(preferences.getBoolean("dontSendGreetingSticker", false));
        if (preferences.contains("hideTimeForSticker"))
            hideTimeForSticker.setConfigBool(preferences.getBoolean("hideTimeForSticker", false));
        if (preferences.contains("takeGIFasVideo"))
            takeGIFasVideo.setConfigBool(preferences.getBoolean("takeGIFasVideo", false));
        if (preferences.contains("maxRecentStickerCount"))
            maxRecentStickerCount.setConfigInt(preferences.getInt("maxRecentStickerCount", 20));
        if (preferences.contains("disableSwipeToNext"))
            disableSwipeToNext.setConfigBool(preferences.getBoolean("disableSwipeToNext", true));
        if (preferences.contains("disableRemoteEmojiInteractions"))
            disableRemoteEmojiInteractions.setConfigBool(preferences.getBoolean("disableRemoteEmojiInteractions", true));
        if (preferences.contains("disableChoosingSticker"))
            disableChoosingSticker.setConfigBool(preferences.getBoolean("disableChoosingSticker", false));

        if (preferences.contains("disableAutoDownloadingWin32Executable"))
            disableAutoDownloadingWin32Executable.setConfigBool(preferences.getBoolean("disableAutoDownloadingWin32Executable", true));
        if (preferences.contains("disableAutoDownloadingArchive"))
            disableAutoDownloadingArchive.setConfigBool(preferences.getBoolean("disableAutoDownloadingArchive", true));

        if (preferences.contains("enableStickerPin"))
            enableStickerPin.setConfigBool(preferences.getBoolean("enableStickerPin", false));
        if (preferences.contains("useMediaStreamInVoip"))
            useMediaStreamInVoip.setConfigBool(preferences.getBoolean("useMediaStreamInVoip", false));
        if (preferences.contains("customAudioBitrate"))
            customAudioBitrate.setConfigInt(preferences.getInt("customAudioBitrate", 32));
        if (preferences.contains("disableGroupVoipAudioProcessing"))
            disableGroupVoipAudioProcessing.setConfigBool(preferences.getBoolean("disableGroupVoipAudioProcessing", false));
    }

    public static class DatacenterInfo {

        public int id;

        public long pingId;
        public long ping;
        public boolean checking;
        public boolean available;
        public long availableCheckTime;

        public DatacenterInfo(int i) {
            id = i;
        }
    }

    public static boolean fixDriftingForGoogleMaps() {
        return !useOSMDroidMap.Bool() && mapDriftingFixForGoogleMaps.Bool();
    }
}
