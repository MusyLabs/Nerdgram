package tw.nekomimi.nekogram.settings;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.TranslateController;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextRadioCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import tw.nekomimi.nekogram.NekoConfig;
import tw.nekomimi.nekogram.translator.Translator;

/**
 * Language selector for translation target (TYPE_TARGET) and
 * do-not-translate languages (TYPE_RESTRICTED).
 * Standalone BaseFragment port of upstream Nekogram's screen,
 * adapted to Nerdgram's old-style settings stack.
 */
public class NekoLanguagesSelectActivity extends BaseFragment {

    public static final int TYPE_RESTRICTED = 0;
    public static final int TYPE_TARGET = 1;

    private static final List<String> RESTRICTED_LIST = Arrays.asList(
            "af", "am", "ar", "az", "be", "bg", "bn", "bs", "ca", "ceb",
            "co", "cs", "cy", "da", "de", "el", "en", "eo", "es", "et",
            "eu", "fa", "fi", "fil", "fr", "fy", "ga", "gd", "gl", "gu",
            "ha", "haw", "he", "hi", "hmn", "hr", "ht", "hu", "hy", "id",
            "ig", "is", "it", "ja", "jv", "ka", "kk", "km", "kn", "ko",
            "ku", "ky", "la", "lb", "lo", "lt", "lv", "mg", "mi", "mk",
            "ml", "mn", "mr", "ms", "mt", "my", "ne", "nl", "no", "ny",
            "pa", "pl", "ps", "pt", "ro", "ru", "sd", "si", "sk", "sl",
            "sm", "sn", "so", "sq", "sr", "st", "su", "sv", "sw", "ta",
            "te", "tg", "th", "tr", "uk", "ur", "uz", "vi", "xh", "yi",
            "yo", "zh", "zu");

    private final int currentType;

    private final ArrayList<LocaleInfo> allLanguages = new ArrayList<>();
    private final ArrayList<LocaleInfo> sortedLanguages = new ArrayList<>();
    private final ArrayList<LocaleInfo> searchResult = new ArrayList<>();
    private boolean searchWas;
    private Runnable searchRunnable;
    private String lastSearchString;

    private ArrayList<String> restrictedLanguages;

    private RecyclerListView listView;
    private ListAdapter listAdapter;

    public NekoLanguagesSelectActivity(int type) {
        this.currentType = type;
    }

    @Override
    public boolean onFragmentCreate() {
        fillLanguages();
        return super.onFragmentCreate();
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(getActionBarTitle());
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        var menu = actionBar.createMenu();
        var searchItem = menu.addItem(0, R.drawable.outline_header_search).setIsSearchField(true)
                .setActionBarMenuItemSearchListener(new ActionBarMenuItem.ActionBarMenuItemSearchListener() {
                    @Override
                    public void onSearchCollapse() {
                        search(null);
                    }

                    @Override
                    public void onTextChanged(EditText editText) {
                        search(editText.getText().toString());
                    }
                });
        searchItem.setSearchFieldHint(LocaleController.getString(R.string.Search));

        fragmentView = new FrameLayout(context);
        var contentView = (FrameLayout) fragmentView;
        contentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        listView.setVerticalScrollBarEnabled(false);
        contentView.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        listView.setAdapter(listAdapter = new ListAdapter(context));
        listView.setOnItemClickListener((view, position) -> {
            LocaleInfo localeInfo = searchWas ? searchResult.get(position) : sortedLanguages.get(position);
            if (localeInfo == null) {
                return;
            }
            if (currentType == TYPE_RESTRICTED) {
                boolean remove = restrictedLanguages.contains(localeInfo.langCode);
                if (remove) {
                    restrictedLanguages.removeIf(s -> s != null && s.equals(localeInfo.langCode));
                } else {
                    restrictedLanguages.add(localeInfo.langCode);
                }
                Translator.saveRestrictedLanguages(restrictedLanguages);
                getMessagesController().getTranslateController().checkRestrictedLanguagesUpdate();
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(!remove);
                }
            } else {
                NekoConfig.setTranslationTarget(localeInfo.langCode);
                finishFragment();
            }
        });
        listView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
                    AndroidUtilities.hideKeyboard(getParentActivity().getCurrentFocus());
                }
            }
        });

        return fragmentView;
    }

    private void search(String text) {
        lastSearchString = text;
        if (searchRunnable != null) {
            Utilities.searchQueue.cancelRunnable(searchRunnable);
            searchRunnable = null;
        }
        if (TextUtils.isEmpty(text)) {
            searchWas = false;
            searchResult.clear();
            if (listAdapter != null) listAdapter.notifyDataSetChanged();
            return;
        }
        Utilities.searchQueue.postRunnable(searchRunnable = () -> {
            var results = new ArrayList<LocaleInfo>();
            var lowerQuery = text.toLowerCase();
            for (var language : allLanguages) {
                if (language.name.toString().toLowerCase().startsWith(lowerQuery) ||
                        language.nameEnglish.toString().toLowerCase().startsWith(lowerQuery) ||
                        language.nameLocalized.toString().toLowerCase().startsWith(lowerQuery)) {
                    results.add(language);
                }
            }
            AndroidUtilities.runOnUIThread(() -> {
                if (!text.equals(lastSearchString)) {
                    return;
                }
                searchWas = true;
                searchResult.clear();
                searchResult.addAll(results);
                if (listAdapter != null) listAdapter.notifyDataSetChanged();
            });
        }, 300);
    }

    private String getCurrentTargetLanguage() {
        var language = Translator.getCurrentTargetLanguage();
        if (currentType == TYPE_RESTRICTED) {
            language = Translator.stripLanguageCode(language);
        }
        return language;
    }

    private void fillLanguages() {
        if (currentType == TYPE_RESTRICTED) {
            restrictedLanguages = Translator.getRestrictedLanguages();
        }
        allLanguages.clear();
        Locale localeEn = Locale.forLanguageTag("en");
        for (String languageCode : currentType == TYPE_RESTRICTED ? RESTRICTED_LIST : Translator.getCurrentTargetLanguages()) {
            var localeInfo = new LocaleInfo(languageCode);
            Locale locale = Locale.forLanguageTag(languageCode);
            localeInfo.name = locale.getDisplayName(locale);
            localeInfo.nameEnglish = locale.getDisplayName(localeEn);
            localeInfo.nameLocalized = locale.getDisplayName();
            allLanguages.add(localeInfo);
        }
        sortedLanguages.clear();
        sortedLanguages.addAll(allLanguages);
        if (currentType == TYPE_TARGET) {
            sortedLanguages.add(0, new LocaleInfo("app"));
        }
        Collections.sort(sortedLanguages, (o1, o2) -> {
            if (currentType == TYPE_TARGET) {
                if (o1.langCode.equals("app")) {
                    return -1;
                } else if (o2.langCode.equals("app")) {
                    return 1;
                } else if (NekoConfig.translationTarget.equals(o1.langCode)) {
                    return -1;
                } else if (NekoConfig.translationTarget.equals(o2.langCode)) {
                    return 1;
                }
            } else if (currentType == TYPE_RESTRICTED) {
                if (o1.langCode.equals(getCurrentTargetLanguage())) {
                    return -1;
                } else if (o2.langCode.equals(getCurrentTargetLanguage())) {
                    return 1;
                } else if (restrictedLanguages.contains(o1.langCode) && !restrictedLanguages.contains(o2.langCode)) {
                    return -1;
                } else if (!restrictedLanguages.contains(o1.langCode) && restrictedLanguages.contains(o2.langCode)) {
                    return 1;
                }
            }
            return 0;
        });
    }

    public static boolean toggleLanguage(String language, boolean doNotTranslate) {
        if (language == null) {
            return false;
        }
        var restrictedLanguages = Translator.getRestrictedLanguages();
        if (!doNotTranslate) {
            restrictedLanguages.removeIf(s -> s != null && s.equals(language));
        } else {
            restrictedLanguages.add(language);
        }
        Translator.saveRestrictedLanguages(restrictedLanguages);
        TranslateController.invalidateSuggestedLanguageCodes();
        return true;
    }

    private String getActionBarTitle() {
        return currentType == TYPE_RESTRICTED
                ? LocaleController.getString(R.string.DoNotTranslate)
                : LocaleController.getString(R.string.TranslationTarget);
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {
        private final Context mContext;

        ListAdapter(Context context) {
            mContext = context;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return true;
        }

        @Override
        public int getItemCount() {
            return (searchWas ? searchResult : sortedLanguages).size();
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view;
            if (currentType == TYPE_TARGET) {
                view = new TextRadioCell(mContext);
            } else {
                view = new TextCheckCell(mContext);
            }
            view.setLayoutParams(new RecyclerView.LayoutParams(RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT));
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            LocaleInfo localeInfo = searchWas ? searchResult.get(position) : sortedLanguages.get(position);
            boolean divider = position < getItemCount() - 1;
            if (currentType == TYPE_TARGET) {
                TextRadioCell cell = (TextRadioCell) holder.itemView;
                boolean checked = NekoConfig.translationTarget.equals(localeInfo.langCode);
                if (localeInfo.langCode.equals("app")) {
                    cell.setTextAndCheck(LocaleController.getString(R.string.TranslationTargetApp), checked, divider);
                } else {
                    cell.setTextAndValueAndCheck(localeInfo.name, localeInfo.nameLocalized, checked, false, divider);
                }
            } else {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                boolean checked = restrictedLanguages.contains(localeInfo.langCode);
                cell.setTextAndCheck(localeInfo.name, checked, divider);
            }
        }
    }

    public static class LocaleInfo {
        public CharSequence name;
        public CharSequence nameEnglish;
        public CharSequence nameLocalized;
        public String langCode;

        public LocaleInfo(String langCode) {
            this.langCode = langCode;
        }
    }
}
