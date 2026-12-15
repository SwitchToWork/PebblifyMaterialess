package app.exteraless.appearance;

import app.exteraless.appearance.FloatingDockConfig.AppearancePreset;

/** Palette and 24 dp vector data from Floating Dock 1.0.0 by @oppochatt. */
final class FloatingDockCatalog {
    private FloatingDockCatalog() {}

    static final AppearancePreset[] PRESETS = {
            new AppearancePreset("Классика", "Classic"),
            new AppearancePreset("Компактный", "Compact", "width_dp", 300, "height_dp", 56, "icon_size", 22,
                    "label_size", 11, "bottom_offset", 8, "elevation", 3),
            new AppearancePreset("Воздушный", "Airy", "width_dp", 0, "height_dp", 72, "bar_radius", 24,
                    "indicator_radius", 20, "label_size", 13, "elevation", 8),
            new AppearancePreset("Минимализм", "Minimal", "width_dp", 280, "height_dp", 56, "show_labels", false,
                    "animation_ms", 220, "elevation", 2),
            new AppearancePreset("Линза", "Lens", "width_dp", 0, "height_dp", 68, "bar_radius", 34,
                    "indicator_radius", 28, "tint", 7, "border_width", 1, "elevation", 5, "animation_ms", 280),
            new AppearancePreset("Контур", "Outline", "width_dp", 320, "height_dp", 60, "bar_radius", 20,
                    "indicator_radius", 14, "border_width", 1, "elevation", 0, "icon_size", 23, "animation_ms", 240),
            new AppearancePreset("Север", "Northern", "width_dp", 0, "height_dp", 68, "bar_color", "#142A36",
                    "bar_color_end", "#24514F", "bar_gradient", 2, "accent_color", "#C0F3DF",
                    "indicator_color", "#326457", "inactive_color", "#C7D9DF", "border_width", 1,
                    "border_color", "#456F75", "icon_scale", 110, "animation_curve", 3, "animation_ms", 300),
            new AppearancePreset("Штрих", "Stroke", "width_dp", 310, "height_dp", 60, "indicator_style", 2,
                    "indicator_weight", 3, "bar_radius", 20, "elevation", 0, "icon_lift", 2, "animation_curve", 4,
                    "animation_ms", 260),
            new AppearancePreset("Орбита", "Orbit", "height_dp", 68, "indicator_style", 1, "indicator_weight", 2,
                    "icon_scale", 115, "icon_lift", 2, "bar_radius", 30, "border_width", 1, "animation_curve", 3,
                    "animation_ms", 360),
            new AppearancePreset("Бумага", "Paper", "width_dp", 320, "height_dp", 60, "bar_radius", 16,
                    "bar_color", "#F5F1E8", "accent_color", "#6A4C35", "inactive_color", "#6B655D",
                    "border_color", "#D0C7B8", "border_width", 1, "elevation", 0, "indicator_style", 2,
                    "indicator_length", 32, "indicator_weight", 2, "label_weight", 0, "bar_padding", 10,
                    "button_gap", 4),
            new AppearancePreset("Графит", "Graphite", "width_dp", 0, "height_dp", 64, "bar_radius", 22,
                    "bar_color", "#24272C", "accent_color", "#F0F2F5", "inactive_color", "#B8BEC7",
                    "border_color", "#535961", "border_width", 1, "indicator_style", 1, "indicator_weight", 1,
                    "indicator_opacity", 65, "elevation", 0, "button_gap", 4, "icon_scale", 106, "label_tracking", 2),
            new AppearancePreset("Лагуна", "Lagoon", "width_dp", 0, "height_dp", 68, "bar_radius", 28,
                    "bar_color", "#D9F4EF", "bar_color_end", "#DDEFFC", "bar_gradient", 1, "accent_color", "#155F66",
                    "inactive_color", "#42636C", "indicator_style", 4, "indicator_length", 36, "indicator_weight", 3,
                    "label_font", 1, "icon_scale", 110, "bar_padding", 10, "label_gap", 8, "elevation", 3),
            new AppearancePreset("Закат", "Sunset", "height_dp", 70, "bar_radius", 28, "bar_color", "#3F263D",
                    "bar_color_end", "#693A38", "bar_gradient", 2, "accent_color", "#FFE2B8",
                    "inactive_color", "#E8CBD2", "indicator_color", "#86514D", "indicator_opacity", 70,
                    "indicator_radius", 18, "label_font", 1, "label_weight", 2, "icon_scale", 112, "icon_lift", 2,
                    "button_gap", 4, "animation_ms", 360),
            new AppearancePreset("Терминал", "Terminal", "width_dp", 0, "height_dp", 60, "bar_radius", 8,
                    "bar_color", "#121D1A", "accent_color", "#A4E4BC", "inactive_color", "#ADC6B9",
                    "border_color", "#385A49", "border_width", 1, "indicator_style", 5, "indicator_weight", 3,
                    "indicator_length", 24, "label_font", 2, "label_weight", 0, "label_tracking", 3, "label_gap", 8,
                    "button_gap", 6, "elevation", 0),
            new AppearancePreset("Ирис", "Iris", "width_dp", 0, "height_dp", 72, "bar_radius", 32,
                    "bar_color", "#ECE6FA", "bar_color_end", "#F8E9F0", "bar_gradient", 2, "accent_color", "#634A98",
                    "inactive_color", "#685C78", "indicator_color", "#D3C5EF", "indicator_radius", 22,
                    "indicator_opacity", 80, "label_font", 1, "icon_scale", 118, "icon_lift", 3, "bar_padding", 10,
                    "button_gap", 4, "elevation", 5),
            new AppearancePreset("Полярная ночь", "Polar night", "width_dp", 0, "height_dp", 68, "bar_radius", 28,
                    "bar_color", "#20263D", "bar_color_end", "#3B365E", "bar_gradient", 2, "accent_color", "#E5DDFC",
                    "inactive_color", "#C8C8DC", "indicator_color", "#574B7A", "indicator_style", 1,
                    "indicator_weight", 1, "indicator_opacity", 82, "border_color", "#514B6E", "border_width", 1,
                    "label_font", 1, "icon_scale", 110, "bar_padding", 10, "button_gap", 4, "animation_curve", 3,
                    "animation_ms", 340, "elevation", 3),
            new AppearancePreset("Мох", "Moss", "width_dp", 0, "height_dp", 66, "bar_radius", 24,
                    "bar_color", "#1F332B", "bar_color_end", "#30483A", "bar_gradient", 1, "accent_color", "#DCEBC5",
                    "inactive_color", "#C3D4C7", "indicator_color", "#526D59", "indicator_style", 5,
                    "indicator_length", 24, "indicator_weight", 2, "indicator_opacity", 90,
                    "border_color", "#496456", "border_width", 1, "icon_scale", 108, "icon_lift", 1,
                    "bar_padding", 9, "button_gap", 4, "elevation", 2),
            new AppearancePreset("Терракота", "Terracotta", "width_dp", 0, "height_dp", 68, "bar_radius", 26,
                    "bar_color", "#F3E2D5", "bar_color_end", "#E9CBBB", "bar_gradient", 1, "accent_color", "#70412D",
                    "inactive_color", "#725E53", "indicator_color", "#B57B5C", "indicator_style", 2,
                    "indicator_length", 36, "indicator_weight", 3, "border_color", "#D5B6A3", "border_width", 1,
                    "label_font", 0, "icon_scale", 108, "bar_padding", 10, "button_gap", 4, "animation_curve", 1,
                    "animation_ms", 300, "elevation", 2),
    };

    static String outline(String key) {
        return switch (key) {
            case "chats" -> "M3 3H21V18H8L3 22Z M5 5V17L7 16H19V5Z M7 8H17V10H7Z M7 12H14V14H7Z";
            case "contacts" -> "M12 2C5 2 5 12 12 12C19 12 19 2 12 2Z M12 4C16 4 16 10 12 10C8 10 8 4 12 4Z M3 22V18C3 11 21 11 21 18V22Z M5 20H19V18C19 14 5 14 5 18Z";
            case "calls" -> "M3 2H8L10 8L7 11L13 17L16 14L22 16V21C11 25 -1 13 3 2Z M5 4C3 13 12 22 20 19V18L17 17L14 20L4 10L8 7L7 4Z";
            case "settings" -> "M8 2H16V6H20V10H23V14H20V18H16V22H8V18H4V14H1V10H4V6H8Z M10 4V8H6V12H3H6V16H10V20H14V16H18V12H21H18V8H14V4Z M12 8C6 8 6 16 12 16C18 16 18 8 12 8Z M12 10C15 10 15 14 12 14C9 14 9 10 12 10Z";
            case "profile" -> "M12 1C-2 1 -2 23 12 23C26 23 26 1 12 1Z M12 3C24 3 24 21 12 21C0 21 0 3 12 3Z M12 5C6 5 6 13 12 13C18 13 18 5 12 5Z M12 7C15 7 15 11 12 11C9 11 9 7 12 7Z M5 19V17C5 12 19 12 19 17V19H17V17C17 15 7 15 7 17V19Z";
            case "saved" -> "M5 2H19V23L12 19L5 23Z M7 4V19L12 17L17 19V4Z";
            case "archive" -> "M2 3H22V9H20V22H4V9H2Z M4 5V7H20V5Z M6 9V20H18V9Z M8 12H16V14H8Z";
            case "search" -> "M10 2C-1 2 -1 18 10 18C14 18 17 15 18 12C20 2 10 2 10 2Z M10 4C18 4 18 16 10 16C2 16 2 4 10 4Z M15 17L17 15L23 21L21 23Z";
            case "compose" -> "M3 16L16 3L21 8L8 21L2 22Z M5 17L4 20L7 19L18 8L16 6Z M17 2L19 0L24 5L22 7Z";
            case "story" -> "M12 1C-2 1 -2 23 12 23C26 23 26 1 12 1Z M12 3C24 3 24 21 12 21C0 21 0 3 12 3Z M11 6H13V11H18V13H13V18H11V13H6V11H11Z";
            case "plugins" -> "M2 4H8V1H16V4H22V10H19V14H22V22H14V19H10V22H2V14H5V10H2Z M4 6V8H7V16H4V20H8V17H16V20H20V16H17V8H20V6H14V3H10V6Z";
            default -> null;
        };
    }

    static String geometric(String key) {
        return switch (key) {
            case "chats" -> "M2 3H22V17H9L3 23V17H2Z M6 7V9H18V7Z M6 11V13H14V11Z";
            case "contacts" -> "M8 2H16V10H8Z M3 14L8 12H16L21 14V22H3Z";
            case "calls" -> "M2 2H8V8L6 10L14 18L16 16H22V22H17L2 7Z";
            case "settings" -> "M7 1H17V5H22V19H17V23H7V19H2V5H7Z M9 9V15H15V9Z";
            case "profile" -> "M12 0L24 12L12 24L0 12Z M9 5V11H15V5Z M6 16V18H18V16L15 13H9Z";
            case "saved" -> "M5 2H19V22L12 17L5 22Z M9 6V8H15V6Z";
            case "archive" -> "M1 3H23V8H1Z M3 10H21V22H3Z M8 13V15H16V13Z";
            case "search" -> "M2 2H17V17H2Z M5 5V14H14V5Z M17 15L23 21L21 23L15 17Z";
            case "compose" -> "M2 17L17 2L22 7L7 22H2Z M6 17L8 19L18 9L16 7Z";
            case "story" -> "M7 1H17L23 7V17L17 23H7L1 17V7Z M10 6V10H6V14H10V18H14V14H18V10H14V6Z";
            case "plugins" -> "M2 2H11V11H2Z M13 2H22V11H13Z M2 13H11V22H2Z M13 13H22V22H13Z";
            default -> null;
        };
    }

}
