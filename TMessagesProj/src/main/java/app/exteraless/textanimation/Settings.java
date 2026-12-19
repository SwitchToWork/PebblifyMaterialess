package app.exteraless.textanimation;

import app.exteraless.appearance.MaterialMotion;
import app.exteraless.chats.ChatsConfig;

/**
 * Параметры анимации. В плагине их было около 50, в клиенте пользователю доступны 9
 * (см. ChatsConfig.textAnim*), остальные постоянны и равны значениям плагина по умолчанию.
 */
final class Settings {
    /** Главный переключатель. */
    boolean enabled = true;

    // ---- настраиваются в ChatsConfig ----
    int duration = 300;
    int blurDuration = 300;
    boolean blurEnabled = true;
    boolean slideEnabled = true;
    boolean cursorEnabled = true;
    boolean deleteAnimEnabled = true;
    boolean deleteGhostEnabled = true;
    int particleStyle = 0;
    boolean sendBurstEnabled = true;
    boolean hapticEnabled = false;

    // ---- постоянные (значения по умолчанию плагина) ----
    int blurRadius = 10;
    int blurTextDelay = 20;
    int slideDist = 20;
    boolean scaleEnabled = false;
    float scaleStart = 0.0f;
    boolean rotateEnabled = false;
    int rotateAngle = -15;
    int particleCount = 5;
    float particleSpeed = 1.0f;
    float particleSize = 1.0f;
    float particleSpread = 1.0f;
    int cursorSpeed = 25;
    int cursorWidth = 2;
    boolean cursorBlinkEnabled = true;
    int cursorBlinkPeriod = 1000;
    int cursorBlinkSmoothness = 24;
    boolean liquidCursorEnabled = false;
    int liquidScaleFactor = 15;
    int selectionCursorEffect = 0;
    int selectionLiquidStretch = 60;
    int selectionLiquidSide = 50;
    boolean ignoreSpaces = true;
    boolean animateAllLines = true;
    boolean debugMode = false;
    int easingCurve = 0;
    boolean insertWaveEnabled = true;
    int insertWaveStep = 25;
    int sendBurstPower = 100;
    boolean implodeEnabled = true;
    int implodeCount = 4;
    boolean glyphParticles = true;
    boolean charTriggersEnabled = true;
    boolean cursorPushParticles = true;
    boolean rtlEnabled = false;
    boolean colorFlashEnabled = true;
    int colorFlashStrength = 70;
    boolean particlesOverlayEnabled = true;

    // «Power mode» и «ветер по наклону» в клиент не переносились и всегда выключены.
    boolean powerModeEnabled = false;
    int powerComboWindow = 700;
    int powerShake = 4;
    boolean powerSparks = true;
    boolean powerShowCombo = true;
    boolean tiltWindEnabled = false;
    int tiltWindStrength = 100;

    Settings() {
    }

    /** Читает настройки из конфига клиента. Дёшево: только значения в памяти. */
    void load() {
        ChatsConfig.ensureLoaded();
        enabled = ChatsConfig.textAnimation.Bool() && MaterialMotion.enabled();
        int speed = clamp(ChatsConfig.textAnimSpeed.Int(), 100, 800);
        duration = speed;
        blurDuration = speed;
        blurEnabled = ChatsConfig.textAnimBlur.Bool();
        slideEnabled = ChatsConfig.textAnimSlide.Bool();
        cursorEnabled = ChatsConfig.textAnimCursor.Bool();
        deleteAnimEnabled = ChatsConfig.textAnimDelete.Bool();
        deleteGhostEnabled = deleteAnimEnabled;
        particleStyle = clamp(ChatsConfig.textAnimParticleStyle.Int(), 0, 5);
        sendBurstEnabled = ChatsConfig.textAnimSendBurst.Bool();
        hapticEnabled = ChatsConfig.textAnimHaptic.Bool();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
