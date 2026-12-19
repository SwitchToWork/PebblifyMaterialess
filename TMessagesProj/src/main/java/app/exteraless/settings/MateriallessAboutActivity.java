package app.exteraless.settings;


import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

import app.exteraless.settingslist.ExpressiveAbout;
import app.exteraless.appearance.FloatingDockConfig;
import app.exteraless.plugins.PluginsConstants;
import app.exteraless.features.BuiltInFeatures;

/**
 * Экран «О приложении» для materialless. Тело списка целиком отдаёт {@link ExpressiveAbout}:
 * сведения о сборке, Telegram API, SDK плагинов и ссылки проекта.
 */
public class MateriallessAboutActivity extends BaseFragment {

    private UniversalRecyclerView listView;
    private ExpressiveAbout about;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(FloatingDockConfig.tr("О приложении", "About"));
        actionBar.setOccupyStatusBar(!AndroidUtilities.isTablet());
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        final FrameLayout frameLayout = new FrameLayout(context);
        frameLayout.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundGray));
        fragmentView = frameLayout;
        if (BuiltInFeatures.expressiveSettings()) {
            styleHeader();
            about = new ExpressiveAbout(context,
                    url -> Browser.openUrl(getParentActivity(), url), this::getThemedColor);
            about.setHeroTexts("materialless", FloatingDockConfig.tr(
                    "Telegram с оформлением Material и плагинами exteraless",
                    "Telegram with Material styling and exteraless plugins"));
            refreshVersions();
        } else {
            about = null;
        }

        listView = new UniversalRecyclerView(this, this::fillItems, (item, view, position, x, y) -> {
            if (item.id == 1) Browser.openUrl(getParentActivity(), ExpressiveAbout.URL_SOURCE);
            else if (item.id == 2) Browser.openUrl(getParentActivity(), ExpressiveAbout.URL_CHANNEL);
            else if (item.id == 3) Browser.openUrl(getParentActivity(), ExpressiveAbout.URL_ISSUES);
            else if (item.id == 4) presentFragment(new MateriallessUpdateActivity());
            else if (item.id == 5) Browser.openUrl(getParentActivity(), ExpressiveAbout.URL_FAQ);
            else if (item.id == 6) Browser.openUrl(getParentActivity(), ExpressiveAbout.URL_PRIVACY);
        }, (item, view, position, x, y) -> false);
        if (about == null) listView.setSettingsSections();
        else listView.setSections();
        listView.setSectionsDrawBackground(true);
        listView.setClipToPadding(false);
        // ActionBarLayout measures the fragment below the bar, including the status bar.
        onInsets(mSystemInsets.left, mSystemInsets.top, mSystemInsets.right, mSystemInsets.bottom);
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT,
                LayoutHelper.MATCH_PARENT, Gravity.FILL));

        return fragmentView;
    }

    private void styleHeader() {
        actionBar.setCenterTitleAndGlass(true);
        actionBar.setSymmetricTitlePill(true);
        actionBar.doNotDrawCenterGlass = false;
        actionBar.setupGlass(getBaseSimpleGlass().factoryColor,
                org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl.simpleActionBar(getResourceProvider()));
        getBaseSimpleGlass().applyMaterialHeader(actionBar, getResourceProvider());
        actionBar.setTransparentHeaderSurface(true);
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (about != null) {
            about.addTo(items);
        } else {
            items.add(UItem.asHeader("materialless"));
            items.add(UItem.asButton(-101, FloatingDockConfig.tr("Версия", "Version"), BuildVars.displayVersion()).setEnabled(false));
            items.add(UItem.asButton(-102, FloatingDockConfig.tr("Сборка", "Build"), String.valueOf(BuildConfig.VERSION_CODE)).setEnabled(false));
            items.add(UItem.asButton(-103, "Telegram API", String.valueOf(TLRPC.LAYER)).setEnabled(false));
            items.add(UItem.asButton(-104, FloatingDockConfig.tr("API плагинов", "Plugins API"), PluginsConstants.SDK_VERSION).setEnabled(false));
            items.add(UItem.asShadow(null));
            items.add(UItem.asButton(1, R.drawable.msg_link, FloatingDockConfig.tr("Исходный код", "Source code")));
            items.add(UItem.asButton(2, R.drawable.msg_channel, FloatingDockConfig.tr("Канал проекта", "Project channel"), "@oppochatt"));
            items.add(UItem.asButton(3, R.drawable.msg_info, FloatingDockConfig.tr("Сообщить об ошибке", "Report a bug")));
            items.add(UItem.asButton(4, R.drawable.msg_download, FloatingDockConfig.tr("Обновления", "Updates")));
            items.add(UItem.asShadow(null));
            items.add(UItem.asButton(5, FloatingDockConfig.tr("Вопросы о Telegram", "Telegram FAQ")));
            items.add(UItem.asButton(6, FloatingDockConfig.tr("Политика конфиденциальности Telegram", "Telegram Privacy Policy")));
            items.add(UItem.asShadow(FloatingDockConfig.tr(
                    "Основан на exteraless, NagramX и Telegram. Дизайн exteraGram: @the8055u и @BlueprintDsgn.",
                    "Based on exteraless, NagramX and Telegram. exteraGram design: @the8055u and @BlueprintDsgn.")));
        }
        items.add(UItem.asShadow(null));
    }

    private void refreshVersions() {
        if (about == null) {
            return;
        }
        about.setVersions(BuildVars.displayVersion(), String.valueOf(TLRPC.LAYER),
                PluginsConstants.SDK_VERSION, String.valueOf(BuildConfig.VERSION_CODE));
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshVersions();
        if (about != null) {
            about.applyColors();
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    public void onInsets(int left, int top, int right, int bottom) {
        if (listView != null) {
            listView.setPadding(left, about == null ? 0 : AndroidUtilities.dp(8), right, bottom);
        }
    }
}
