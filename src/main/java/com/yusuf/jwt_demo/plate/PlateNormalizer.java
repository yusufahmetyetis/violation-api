package com.yusuf.jwt_demo.plate;

import java.util.Locale;

// Plakanın ortak yazım kuralı: "34 a 0261 " → "34A0261". Karşılaştırmalar birebir yapıldığı için kayıt hep tek biçimdedir.
// Ayrı pakette: violation ve passage aynı kuralı kullanır ama birbirini tanımaz.
public final class PlateNormalizer {

    private PlateNormalizer() {
    }

    // Locale.ROOT: Türkçe locale'de "i".toUpperCase() → "İ" olur, plaka karşılaştırması bozulur.
    public static String normalize(String plate) {
        return plate == null ? null : plate.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }
}
