/*
 * Nerdgram — Server Status Panel
 * Token entry form: server base URL + Bearer token, save / connect,
 * error/success feedback, opens StatusPanelFragment on success.
 */
package ir.pouyatx.nerdgram.status;

import android.content.Context;
import android.graphics.Typeface;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RLottieImageView;

public class StatusTokenEntryFragment extends BaseFragment {

    private EditTextBoldCursor urlInput;
    private EditTextBoldCursor tokenInput;
    private TextView statusText;
    private TextView connectButton;
    private final StatusApiClient client = new StatusApiClient();

    @Override
    public boolean onFragmentCreate() {
        return super.onFragmentCreate();
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(org.telegram.messenger.R.drawable.ic_ab_back);
        actionBar.setTitle("Server Monitoring");
        actionBar.setAllowOverlayTitle(true);
        actionBar.setBackgroundColor(0xFF12172B);
        actionBar.setTitleColor(0xFFE8ECF5);
        actionBar.setItemsColor(0xFFE8ECF5, false);
        actionBar.setItemsBackgroundColor(0x2E43A047, false);

        ScrollView scrollView = new ScrollView(context);
        scrollView.setBackgroundColor(0xFF12172B);
        scrollView.setFillViewport(true);

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(16f), AndroidUtilities.dp(20f), AndroidUtilities.dp(24f));
        scrollView.addView(content, LayoutHelper.createScroll(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP));

        TextView title = new TextView(context);
        title.setTextSize(18f);
        title.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        title.setTextColor(0xFFE8ECF5);
        title.setText("Server Monitoring");
        content.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 4, 0, 0));

        TextView desc = new TextView(context);
        desc.setTextSize(13f);
        desc.setTextColor(0xFF8A93B2);
        desc.setText("Enter server URL and Bearer token. The token is stored on-device.");
        content.addView(desc, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 16, 0, 0));

        urlInput = new EditTextBoldCursor(context);
        urlInput.setText("https://");
        urlInput.setHint("https://panel.example.com");
        urlInput.setHintTextColor(0xFF4B5578);
        urlInput.setTextColor(0xFFE8ECF5);
        urlInput.setCursorColor(0xFF43A047);
        urlInput.setInputType(InputType.TYPE_TEXT_VARIATION_URI | InputType.TYPE_CLASS_TEXT);
        urlInput.setSingleLine(true);
        urlInput.setTextSize(15f);
        urlInput.setBackgroundDrawable(null);
        urlInput.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        content.addView(urlInput, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 42, 0, 8, 0, 8, 0, 0));

        tokenInput = new EditTextBoldCursor(context);
        tokenInput.setHint("Bearer token");
        tokenInput.setHintTextColor(0xFF4B5578);
        tokenInput.setTextColor(0xFFE8ECF5);
        tokenInput.setCursorColor(0xFF43A047);
        tokenInput.setInputType(InputType.TYPE_TEXT_VARIATION_PASSWORD | InputType.TYPE_CLASS_TEXT);
        tokenInput.setSingleLine(true);
        tokenInput.setTextSize(15f);
        tokenInput.setBackgroundDrawable(null);
        tokenInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        content.addView(tokenInput, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 42, 0, 0, 0, 8, 0, 0));

        connectButton = new TextView(context);
        connectButton.setTextSize(15f);
        connectButton.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        connectButton.setTextColor(0xFFFFFFFF);
        connectButton.setGravity(Gravity.CENTER);
        connectButton.setText("Save & Connect");
        connectButton.setBackgroundDrawable(rounded(0xFF43A047, 12f));
        content.addView(connectButton, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 0, 16, 0, 8, 0, 0));
        connectButton.setOnClickListener(v -> tryConnect());

        statusText = new TextView(context);
        statusText.setTextSize(13f);
        statusText.setTextColor(0xFF8A93B2);
        statusText.setGravity(Gravity.CENTER);
        content.addView(statusText, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 12, 0, 0, 0, 0));

        return scrollView;
    }

    private android.graphics.drawable.Drawable rounded(int color, float radiusDp) {
        android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
        gd.setColor(color);
        gd.setCornerRadius(AndroidUtilities.dp(radiusDp));
        return gd;
    }

    private void tryConnect() {
        String url = urlInput.getText() == null ? "" : urlInput.getText().toString().trim();
        String token = tokenInput.getText() == null ? "" : tokenInput.getText().toString().trim();
        if (TextUtils.isEmpty(url) || url.equals("https://")) {
            statusText.setTextColor(0xFFE57373);
            statusText.setText("Enter the server address");
            return;
        }
        if (url.toLowerCase(java.util.Locale.ROOT).startsWith("http://")) {
            statusText.setTextColor(0xFFE57373);
            statusText.setText("Use an https:// address — plain HTTP would expose your token");
            return;
        }
        if (TextUtils.isEmpty(token)) {
            statusText.setTextColor(0xFFE57373);
            statusText.setText("Enter the token");
            return;
        }
        statusText.setTextColor(0xFF8A93B2);
        statusText.setText("Checking connection…");
        connectButton.setEnabled(false);
        connectButton.setAlpha(0.6f);

        client.setToken(token);
        client.fetchStatus(url, new StatusApiClient.Callback() {
            @Override
            public void onSuccess(org.json.JSONObject body) {
                AndroidUtilities.runOnUIThread(() -> {
                    connectButton.setEnabled(true);
                    connectButton.setAlpha(1f);
                    try {
                        StatusStorage.save(getContext(), url, token);
                    } catch (Exception ignore) {
                    }
                    statusText.setTextColor(0xFF66BB6A);
                    statusText.setText("Connected ✓");
                    StatusPanelFragment panel = new StatusPanelFragment();
                    presentFragment(panel);
                });
            }

            @Override
            public void onError(String message, boolean authError) {
                AndroidUtilities.runOnUIThread(() -> {
                    connectButton.setEnabled(true);
                    connectButton.setAlpha(1f);
                    statusText.setTextColor(0xFFE57373);
                    statusText.setText(authError ? "Invalid token" : "Connection failed: " + message);
                });
            }
        });
    }
}
