package by.bsu.n1jel.pc.assembler.service.utils;

import org.junit.jupiter.api.Test;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class DefaultImageUtilTest {

    private static final String PREFIX = "data:image/svg+xml;charset=UTF-8,";

    private static String decode(String dataUri) {
        assertThat(dataUri).startsWith(PREFIX);
        return URLDecoder.decode(dataUri.substring(PREFIX.length()), StandardCharsets.UTF_8);
    }

    @Test
    void producesValidSvgDataUri() {
        String svg = decode(DefaultImageUtil.buildAvatar("Игровой ПК"));

        assertThat(svg).startsWith("<svg").endsWith("</svg>");
        assertThat(svg).contains("<path").doesNotContain("<text", "Игровой ПК", "PC ASSEMBLER");
    }

    @Test
    void escapesXmlInUserInput() {
        String svg = decode(DefaultImageUtil.producerAvatar("A&B <script>", "\"x\""));

        assertThat(svg).doesNotContain("<script>");
        assertThat(svg).doesNotContain("<text", "A&B", "&quot;x&quot;");
    }

    @Test
    void producerPlaceholderDoesNotDependOnNameOrCountry() {
        String shortSvg = decode(DefaultImageUtil.producerAvatar("Brand", "Short"));
        String longSvg = decode(DefaultImageUtil.producerAvatar("Brand", "A very long country description that needs several lines"));

        assertThat(longSvg).isEqualTo(shortSvg);
    }

    @Test
    void categoryPlaceholderIsConsistentAndEscapesLabels() {
        assertThat(DefaultImageUtil.componentAvatar("Процессор", "Intel"))
                .isEqualTo(DefaultImageUtil.componentAvatar("Процессор", "AMD"));
        assertThat(DefaultImageUtil.componentAvatar("Видеокарта", "GPU"))
                .isNotEqualTo(DefaultImageUtil.componentAvatar("Процессор", "CPU"));
        assertThat(decode(DefaultImageUtil.componentAvatar("<script>", null)))
                .doesNotContain("<text", "<script>");
    }

    @Test
    void nullValuesDoNotBreakGeneration() {
        assertThat(decode(DefaultImageUtil.specTypeAvatar(null))).contains("<svg").doesNotContain("<text");
        assertThat(decode(DefaultImageUtil.producerAvatar("Intel", null))).contains("<svg").doesNotContain("<text");
    }

}
