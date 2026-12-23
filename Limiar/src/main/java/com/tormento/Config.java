package com.tormento;

import net.minecraftforge.common.ForgeConfigSpec;

public class Config {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue INTENSIDADE;
    public static final ForgeConfigSpec.IntValue INTERVALO;
    public static final ForgeConfigSpec.BooleanValue PEGADAS, INFESTACAO, MENSAGENS_FALSAS, PORTAS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        INTENSIDADE = b.comment("Multiplicador da intensidade do tormento").defineInRange("intensidade", 1.0, 0.1, 3.0);
        INTERVALO = b.comment("Intervalo médio entre manifestações, em segundos").defineInRange("intervaloSegundos", 150, 20, 3600);
        PEGADAS = b.comment("O Andarilho deixa pegadas no terreno (altera blocos)").define("pegadas", true);
        INFESTACAO = b.comment("Permite que núcleos de infestação apareçam no subsolo").define("infestacao", true);
        MENSAGENS_FALSAS = b.comment("Mensagens de sistema falsas").define("mensagensFalsas", true);
        PORTAS = b.comment("Entidades podem abrir portas").define("abrirPortas", true);
        SPEC = b.build();
    }
}
