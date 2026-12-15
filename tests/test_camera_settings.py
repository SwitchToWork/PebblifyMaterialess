"""Exercise the camera group's real counter and toggle against saved settings."""
import subprocess
from pathlib import Path

from java_source import java_block


def test_camera_group(tmp_path):
    root = Path(__file__).resolve().parents[1]
    page = (root / 'TMessagesProj/src/main/java/app/exteraless/settings/OpenExteraChatsActivity.java').read_text('utf-8')
    methods = '\n'.join(java_block(page, signature) for signature in (
        'private static int count(boolean', 'private static int cameraSettingsTotal()',
        'private static int cameraSettingsSelected()', 'private void toggleAllCameraSettings()'))
    code = '''class CameraGroup {
    static final int CAMERA_TYPE_CAMERA_X = 2, CAMERA_TYPE_TELEGRAM = 3;
    static int type;
    static boolean dual, seamless;
    static class Item {
        boolean value;
        boolean Bool() { return value; }
        void setConfigBool(boolean value) { this.value = value; }
    }
    static class ChatsConfig {
        static int cameraType() { return type; }
        static Item extendedFramesPerSecond = new Item(), cameraStabilization = new Item(),
                cameraMirrorMode = new Item(), startWithWideAngleCamera = new Item();
    }
    static boolean isSeamlessSwitchingAvailable() { return dual; }
    static boolean isSeamlessSwitchingEnabled() { return seamless; }
    static void setSeamlessSwitching(boolean value) { seamless = value; }
    void reloadList() {}
    // METHODS
    public static void main(String[] args) {
        CameraGroup page = new CameraGroup();
        Item[] items = {ChatsConfig.extendedFramesPerSecond, ChatsConfig.cameraStabilization,
                ChatsConfig.cameraMirrorMode, ChatsConfig.startWithWideAngleCamera};
        for (type = 1; type <= 3; type++) for (int state = 0; state < 64; state++) {
            dual = (state & 32) != 0;
            seamless = (state & 16) != 0;
            for (int i = 0; i < items.length; i++) items[i].value = (state & (1 << i)) != 0;
            int shown = (type == 2 ? 15 : 3) | (type != 3 && dual ? 16 : 0);
            String scenario = "camera=" + type + " initial=" + state;
            assert cameraSettingsTotal() == Integer.bitCount(shown) : scenario;
            assert cameraSettingsSelected() == Integer.bitCount(state & shown) : scenario;
            boolean enable = (state & shown) == 0;
            for (int click = 0; click < 2; click++) {
                page.toggleAllCameraSettings();
                for (int i = 0; i < items.length; i++) {
                    boolean expected = (shown & (1 << i)) != 0 ? enable : (state & (1 << i)) != 0;
                    assert items[i].value == expected : scenario + " item=" + i + " click=" + click;
                }
                assert seamless == (type == 3 ? (state & 16) != 0 : dual && enable) : scenario;
                assert cameraSettingsSelected() == (enable ? cameraSettingsTotal() : 0) : scenario;
                enable = !enable;
            }
        }
    }
}'''
    file = tmp_path / 'CameraGroup.java'
    file.write_text(code.replace('// METHODS', methods), encoding='utf-8')
    subprocess.run(['javac', '-encoding', 'UTF-8', file], check=True)
    subprocess.run(['java', '-ea', '-cp', tmp_path, 'CameraGroup'], check=True)
