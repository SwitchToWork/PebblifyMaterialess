"""Verify that the forum sidebar fits the unread badge and its animation."""
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

from java_source import java_block

CELL = Path(__file__).resolve().parents[1] / "TMessagesProj/src/main/java/org/telegram/ui/Cells/DialogCell.java"


@unittest.skipUnless(shutil.which("java"), "JDK required")
class ForumSidebarTest(unittest.TestCase):
    def test_sidebar_bounds(self):
        source = CELL.read_text(encoding="utf-8")
        methods = "\n".join(java_block(source, signature) for signature in (
            "private float getCompactRowWidth()", "private static void transformCounter(",
        ))
        harness = """
class ForumSidebarTest {
    static int dp(float value) { return (int) Math.ceil(value); }
    static final float BADGE_TEXT_PADDING = 6.333f;

    static class RightSlidingDialogContainer {
        static int width;
        static int getRightPaddingSize() { return width; }
    }

    static class ViewGroup {
        static class MarginLayoutParams {
            int rightMargin;
        }
    }

    final ViewGroup.MarginLayoutParams params = new ViewGroup.MarginLayoutParams();
    int left;
    int getLeft() { return left; }
    int getMeasuredWidth() { return 340; }
    Object getLayoutParams() { return params; }

    record RectF(float left, float right) {
        float width() { return right - left; }
        float centerX() { return (left + right) / 2f; }
        float centerY() { return 10f; }
    }

    static class Canvas {
        float translation;
        float scale = 1f;
        float pivot;
        void translate(float x, float y) { translation += x; }
        void scale(float x, float y, float cx, float cy) { scale = x; pivot = cx; }
        float map(float x) { return (x - pivot) * scale + pivot + translation; }
    }

    // METHODS

    static float checkBadge(float rail, RectF bounds, float textWidth, float scale) {
        Canvas canvas = new Canvas();
        transformCounter(canvas, bounds, textWidth, scale, rail);
        assert canvas.map(bounds.left() - 2) >= -0.01f;
        assert canvas.map(bounds.right() + 2) <= rail + 0.01f;
        assert canvas.map(bounds.left() + dp(BADGE_TEXT_PADDING) + textWidth) <= rail + 0.01f;
        assert canvas.scale > 0;
        return canvas.scale;
    }

    public static void main(String[] args) {
        ForumSidebarTest row = new ForumSidebarTest();
        for (int rail : new int[]{74, 76}) {
            RightSlidingDialogContainer.width = rail;
            for (int margin : new int[]{0, 10}) {
                row.left = row.params.rightMargin = margin;
                float compact = row.getCompactRowWidth();
                assert compact == rail - margin * 2;
                assert checkBadge(compact, new RectF(compact - 19, compact + 2), 8, 1) == 1;
                checkBadge(compact, new RectF(-5, 58), 50, 1.1f);
                assert checkBadge(compact, new RectF(-38, 58), 83, 1) < 1;
                checkBadge(compact, new RectF(39, 61), 50, 1.1f);
            }
        }
        Canvas expanded = new Canvas();
        transformCounter(expanded, new RectF(280, 339), 46, 1, 0);
        assert expanded.map(280) == 280 && expanded.map(339) == 339;
    }
}
"""
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "ForumSidebarTest.java"
            path.write_text(harness.replace("// METHODS", methods))
            subprocess.run(["java", "-ea", str(path)], check=True)
