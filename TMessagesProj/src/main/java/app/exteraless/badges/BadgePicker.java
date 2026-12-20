package app.exteraless.badges;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.exteraless.appearance.FloatingDockConfig;
import app.exteraless.settingslist.ExpressiveStyle;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AnimatedEmojiDrawable;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.SelectAnimatedEmojiDialog;

public final class BadgePicker extends BottomSheet {

    public interface OnApply {
        void run(long documentId, String text);
    }

    private long selectedDocument;

    public static void show(BaseFragment fragment, long documentId, String text, OnApply apply) {
        Context context = fragment.getParentActivity();
        if (context == null || fragment.isFinished || fragment.isRemovingFromStack()) return;
        fragment.showDialog(new BadgePicker(fragment, context, documentId, text, apply));
    }

    private BadgePicker(BaseFragment fragment, Context context, long documentId, String text, OnApply apply) {
        super(context, true, fragment.getResourceProvider());
        selectedDocument = documentId;
        setBackgroundColorKey(Theme.key_dialogBackground);
        setCanDismissWithSwipe(false);

        LinearLayout content = new LinearLayout(context) {
            @Override
            protected void onMeasure(int widthSpec, int heightSpec) {
                int maxHeight = MeasureSpec.getMode(heightSpec) == MeasureSpec.UNSPECIFIED
                        ? dp(500) : MeasureSpec.getSize(heightSpec);
                super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(Math.min(dp(500), maxHeight), MeasureSpec.EXACTLY));
            }
        };
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(12), dp(16), dp(8));
        content.setFocusableInTouchMode(true);

        TextView title = new TextView(context);
        title.setText(documentId == 0 ? FloatingDockConfig.tr("Новый бейдж", "New badge")
                : FloatingDockConfig.tr("Редактировать бейдж", "Edit badge"));
        title.setTextSize(21);
        title.setTypeface(AndroidUtilities.bold());
        title.setTextColor(getThemedColor(Theme.key_dialogTextBlack));
        content.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 4, 0, 4, 12));

        int surface = ExpressiveStyle.mix(getThemedColor(Theme.key_dialogBackground),
                getThemedColor(Theme.key_dialogTextBlack), .07f);
        LinearLayout previewRow = new LinearLayout(context);
        previewRow.setGravity(Gravity.CENTER_VERTICAL);
        previewRow.setBackground(Theme.createRoundRectDrawable(dp(20), surface));
        content.addView(previewRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 60, 0, 0, 0, 8));

        FrameLayout previewTile = new FrameLayout(context);
        previewTile.setBackground(Theme.createRoundRectDrawable(dp(14),
                ExpressiveStyle.mix(surface, getThemedColor(Theme.key_featuredStickers_addButton), .18f)));
        previewRow.addView(previewTile, LayoutHelper.createLinear(44, 44, 8, 0, 4, 0));

        ImageView previewView = new ImageView(context);
        AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable preview =
                new AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable(previewView, dp(30));
        previewView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        previewView.setImageDrawable(preview);
        previewTile.addView(previewView, LayoutHelper.createFrame(32, 32, Gravity.CENTER));

        ImageView placeholder = new ImageView(context);
        placeholder.setImageResource(R.drawable.msg_emoji_smiles);
        placeholder.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        placeholder.setColorFilter(getThemedColor(Theme.key_dialogTextGray2));
        previewTile.addView(placeholder, LayoutHelper.createFrame(24, 24, Gravity.CENTER));

        EditText caption = new EditText(context);
        caption.setSingleLine(true);
        caption.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        caption.setBackground(null);
        caption.setTextSize(15);
        caption.setTextColor(getThemedColor(Theme.key_dialogTextBlack));
        caption.setHintTextColor(getThemedColor(Theme.key_dialogTextGray2));
        caption.setHint(FloatingDockConfig.tr("Подпись (необязательно)", "Caption (optional)"));
        caption.setText(text);
        previewRow.addView(caption, new LinearLayout.LayoutParams(0, LayoutHelper.MATCH_PARENT, 1f));

        TextView confirm = new TextView(context);
        confirm.setText(getString(R.string.Apply));
        confirm.setTextSize(16);
        confirm.setTypeface(AndroidUtilities.bold());
        confirm.setGravity(Gravity.CENTER);
        int accent = getThemedColor(Theme.key_featuredStickers_addButton) | 0xff000000;
        confirm.setTextColor(ExpressiveStyle.ink(accent));
        confirm.setBackground(Theme.createSimpleSelectorRoundRectDrawable(dp(25), accent,
                ExpressiveStyle.mix(accent, getThemedColor(Theme.key_dialogTextBlack), .12f)));

        SelectAnimatedEmojiDialog picker = new SelectAnimatedEmojiDialog(fragment, context, false, null,
                SelectAnimatedEmojiDialog.TYPE_EMOJI_STATUS, false, fragment.getResourceProvider(), 0) {
            @Override
            protected boolean willApplyEmoji(View emojiView, Long id, TLRPC.Document document, TL_stars.TL_starGiftUnique gift, Integer until) {
                return false;
            }

            @Override
            protected void onEmojiSelected(View emojiView, Long id, TLRPC.Document document, TL_stars.TL_starGiftUnique gift, Integer until) {
                if (id == null || id == 0 || gift != null) return;
                selectedDocument = id;
                if (document != null) {
                    AnimatedEmojiDrawable.getDocumentFetcher(fragment.getCurrentAccount()).putDocument(document);
                }
                setSelected(id);
                preview.set(id, true);
                placeholder.setVisibility(View.GONE);
                confirm.setEnabled(true);
                confirm.setAlpha(1f);
            }
        };
        picker.setDrawBackground(false);
        picker.setLongPressEnabled(false);
        setOnShowListener(dialog -> picker.onShow(this::dismiss));
        content.addView(picker, new LinearLayout.LayoutParams(LayoutHelper.MATCH_PARENT, 0, 1f));
        content.addView(confirm, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 50, 0, 8, 0, 0));

        if (documentId != 0) {
            picker.setSelected(documentId);
            preview.set(documentId, false);
            placeholder.setVisibility(View.GONE);
        }
        confirm.setEnabled(documentId != 0);
        confirm.setAlpha(documentId != 0 ? 1f : .45f);
        confirm.setOnClickListener(v -> {
            if (selectedDocument == 0 || fragment.isFinished || fragment.isRemovingFromStack()) return;
            AndroidUtilities.hideKeyboard(caption);
            dismiss();
            apply.run(selectedDocument, caption.getText().toString());
        });
        previewView.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                preview.attach();
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                preview.detach();
            }
        });

        setCustomView(content);
        content.requestFocus();
    }
}
