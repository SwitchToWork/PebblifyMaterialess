package app.materialless.zoomtest;

import android.animation.*;
import android.content.Context;
import android.graphics.Canvas;
import android.view.*;
import java.util.List;

// Camera controls use deterministic lens data and the same frame scheduler as the Android view.
class CameraControls extends View {
    final InstantCameraZoomSlider zoomSlider;
    final LegacyControl zoomControlView = new LegacyControl();
    CameraSession cameraSession;
    Camera2Session camera2SessionCurrent;
    CameraXSession cameraXSession;
    boolean useCameraX, useCamera2, useRatioZoom, maybePinchToZoomTouchMode, isInPinchToZoomTouchMode;
    boolean hasLockedZoom;
    int pointerId1 = 0, pointerId2 = 1;
    float lockedZoom, pinchScale;
    ValueAnimator volumeZoomAnimator, finishZoomTransition;
    View switchCameraButton, cameraContainer, textureOverlayView;
    ValueAnimator cameraFlipAnimator;
    boolean cameraReady = true, bothCameras, flipAnimationInProgress;
    Object cameraThread = new Object();
    int swaps;
    static class Icon { void setCurrentFrame(int f) {} void start() {} }
    Icon switchCameraDrawable;
    boolean isCameraSessionInitiated() { return true; }
    void switchCamera() { swaps++; }
    CameraControls(Context context, InstantCameraZoomSlider view) {
        super(context);
        zoomSlider = view;
        switchCameraButton = new View(context);
        cameraContainer = new View(context);
        textureOverlayView = new View(context);
    }
    // CONTROLS
}
class LegacyControl {
    void setZoom(float value, boolean animate) {}
    boolean isTouch() { return false; }
}
class Utilities {
    static float clamp(float value, float max, float min) { return Math.max(min, Math.min(max, value)); }
    static float clamp01(float value) { return clamp(value, 1, 0); }
}
class ChatsConfig {
    static final ChatsConfig zoomSlider = new ChatsConfig(), startWithWideAngleCamera = new ChatsConfig(),
            staticZoom = new ChatsConfig();
    boolean Bool() { return this == zoomSlider; }
}
class Camera {
    static class Parameters {
        boolean isZoomSupported() { return true; }
        List<Integer> getZoomRatios() { return List.of(100, 150, 200, 300, 500); }
    }
    Parameters getParameters() { return new Parameters(); }
}
class CameraInfo {
    final boolean front;
    CameraInfo(boolean front) { this.front = front; }
    Camera getCamera() { return new Camera(); }
    boolean isFrontface() { return front; }
}
class CameraSession {
    final CameraInfo cameraInfo;
    CameraSession(boolean front) { cameraInfo = new CameraInfo(front); }
    boolean isInitied() { return true; }
    void setZoom(float value) {}
}
class Camera2Session {
    String cameraId = "rear";
    boolean isInitiated() { return true; }
    boolean isFront() { return false; }
    int getRecordingFrameRate() { return 30; }
    float getMinZoom() { return .5f; }
    float getMaxZoom() { return 5f; }
    float ratio = 1f;
    float getZoom() { return ratio; }
    void setZoom(float value) { ratio = value; }
}
interface Observer<T> { void onChanged(T value); }
class LiveData<T> {
    T value;
    Observer<T> observer;
    T getValue() { return value; }
    void observeForever(Observer<T> o) { observer = o; o.onChanged(value); }
    void removeObserver(Observer<T> o) { if (observer == o) observer = null; }
}
class ZoomState {
    float getMinZoomRatio() { return .5f; }
    float getMaxZoomRatio() { return 5f; }
    float getLinearZoom() { return 0f; }
}
class CameraXSession extends ZoomState {
    final CameraXSession camera = this;
    final LiveData<ZoomState> state = new LiveData<>();
    float ratio = 1f;
    CameraXSession() { state.value = this; }
    CameraXSession getCameraInfo() { return this; }
    LiveData<ZoomState> getZoomState() { return state; }
    int getRecordingFrameRate() { return 30; }
    float getZoomRatio() { return ratio; }
    void setZoomRatio(float value) { ratio = value; }
    String getActiveCameraId() { return "rear"; }
    boolean isActiveCameraFrontface() { return false; }
    boolean isReady() { return true; }
}
class CameraLensStops {
    static float[] opticalZoomRatios(Context c, String id, float min) { return null; }
    static float[] buildToggleStops(float min, float max, float[] ratios) { return null; }
    static float[] buildRulerStops(float min, float max, float[] stops) { throw new AssertionError(); }
}
class AnimationProperties {
    abstract static class FloatProperty<T> {
        FloatProperty(String name) {}
        public abstract void setValue(T target, float value);
        public abstract Float get(T target);
    }
}
class BlurredBackgroundDrawable {
    void setRadius(float radius) {}
    void setBounds(int l, int t, int r, int b) {}
    void draw(Canvas canvas) {}
}
class Theme {
    interface ResourcesProvider {}
    static int key_chat_messagePanelBackground, key_featuredStickers_addButton, key_chats_actionIcon, key_chat_messagePanelText;
    static int getColor(int key, ResourcesProvider p) { return 0xffffffff; }
    static int multAlpha(int color, float alpha) { return color & 0xffffff | Math.round(android.graphics.Color.alpha(color) * alpha) << 24; }
}
