package com.victor.victorcria;

import java.util.LinkedHashMap;
import java.util.Map;

/** Paletas de kits reais de lápis/marcadores/tintas para a aba Cores. */
public class BrandColors {
    public static final Map<String, String[]> KITS = new LinkedHashMap<>();
    static {
        KITS.put("Kalour 72 cores (24 tons de referência)", new String[]{"#F6E8C8","#F9D976","#F4A259","#E76F51","#C0392B","#7B241C","#F2A7C3","#D96C9E","#8E44AD","#5B2C6F","#2E86C1","#1A5276","#48C9B0","#229954","#145A32","#A9CCE3","#F9E79F","#D4AC0D","#935116","#6E2C00","#BDC3C7","#616A6B","#1C1C1C","#FFFFFF"});
        KITS.put("Leo&Leo 36 cores (24 tons de referência)", new String[]{"#FFF3B0","#FFD60A","#FF8500","#E63946","#9D0208","#FFAFCC","#B5179E","#7209B7","#4361EE","#4CC9F0","#06D6A0","#118AB2","#073B4C","#8AC926","#386641","#BC6C25","#606C38","#283618","#ADB5BD","#212529","#FFFFFF","#F4A261","#E76F51","#264653"});
        KITS.put("Faber-Castell 48 cores (24 tons de referência)", new String[]{"#FDF0D5","#FCE883","#F6BD60","#F28482","#C1121F","#780000","#F2A7C3","#C77DFF","#5A189A","#3A86FF","#023E8A","#90E0EF","#06D6A0","#2A9D8F","#1B4332","#95D5B2","#E9C46A","#BC6C25","#7F4F24","#6C757D","#212529","#FFFFFF","#FF9770","#FFD670"});
        KITS.put("Compactor 36 cores (24 tons de referência)", new String[]{"#FEFAE0","#FAEDCD","#F4A261","#E76F51","#D62828","#6A040F","#FFC8DD","#FFAFCC","#BDE0FE","#A2D2FF","#4361EE","#3A0CA3","#80ED99","#38B000","#008000","#FFEA00","#FF8500","#9E2A2B","#540B0E","#8D99AE","#2B2D42","#FFFFFF","#EDF2F4","#EF233C"});
        KITS.put("Multicolor 48 cores (24 tons de referência)", new String[]{"#FFF8E1","#FFE082","#FFB74D","#FF7043","#E53935","#B71C1C","#F48FB1","#BA68C8","#7E57C2","#5C6BC0","#42A5F5","#1565C0","#26C6DA","#26A69A","#66BB6A","#2E7D32","#D4E157","#FFCA28","#8D6E63","#5D4037","#B0BEC5","#37474F","#000000","#FFFFFF"});
    }

    /** Mistura como pigmento (lápis/tinta): média geométrica por canal,
     *  que soma as cores e gera cor nova em vez de cinza. */
    public static String mix(int[] colors, float[] weights) {
        if (colors == null || colors.length == 0) return "#000000";
        // offset de 16: sem ele canal 0/preto colapsava a mistura p/ quase
        // preto (preto+branco virava #101010) e a identidade falhava
        double r = 0, g = 0, b = 0, total = 0;
        for (int i = 0; i < colors.length; i++) {
            float w = weights != null && i < weights.length ? weights[i] : 1f;
            if (!(w > 0f)) continue;
            r += Math.log(((colors[i] >> 16) & 0xFF) + 16) * w;
            g += Math.log(((colors[i] >> 8) & 0xFF) + 16) * w;
            b += Math.log((colors[i] & 0xFF) + 16) * w;
            total += w;
        }
        if (total == 0) return "#000000";
        return String.format(java.util.Locale.ROOT, "#%02X%02X%02X",
                clamp255(Math.round(Math.exp(r / total)) - 16),
                clamp255(Math.round(Math.exp(g / total)) - 16),
                clamp255(Math.round(Math.exp(b / total)) - 16));
    }

    private static int clamp255(long v) {
        return (int) Math.max(0, Math.min(255, v));
    }
}
