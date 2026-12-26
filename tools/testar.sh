#!/bin/bash
# Testes automatizados (JVM pura, sem emulador).
set -e
cd "$(dirname "$0")/.."
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/javac" -encoding UTF-8 -d "$OUT" \
  app/src/main/java/com/victor/victorcria/AdBlock.java \
  app/src/main/java/com/victor/victorcria/OrderUtil.java \
  app/src/test/java/com/victor/victorcria/AdBlockTest.java \
  app/src/main/java/com/victor/victorcria/UrlUtil.java \
  app/src/test/java/com/victor/victorcria/OrderUtilTest.java \
  app/src/main/java/com/victor/victorcria/StudyUtil.java \
  app/src/main/java/com/victor/victorcria/FormatUtil.java \
  app/src/test/java/com/victor/victorcria/UrlUtilTest.java \
  app/src/main/java/com/victor/victorcria/TrashUtil.java \
  app/src/test/java/com/victor/victorcria/FormatUtilTest.java \
  app/src/test/java/com/victor/victorcria/StudyUtilTest.java \
  app/src/test/java/com/victor/victorcria/TrashUtilTest.java \
  app/src/main/java/com/victor/victorcria/FlingPhysics.java \
  app/src/test/java/com/victor/victorcria/FlingPhysicsTest.java \
  app/src/main/java/com/victor/victorcria/BackGuard.java \
  app/src/test/java/com/victor/victorcria/BackGuardTest.java \
  app/src/main/java/com/victor/victorcria/GridScrollRestore.java \
  app/src/test/java/com/victor/victorcria/GridScrollRestoreTest.java \
  app/src/main/java/com/victor/victorcria/SocialScrollGuard.java \
  app/src/test/java/com/victor/victorcria/SocialScrollGuardTest.java \
  app/src/main/java/com/victor/victorcria/PinchZoom.java \
  app/src/test/java/com/victor/victorcria/PinchZoomTest.java \
  app/src/main/java/com/victor/victorcria/ThemePack.java \
  app/src/test/java/com/victor/victorcria/ThemePackTest.java \
  app/src/main/java/com/victor/victorcria/IconPack.java \
  app/src/test/java/com/victor/victorcria/IconPackTest.java \
  app/src/main/java/com/victor/victorcria/IconCatalog.java \
  app/src/test/java/com/victor/victorcria/IconCatalogTest.java \
  app/src/main/java/com/victor/victorcria/ArtisticIconSets.java \
  app/src/test/java/com/victor/victorcria/ArtisticIconSetsTest.java \
  app/src/main/java/com/victor/victorcria/CartoonIconSets.java \
  app/src/test/java/com/victor/victorcria/CartoonIconSetsTest.java \
  app/src/main/java/com/victor/victorcria/GeneratedIconSets.java \
  app/src/test/java/com/victor/victorcria/GeneratedIconSetsTest.java \
  app/src/main/java/com/victor/victorcria/SvgPath.java \
  app/src/test/java/com/victor/victorcria/SvgPathTest.java \
  app/src/main/java/com/victor/victorcria/SiteFavicon.java \
  app/src/test/java/com/victor/victorcria/SiteFaviconTest.java \
  app/src/main/java/com/victor/victorcria/MascotEmotions.java \
  app/src/main/java/com/victor/victorcria/MascotPack.java \
  app/src/main/java/com/victor/victorcria/MascotCreator.java \
  app/src/test/java/com/victor/victorcria/MascotEmotionsTest.java \
  app/src/main/java/com/victor/victorcria/VividColor.java \
  app/src/test/java/com/victor/victorcria/VividColorTest.java \
  app/src/main/java/com/victor/victorcria/PaletteLayoutPolicy.java \
  app/src/test/java/com/victor/victorcria/PaletteLayoutPolicyTest.java \
  app/src/main/java/com/victor/victorcria/VisualTuning.java \
  app/src/test/java/com/victor/victorcria/VisualTuningTest.java \
  app/src/main/java/com/victor/victorcria/Design.java \
  app/src/test/java/com/victor/victorcria/DesignTest.java \
  app/src/main/java/com/victor/victorcria/ButtonStyle.java \
  app/src/test/java/com/victor/victorcria/ButtonStyleTest.java \
  app/src/main/java/com/victor/victorcria/BrandColors.java \
  app/src/main/java/com/victor/victorcria/MixColors.java \
  app/src/main/java/com/victor/victorcria/ShareOptions.java \
  app/src/test/java/com/victor/victorcria/ShareOptionsTest.java \
  app/src/main/java/com/victor/victorcria/MasonryPolicy.java \
  app/src/test/java/com/victor/victorcria/MasonryPolicyTest.java \
  app/src/main/java/com/victor/victorcria/MenuChromePolicy.java \
  app/src/test/java/com/victor/victorcria/MenuChromePolicyTest.java \
  app/src/main/java/com/victor/victorcria/MonoIconPolicy.java \
  app/src/test/java/com/victor/victorcria/MonoIconPolicyTest.java \
  app/src/main/java/com/victor/victorcria/PdfOpenPolicy.java \
  app/src/test/java/com/victor/victorcria/PdfOpenPolicyTest.java \
  app/src/test/java/com/victor/victorcria/MixColorsTest.java \
  app/src/main/java/com/victor/victorcria/ButtonLayoutStandard.java \
  app/src/main/java/com/victor/victorcria/AiBackgrounds.java \
  app/src/test/java/com/victor/victorcria/AiBackgroundsTest.java \
  app/src/test/java/com/victor/victorcria/ButtonLayoutStandardTest.java \
  app/src/main/java/com/victor/victorcria/Motion.java \
  app/src/main/java/com/victor/victorcria/BoardOrientation.java \
  app/src/main/java/com/victor/victorcria/BoardLayers.java \
  app/src/test/java/com/victor/victorcria/BoardLayersTest.java \
  app/src/test/java/com/victor/victorcria/BoardOrientationTest.java \
  app/src/main/java/com/victor/victorcria/IconFitPolicy.java \
  app/src/test/java/com/victor/victorcria/IconFitPolicyTest.java \
  app/src/main/java/com/victor/victorcria/ViewerSwipePolicy.java \
  app/src/test/java/com/victor/victorcria/ViewerSwipePolicyTest.java \
  app/src/main/java/com/victor/victorcria/MenuNavigation.java \
  app/src/main/java/com/victor/victorcria/NavStack.java \
  app/src/main/java/com/victor/victorcria/UpdateCheckPolicy.java \
  app/src/test/java/com/victor/victorcria/MenuMotionUpdateTest.java \
  app/src/main/java/com/victor/victorcria/FrostedGlass.java \
  app/src/main/java/com/victor/victorcria/CacheLimits.java \
  app/src/test/java/com/victor/victorcria/CacheLimitsTest.java \
  app/src/main/java/com/victor/victorcria/StartScreenPolicy.java \
  app/src/test/java/com/victor/victorcria/StartScreenPolicyTest.java \
  app/src/main/java/com/victor/victorcria/CoverFadePolicy.java \
  app/src/test/java/com/victor/victorcria/CoverFadePolicyTest.java \
  app/src/test/java/com/victor/victorcria/FrostedGlassTest.java \
  app/src/main/java/com/victor/victorcria/VictorGradients.java \
  app/src/main/java/com/victor/victorcria/UiPalette.java \
  app/src/test/java/com/victor/victorcria/UiPaletteTest.java \
  app/src/main/java/com/victor/victorcria/BackupCrypto.java \
  app/src/test/java/com/victor/victorcria/BackupCryptoTest.java \
  app/src/test/java/com/victor/victorcria/AuditNavMediaTest.java
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.AdBlockTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.OrderUtilTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.UrlUtilTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.FormatUtilTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.StudyUtilTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.TrashUtilTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.FlingPhysicsTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.BackGuardTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.GridScrollRestoreTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.SocialScrollGuardTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.PinchZoomTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.ThemePackTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.IconPackTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.IconCatalogTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.ArtisticIconSetsTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.CartoonIconSetsTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.GeneratedIconSetsTest .
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.SvgPathTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.SiteFaviconTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.MascotEmotionsTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.DesignTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.ButtonStyleTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.VisualTuningTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.PaletteLayoutPolicyTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.VividColorTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.MixColorsTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.PdfOpenPolicyTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.ButtonLayoutStandardTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.AiBackgroundsTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.IconFitPolicyTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.ViewerSwipePolicyTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.MenuMotionUpdateTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.BoardOrientationTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.BoardLayersTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.AuditNavMediaTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.FrostedGlassTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.CacheLimitsTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.StartScreenPolicyTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.CoverFadePolicyTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.UiPaletteTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.BackupCryptoTest
# testes do lote final: fontes embutidas (JVM pura), FileUtil e
# RetainedScreen (precisam de android.jar no classpath p/ compilar)
AJAR=""
for c in "${ANDROID_HOME:-}/platforms/android-34/android.jar" \
         "${ANDROID_SDK_ROOT:-}/platforms/android-34/android.jar" \
         "$HOME/workspace/android-sdk/platforms/android-34/android.jar"; do
  if [ -f "$c" ]; then AJAR="$c"; break; fi
done
if [ -z "$AJAR" ]; then AJAR=$(find "${ANDROID_HOME:-/nonexistent}" -name android.jar 2>/dev/null | head -n1); fi
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/javac" -encoding UTF-8 -cp "$AJAR" -d "$OUT" \
  app/src/main/java/com/victor/victorcria/MascotEmotions.java \
  app/src/main/java/com/victor/victorcria/SiteFavicon.java \
  app/src/main/java/com/victor/victorcria/MascotPack.java \
  app/src/main/java/com/victor/victorcria/FileUtil.java \
  app/src/test/java/com/victor/victorcria/FileUtilTest.java \
  app/src/main/java/com/victor/victorcria/RetainedScreen.java \
  app/src/test/java/com/victor/victorcria/RetainedScreenTest.java \
  app/src/test/java/com/victor/victorcria/EmbeddedFontsTest.java \
  app/src/test/java/com/victor/victorcria/IconStylesTest.java
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT:$AJAR" com.victor.victorcria.FileUtilTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT:$AJAR" com.victor.victorcria.RetainedScreenTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.EmbeddedFontsTest .
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.IconStylesTest .
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.ShareOptionsTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.MenuChromePolicyTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.MonoIconPolicyTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT" com.victor.victorcria.MasonryPolicyTest

# auditoria de ponta a ponta (dados/sites/temas): compila o app
# inteiro contra android.jar com R gerado dos usos, sem APK
python3 - "$OUT" <<'PYEOF'
import pathlib, re, sys
out = pathlib.Path(sys.argv[1])
src = pathlib.Path("app/src/main/java")
refs = {}
for f in src.rglob("*.java"):
    for kind, name in re.findall(r"\bR\.(\w+)\.(\w+)", f.read_text(encoding="utf-8", errors="ignore")):
        refs.setdefault(kind, set()).add(name)
lines = ["package com.victor.victorcria;", "public final class R {"]
for kind in sorted(refs):
    lines.append("  public static final class %s {" % kind)
    for i, name in enumerate(sorted(refs[kind]), 1):
        lines.append("    public static final int %s = %d;" % (name, i))
    lines.append("  }")
lines.append("}")
(out / "R.java").write_text("\n".join(lines), encoding="utf-8")
PYEOF
find app/src/main/java -name '*.java' > "$OUT/audit-sources.txt"
echo "$OUT/R.java" >> "$OUT/audit-sources.txt"
echo "app/src/test/java/com/victor/victorcria/AuditDataTest.java" >> "$OUT/audit-sources.txt"
echo "app/src/test/java/com/victor/victorcria/AuditSitesThemesTest.java" >> "$OUT/audit-sources.txt"
echo "app/src/test/java/com/victor/victorcria/Frente3Test.java" >> "$OUT/audit-sources.txt"
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/javac" -encoding UTF-8 -cp "$AJAR" -d "$OUT" @"$OUT/audit-sources.txt"
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT:$AJAR" com.victor.victorcria.AuditDataTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT:$AJAR" com.victor.victorcria.AuditSitesThemesTest
"${JAVA_HOME:-$HOME/workspace/jdk-17}/bin/java" -cp "$OUT:$AJAR" com.victor.victorcria.Frente3Test
