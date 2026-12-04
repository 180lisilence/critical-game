import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Files;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.PixmapPacker;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeBitmapFontData;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 离线用 FreeType 从系统黑体生成全字位图字体（fnt + png），覆盖 assets/ui/font/deskhan.*。
 * 仅构建期运行；关闭 packToTexture 以在无 GL 上下文环境下保留底图 Pixmap。
 */
public class FontGen {

    public static void main(String[] args) throws Exception {
        String root = args[0];
        String ttfPath = "C:/Windows/Fonts/simhei.ttf";
        Path coreSrc = Path.of(root, "core", "src");
        Path outDir = Path.of(root, "assets", "ui", "font");
        outDir.toFile().mkdirs();

        Path configDir = Path.of(root, "assets", "config");
        String chars = collectChars(coreSrc, configDir);
        System.out.println("CHAR_COUNT=" + chars.length());

        Lwjgl3Files files = new Lwjgl3Files();
        FreeTypeFontGenerator gen = new FreeTypeFontGenerator(files.absolute(ttfPath));

        PixmapPacker packer = new PixmapPacker(1024, 2048, Pixmap.Format.RGBA8888, 2, false);
        packer.setPackToTexture(false);

        FreeTypeFontParameter p = new FreeTypeFontParameter();
        p.size = 44;
        p.flip = false;
        p.characters = chars;
        p.packer = packer;

        FreeTypeBitmapFontData data = gen.generateData(p);

        Pixmap pix = packer.getPages().get(0).getPixmap();
        int W = pix.getWidth(), H = pix.getHeight();
        System.out.println("PIXMAP=" + W + "x" + H + " pages=" + packer.getPages().size);

        // 导出 PNG（fnt 原点左上，Pixmap 原点左下，逐像素翻转 y）
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                img.setRGB(x, y, pix.getPixel(x, y));
            }
        }
        File png = outDir.resolve("deskhan.png").toFile();
        ImageIO.write(img, "png", png);

        StringBuilder charsOut = new StringBuilder();
        int count = 0;
        for (int i = 0; i < chars.length(); i++) {
            char c = chars.charAt(i);
            BitmapFont.Glyph g = data.getGlyph(c);
            if (g == null) continue;
            if (g.width <= 0 || g.height <= 0) {
                charsOut.append("char id=").append((int) c)
                        .append(" x=0 y=0 width=0 height=0 xoffset=0 yoffset=0 xadvance=")
                        .append(g.xadvance).append(" page=0 chnl=15\n");
                count++;
                continue;
            }
            int fntY = g.srcY;
            charsOut.append("char id=").append((int) c)
                    .append(" x=").append(g.srcX)
                    .append(" y=").append(fntY)
                    .append(" width=").append(g.width)
                    .append(" height=").append(g.height)
                    .append(" xoffset=").append(g.xoffset)
                    .append(" yoffset=").append(g.yoffset)
                    .append(" xadvance=").append(g.xadvance)
                    .append(" page=0 chnl=15\n");
            count++;
        }

        StringBuilder fnt = new StringBuilder();
        fnt.append("info face=\"SimHei\" size=44 bold=0 italic=0 charset=\"\" unicode=1 stretchH=100 smooth=1 aa=1 padding=0,0,0,0 spacing=0,0\n");
        fnt.append("common lineHeight=").append(Math.round(data.lineHeight))
                .append(" base=").append(Math.round(data.ascent))
                .append(" scaleW=").append(W).append(" scaleH=").append(H)
                .append(" pages=1 packed=0\n");
        fnt.append("page id=0 file=\"deskhan.png\"\n");
        fnt.append("chars count=").append(count).append("\n");
        fnt.append(charsOut);
        fnt.append("kerning count=0\n");

        Files.writeString(outDir.resolve("deskhan.fnt"), fnt.toString(), StandardCharsets.UTF_8);

        gen.dispose();
        System.out.println("FONT_OK glyphs=" + count + " png=" + png.length());
    }

    private static String collectChars(Path coreSrc, Path configDir) throws Exception {
        Set<Character> set = new LinkedHashSet<>();
        for (char c = 32; c < 127; c++) set.add(c);
        String punct = "，。：、！？％·＋－×÷《》「」（）“”‘’—…◇★☆✓↑↓◇◆";
        for (char c : punct.toCharArray()) set.add(c);

        Files.walk(coreSrc).filter(p -> p.toString().endsWith(".java")).forEach(p -> {
            try {
                String t = Files.readString(p, StandardCharsets.UTF_8);
                for (char c : t.toCharArray()) if ((int) c > 127) set.add(c);
            } catch (Exception ignored) {
            }
        });

        // 装备 / 怪物 / 技能 / 成就 / 天赋 / 解锁等配置 JSON 文案同样必须入字库，
        // 否则商品名、怪物名、技能描述等会出现缺字空白。
        if (configDir != null && Files.isDirectory(configDir)) {
            Files.walk(configDir).filter(p -> p.toString().endsWith(".json")).forEach(p -> {
                try {
                    String t = Files.readString(p, StandardCharsets.UTF_8);
                    for (char c : t.toCharArray()) if ((int) c > 127) set.add(c);
                } catch (Exception ignored) {
                }
            });
        }

        StringBuilder sb = new StringBuilder();
        for (Character c : set) sb.append(c);
        return sb.toString();
    }
}
