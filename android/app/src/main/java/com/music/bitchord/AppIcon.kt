package com.music.ONEFLIX

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/**
 * The home-screen icon choices. Each (icon, [AppName]) pair maps to an
 * `<activity-alias>` in the manifest carrying the launcher intent filter;
 * exactly one is enabled at a time.
 *
 * The glass icons are adaptive icons whose foreground already holds the finished
 * icon in its own shape (Apple squircle, Samsung squircle or Pixel circle), so
 * [previewRes] — that foreground — shows the variant as designed rather than
 * through the device's launcher mask. When [AppName.ONEFLIX] is active, the alias
 * keeps the original bare name so a choice made before an update stays enabled.
 */
enum class AppIcon(val alias: String, val iconRes: Int, val labelRes: Int, val previewRes: Int? = null) {
    Default("LauncherDefault", R.mipmap.ic_launcher, R.string.app_icon_default),
    Monochrome("LauncherMonochrome", R.mipmap.ic_monochrome, R.string.app_icon_monochrome),
    LiquidGlass("LauncherGlassLight", R.mipmap.ic_liquid_glass, R.string.app_icon_liquid_glass, R.mipmap.ic_liquid_glass_foreground),
    LiquidGlassDark("LauncherGlassDark", R.mipmap.ic_liquid_glass_dark, R.string.app_icon_liquid_glass_dark, R.mipmap.ic_liquid_glass_dark_foreground),
    LiquidGlassClear("LauncherGlassClear", R.mipmap.ic_liquid_glass_clear, R.string.app_icon_liquid_glass_clear, R.mipmap.ic_liquid_glass_clear_foreground),
    LiquidGlassClearDark("LauncherGlassClearDark", R.mipmap.ic_liquid_glass_clear_dark, R.string.app_icon_liquid_glass_clear_dark, R.mipmap.ic_liquid_glass_clear_dark_foreground),
    SamsungGlass("LauncherSamsungGlass", R.mipmap.ic_samsung_glass, R.string.app_icon_samsung_glass, R.mipmap.ic_samsung_glass_foreground),
    SamsungGlassDark("LauncherSamsungGlassDark", R.mipmap.ic_samsung_glass_dark, R.string.app_icon_samsung_glass_dark, R.mipmap.ic_samsung_glass_dark_foreground),
    SamsungGlassClear("LauncherSamsungGlassClear", R.mipmap.ic_samsung_glass_clear, R.string.app_icon_samsung_glass_clear, R.mipmap.ic_samsung_glass_clear_foreground),
    SamsungGlassClearDark("LauncherSamsungGlassClearDark", R.mipmap.ic_samsung_glass_clear_dark, R.string.app_icon_samsung_glass_clear_dark, R.mipmap.ic_samsung_glass_clear_dark_foreground),
    PixelGlass("LauncherPixelGlass", R.mipmap.ic_pixel_glass, R.string.app_icon_pixel_glass, R.mipmap.ic_pixel_glass_foreground),
    PixelGlassDark("LauncherPixelGlassDark", R.mipmap.ic_pixel_glass_dark, R.string.app_icon_pixel_glass_dark, R.mipmap.ic_pixel_glass_dark_foreground),
    PixelGlassClear("LauncherPixelGlassClear", R.mipmap.ic_pixel_glass_clear, R.string.app_icon_pixel_glass_clear, R.mipmap.ic_pixel_glass_clear_foreground),
    PixelGlassClearDark("LauncherPixelGlassClearDark", R.mipmap.ic_pixel_glass_clear_dark, R.string.app_icon_pixel_glass_clear_dark, R.mipmap.ic_pixel_glass_clear_dark_foreground),
    NeonSilver("LauncherNeonSilver", R.mipmap.ic_neon_silver, R.string.app_icon_neon_silver, R.mipmap.ic_neon_silver_foreground),
    NeonCyan("LauncherNeonCyan", R.mipmap.ic_neon_cyan, R.string.app_icon_neon_cyan, R.mipmap.ic_neon_cyan_foreground),
    NeonViolet("LauncherNeonViolet", R.mipmap.ic_neon_violet, R.string.app_icon_neon_violet, R.mipmap.ic_neon_violet_foreground),
    SamsungNeonSilver("LauncherSamsungNeonSilver", R.mipmap.ic_samsung_neon_silver, R.string.app_icon_samsung_neon_silver, R.mipmap.ic_samsung_neon_silver_foreground),
    SamsungNeonCyan("LauncherSamsungNeonCyan", R.mipmap.ic_samsung_neon_cyan, R.string.app_icon_samsung_neon_cyan, R.mipmap.ic_samsung_neon_cyan_foreground),
    SamsungNeonViolet("LauncherSamsungNeonViolet", R.mipmap.ic_samsung_neon_violet, R.string.app_icon_samsung_neon_violet, R.mipmap.ic_samsung_neon_violet_foreground),
    PixelNeonSilver("LauncherPixelNeonSilver", R.mipmap.ic_pixel_neon_silver, R.string.app_icon_pixel_neon_silver, R.mipmap.ic_pixel_neon_silver_foreground),
    PixelNeonCyan("LauncherPixelNeonCyan", R.mipmap.ic_pixel_neon_cyan, R.string.app_icon_pixel_neon_cyan, R.mipmap.ic_pixel_neon_cyan_foreground),
    PixelNeonViolet("LauncherPixelNeonViolet", R.mipmap.ic_pixel_neon_violet, R.string.app_icon_pixel_neon_violet, R.mipmap.ic_pixel_neon_violet_foreground);

    companion object {
        private const val ALIAS_PACKAGE = "com.music.ONEFLIX"

        internal fun aliasName(icon: AppIcon, name: AppName): String =
            if (name == AppName.ONEFLIX) icon.alias else "${icon.alias}_${name.aliasSuffix}"

        private val aliasLookup: Map<String, Pair<AppIcon, AppName>> by lazy {
            buildMap(AppIcon.entries.size * AppName.entries.size) {
                for (icon in AppIcon.entries) {
                    for (name in AppName.entries) {
                        put("$ALIAS_PACKAGE.${aliasName(icon, name)}", icon to name)
                    }
                }
            }
        }

        private fun launcherIntent(packageName: String) =
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setPackage(packageName)

        fun currentSelection(context: Context): Pair<AppIcon, AppName> {
            val pm = context.packageManager
            val resolved = pm.queryIntentActivities(launcherIntent(context.packageName), 0)
            var fallback: Pair<AppIcon, AppName>? = null
            for (info in resolved) {
                val className = info.activityInfo?.name ?: continue
                val pair = aliasLookup[className] ?: continue
                val state = pm.getComponentEnabledSetting(ComponentName(context.packageName, className))
                if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return pair
                if (fallback == null) fallback = pair
            }
            return fallback ?: (Default to AppName.ONEFLIX)
        }

        fun current(context: Context): AppIcon = currentSelection(context).first

        /**
         * Enables the alias for ([icon], [name]) before disabling currently active
         * launcher aliases so there is never a moment with no launcher entry.
         */
        fun apply(context: Context, icon: AppIcon, name: AppName = AppName.current(context)) {
            val pm = context.packageManager
            val targetClass = "$ALIAS_PACKAGE.${aliasName(icon, name)}"
            val currentlyActive = pm.queryIntentActivities(launcherIntent(context.packageName), 0)
                .mapNotNull { it.activityInfo?.name }
                .filter { it in aliasLookup && it != targetClass }

            pm.setComponentEnabledSetting(
                ComponentName(context.packageName, targetClass),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )

            for (activeClass in currentlyActive) {
                pm.setComponentEnabledSetting(
                    ComponentName(context.packageName, activeClass),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }

            // Ensure default manifest-enabled alias is disabled when switching away from it.
            val defaultClass = "$ALIAS_PACKAGE.${Default.alias}"
            if (targetClass != defaultClass && defaultClass !in currentlyActive) {
                val state = pm.getComponentEnabledSetting(ComponentName(context.packageName, defaultClass))
                if (state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                    pm.setComponentEnabledSetting(
                        ComponentName(context.packageName, defaultClass),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            }
        }
    }
}

/**
 * Preset home-screen app label choices. Combined with [AppIcon] via `<activity-alias>`
 * entries in AndroidManifest.xml so both the icon and label can be changed independently.
 */
enum class AppName(val aliasSuffix: String, val labelRes: Int) {
    ONEFLIX("", R.string.app_name),
    MOZO("MOZO", R.string.app_name_mozo),
    BitChord("BitChord", R.string.app_name_bitchord),
    Spotify("Spotify", R.string.app_name_spotify),
    AppleMusic("AppleMusic", R.string.app_name_apple_music),
    YouTubeMusic("YouTubeMusic", R.string.app_name_youtube_music),
    AmazonMusic("AmazonMusic", R.string.app_name_amazon_music),
    SoundCloud("SoundCloud", R.string.app_name_soundcloud),
    JioSaavn("JioSaavn", R.string.app_name_jiosaavn),
    Gaana("Gaana", R.string.app_name_gaana),
    Boomplay("Boomplay", R.string.app_name_boomplay),
    GenieMusic("GenieMusic", R.string.app_name_genie_music),
    Music("Music", R.string.app_name_music),
    Melody("Melody", R.string.app_name_melody),
    Melofy("Melofy", R.string.app_name_melofy),
    Tunely("Tunely", R.string.app_name_tunely),
    Musicify("Musicify", R.string.app_name_musicify);

    companion object {
        fun current(context: Context): AppName = AppIcon.currentSelection(context).second

        fun apply(context: Context, name: AppName, icon: AppIcon = AppIcon.current(context)) {
            AppIcon.apply(context, icon, name)
        }
    }
}
