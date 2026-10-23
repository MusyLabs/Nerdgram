package tw.nekomimi.nekogram.settings;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.ui.ActionBar.BaseFragment;

import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;

// Stub: original implementation depends on APIs dropped in v13.0.2 rebase
// (UniversalAdapter, UItem, TextSettingsCellFactory, etc.)
public class NekoAppearanceSettingsActivity extends BaseNekoSettingsActivity {

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new BaseListAdapter(context) {};
    }

    @Override
    protected String getActionBarTitle() {
        return "Appearance";
    }

    @Override
    public View createView(Context context) {
        FrameLayout frameLayout = new FrameLayout(context);
        TextView textView = new TextView(context);
        textView.setText("Not available in this build");
        frameLayout.addView(textView);
        return frameLayout;
    }
}
