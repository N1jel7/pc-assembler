package by.bsu.n1jel.pc.assembler.service.utils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class DefaultImageUtil {
    public static String componentAvatar(String typeLabel, String name) {
        String type = typeLabel == null ? "" : typeLabel.toLowerCase(java.util.Locale.ROOT);
        String shape;
        String accent;
        if (type.contains("видеок") || type.equals("gpu")) {
            accent = "#b3a0ff";
            shape = "<rect x='14' y='28' width='100' height='65' rx='8'/><circle cx='45' cy='60' r='19'/><circle cx='86' cy='60' r='19'/><path d='M28 94v9m12-9v9m12-9v9m12-9v9m12-9v9M114 35h8v58'/><path d='m40 47 10 26m-18-8 26-10m23-8 10 26m-18-8 26-10'/>";
        } else if (type.contains("памят") || type.equals("ram")) {
            accent = "#f2c77f";
            shape = "<rect x='9' y='43' width='110' height='40' rx='5'/><path d='M24 55h15v16H24zm25 0h15v16H49zm25 0h15v16H74zm25 0h8v16h-8M20 84v8m12-8v8m12-8v8m12-8v8m20-8v8m12-8v8m12-8v8m12-8v8'/>";
        } else if (type.contains("корпус") || type.equals("case")) {
            accent = "#8ee6ce";
            shape = "<rect x='30' y='10' width='68' height='105' rx='9'/><path d='M40 23h48M43 32v65h31V32zM80 105h7M42 115v6m44-6v6'/><circle cx='84' cy='34' r='2'/><circle cx='84' cy='55' r='5'/><circle cx='84' cy='75' r='5'/>";
        } else if (type.contains("материн") || type.equals("motherboard")) {
            accent = "#88c7ff";
            shape = "<rect x='22' y='13' width='84' height='102' rx='6'/><rect x='37' y='30' width='32' height='32' rx='3'/><path d='M82 28v40m10-40v40M35 80h56M35 90h56M35 100h33M32 23h5m-5 86h5'/>";
        } else if (type.contains("накоп") || type.equals("ssd") || type.equals("hdd") || type.equals("storage")) {
            accent = "#92d8ea";
            shape = "<rect x='28' y='16' width='72' height='96' rx='8'/><circle cx='64' cy='57' r='24'/><circle cx='64' cy='57' r='6'/><path d='m83 83-19-26M43 99h42'/>";
        } else if (type.contains("кулер") || type.contains("вентил") || type.contains("cooler") || type.contains("fan")) {
            accent = "#a4d9b4";
            shape = "<rect x='19' y='19' width='90' height='90' rx='9'/><circle cx='64' cy='64' r='35'/><circle cx='64' cy='64' r='8'/><path d='M64 56q-30-33-29 0l21 8m16 0q33-30 0-29l-8 21m0 16q30 33 29 0l-21-8m-16 0q-33 30 0 29l8-21'/>";
        } else if (type.contains("питан") || type.equals("psu")) {
            accent = "#efa996";
            shape = "<rect x='15' y='25' width='98' height='79' rx='7'/><circle cx='55' cy='64' r='27'/><circle cx='55' cy='64' r='16'/><path d='M55 37v54M28 64h54m12-20v12m0 12v15M113 47h8v32'/>";
        } else {
            accent = "#80e5ee";
            shape = "<rect x='29' y='29' width='70' height='70' rx='9'/><rect x='43' y='43' width='42' height='42' rx='5'/><path d='M43 16v13m21-13v13m21-13v13M43 99v13m21-13v13m21-13v13M16 43h13m-13 21h13m-13 21h13m70-42h13m-13 21h13m-13 21h13'/>";
        }
        String svg = "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 600 400'>"
                + "<rect width='600' height='400' rx='24' fill='#101a27'/>"
                + "<circle cx='300' cy='180' r='115' fill='" + accent + "' opacity='.06'/>"
                + "<g transform='translate(198 70) scale(1.6)' fill='none' stroke='" + accent
                + "' stroke-width='3' stroke-linejoin='round' stroke-linecap='round'>" + shape + "</g>"
                + "<text x='300' y='330' text-anchor='middle' fill='" + accent
                + "' font-size='16' font-family='Arial,sans-serif' letter-spacing='2'>" + escapeXml(typeLabel) + "</text></svg>";
        return "data:image/svg+xml;charset=UTF-8," + URLEncoder.encode(svg, StandardCharsets.UTF_8).replace("+", "%20");
    }

    public static String producerAvatar(String name, String country) {
        return svgAvatar(name, country, "#1a2230", "#0c1016", "#8b5cf6");
    }

    public static String buildAvatar(String name) {
        return svgAvatar("BUILD", name, "#111827", "#090d13", "#22c55e");
    }

    public static String specTypeAvatar(String name) {
        return svgAvatar("SPEC", name, "#172033", "#0b1018", "#f59e0b");
    }

    private static String svgAvatar(String title, String subtitle, String a, String b, String accent) {
        // Разбиваем подзаголовок на строки
        String[] lines = splitIntoLines(subtitle, 19);

        StringBuilder subtitleSvg = new StringBuilder();
        int yStart = 210;
        int lineHeight = 72;

        for (int i = 0; i < lines.length; i++) {
            int y = yStart + (i * lineHeight);
            subtitleSvg.append(String.format(
                    "<text x=\"60\" y=\"%d\" fill=\"#ffffff\" font-size=\"72\" font-weight=\"700\" font-family=\"Inter,Arial,sans-serif\">%s</text>\n",
                    y, escapeXml(lines[i])
            ));
        }

        // Сдвигаем PC ASSEMBLER вниз, если есть перенос
        int pcAssemblerY = 210 + (lines.length - 1) * 72 + 58; // 58 - отступ

        String svg = String.format("""
        <svg xmlns="http://www.w3.org/2000/svg" width="900" height="600" viewBox="0 0 900 600">
          <defs>
            <linearGradient id="g" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0%%" stop-color="%s"/>
              <stop offset="100%%" stop-color="%s"/>
            </linearGradient>
          </defs>
          <rect width="900" height="600" rx="36" fill="url(#g)"/>
          <circle cx="720" cy="110" r="110" fill="%s" opacity=".12"/>
          <circle cx="120" cy="500" r="170" fill="%s" opacity=".08"/>
          <rect x="36" y="36" width="828" height="528" rx="26" fill="none" stroke="rgba(255,255,255,.14)" stroke-width="2"/>
          <text x="60" y="120" fill="rgba(255,255,255,.68)" font-size="30" font-family="Inter,Arial,sans-serif">%s</text>
          %s
          <text x="60" y="%d" fill="rgba(255,255,255,.72)" font-size="24" font-family="Inter,Arial,sans-serif">PC ASSEMBLER</text>
          <rect x="60" y="%d" width="220" height="10" rx="5" fill="%s" opacity=".9"/>
          <rect x="60" y="%d" width="140" height="10" rx="5" fill="rgba(255,255,255,.32)"/>
        </svg>
        """,
                a, b, accent, accent,
                escapeXml(title),
                subtitleSvg.toString(),
                pcAssemblerY,
                pcAssemblerY + 62,  // полоска 1
                accent,
                pcAssemblerY + 92   // полоска 2
        );

        String encoded = URLEncoder.encode(svg, StandardCharsets.UTF_8)
                .replace("+", "%20")
                .replace("%0A", "")
                .replace("%0D", "");

        return "data:image/svg+xml;charset=UTF-8," + encoded;
    }

    private static String[] splitIntoLines(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return new String[]{text};
        }

        java.util.List<String> lines = new java.util.ArrayList<>();
        String remaining = text;

        while (remaining.length() > maxLength) {
            // Ищем последний пробел в пределах maxLength
            int lastSpace = remaining.lastIndexOf(' ', maxLength);
            if (lastSpace == -1) {
                lastSpace = maxLength;
            }
            lines.add(remaining.substring(0, lastSpace));
            remaining = remaining.substring(lastSpace).trim();
        }
        lines.add(remaining);

        return lines.toArray(new String[0]);
    }

    private static String escapeXml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
