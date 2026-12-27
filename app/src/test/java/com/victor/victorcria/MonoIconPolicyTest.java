package com.victor.victorcria;

public final class MonoIconPolicyTest {
    private static int checks;
    private static void ok(boolean cond, String name) {
        checks++;
        if (!cond) throw new AssertionError(name);
    }
    public static void main(String[] args) {
        ok(MonoIconPolicy.colorForSurface(false)
                == 0xFFFFFFFF, "escuro/AMOLED icone branco");
        ok(MonoIconPolicy.colorForSurface(true)
                == 0xFF000000, "claro icone preto");
        ok(MonoIconPolicy.useMonoDefault(""),
                "sem pacote escolhido: monocromatico");
        ok(MonoIconPolicy.useMonoDefault(null),
                "sem pacote: monocromatico");
        ok(!MonoIconPolicy.useMonoDefault("meu-pacote"),
                "pacote escolhido manda");
        ok(!MonoIconPolicy.useGeneratedPack(""),
                "gerado nao e padrao");
        ok(!MonoIconPolicy.useGeneratedPack(
                MonoIconPolicy.GENERATED_PACK_ID),
                "gerado suave/neon saiu do caminho");
        ok(MonoIconPolicy.useMonoDefault(
                MonoIconPolicy.GENERATED_PACK_ID),
                "gerado salvo migra p/ mono");
        System.out.println("MonoIconPolicyTest: " + checks + " ok");
    }
}
