package com.quiu.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.quiu.QuiuMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.*;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.*;

/** Guia del Centro Quiu: crafteos (leidos de las recetas reales) y criaturas por categoria. */
public class GuiaScreen extends Screen {
    private static final Identifier TIERRA = QuiuMod.id("textures/block/dirt.png");
    private static final Identifier PASTO = QuiuMod.id("textures/block/grass_side.png");
    private static final Identifier LOGO = QuiuMod.id("textures/gui/logo_guia.png");

    private enum Vista { INICIO, CRAFTEOS, CRIATURAS }

    private record Zona(int x, int y, int w, int h, Runnable accion) {
        boolean dentro(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private record Criatura(String categoria, EntityType<? extends LivingEntity> tipo, String texto) {}

    private static final String[] CATEGORIAS = {"Pacíficas", "Cazadores", "Voladores", "Agua", "Cuevas"};

    private static final List<Criatura> CRIATURAS = List.of(
            new Criatura("Pacíficas", QuiuMod.PLUMOSAURIO, "Enorme, lento y pasivo. No ataca, pero hace mucho daño si tocas su cuerpo. Dale fruta solaria: cada 5 frutas suelta basura de plumosaurio. Vida: 82."),
            new Criatura("Cazadores", QuiuMod.VELOCIRAPTOR_VERDE, "Raptor rápido y ágil con poca vida. Es agresivo. Vida: 24. Daño: 5."),
            new Criatura("Cazadores", QuiuMod.DINO_NARANJA, "Más fuerte y resistente que el raptor verde, pero más lento. Agresivo. Vida: 40. Daño: 8."),
            new Criatura("Cazadores", QuiuMod.REPTISAURIO_SALVAJE, "Camina en dos patas y golpea muy fuerte. Al morir suelta sangre de reptisaurio. Vida: 50. Daño: 25."),
            new Criatura("Cazadores", QuiuMod.GIGANTOCERATOPS, "Gigante que ruge, escarba y embiste, lanzandote muy lejos. Esquívalo y atácalo mientras descansa. Vida: 90. Daño: 18 al embestir."),
            new Criatura("Voladores", QuiuMod.DACTYLO_BEBE, "Nunca se posa. Dispara cubos morados que hacen daño y manchan tu pantalla. Al morir suelta baba de dactylo. Vida: 12."),
            new Criatura("Agua", QuiuMod.CHELONIA, "Tortuga reptil. Solo ataca si te acercas mucho; es lenta pero muy fuerte. Solo la hiere el combate cuerpo a cuerpo. Vida: 60."),
            new Criatura("Agua", QuiuMod.NARVAL, "Toma impulso y te embiste con su cuerno. Vida: 40. Daño: 8."),
            new Criatura("Agua", QuiuMod.FLUVIOSAURUS, "Vive en ríos, lagos y cuevas altas. Muerde y rompe bloques para alcanzarte. Vida: 30. Daño: 6."),
            new Criatura("Cuevas", QuiuMod.ZARINOSA_ESPIGUEYA, "Salta a tu cabeza y te drena vida. No puedes quitártela solo: otra persona debe golpearla. Vida: 4."),
            new Criatura("Cuevas", QuiuMod.MOLUSCO_ROCOSO, "Si te alejas se entierra, te sigue bajo tierra y vuelve a salir. También aparece en cuevas del mundo normal. Vida: 40. Daño: 6."));

    /** Como conseguir (o para que sirven) los objetos. */
    private static final Map<String, String> NOTAS = Map.ofEntries(
            Map.entry("pelo_ecoria", "Esquila una fruta ecoria: fruta en la mano principal, tijeras o hacha en la otra y clic derecho."),
            Map.entry("fruta_ecoria", "Cuelga de las hojas de algunos árboles. Se puede comer."),
            Map.entry("fruta_solaria", "Cuelga de las hojas de algunos árboles. Alimenta al plumosaurio."),
            Map.entry("fruta_visionera", "Cuelga de las hojas de algunos árboles. Se puede comer."),
            Map.entry("fruta_vivina", "Cuelga de las hojas de algunos árboles. Se puede comer."),
            Map.entry("ambar_en_bruto", "Pica la mena de ámbar."),
            Map.entry("basura_plumosaurio", "Dale 5 frutas solaria a un plumosaurio."),
            Map.entry("baba_de_dactylo", "La suelta el dactylo bebé al morir."),
            Map.entry("sangre_de_reptisaurio", "La suelta el reptisaurio salvaje al morir."),
            Map.entry("manzana_ambar", "Comida que da regeneración, absorción y resistencia al fuego. Todavía no se consigue en supervivencia."),
            Map.entry("giganto_fruta", "Todavía no se consigue en supervivencia."),
            Map.entry("antidoto_cretacico", "Al beberlo da Antibiótico por 3 minutos."),
            Map.entry("mascara_anti_esporas", "Da Antibiótico mientras la llevas puesta."),
            Map.entry("fruta_de_quiu", "Clic derecho: conservas el inventario en tu próxima muerte."),
            Map.entry("saco", "Clic derecho: mochila pequeña."));

    private Vista vista = Vista.INICIO;
    private long inicioVista = Util.getMeasuringTimeMs();
    private final List<Zona> zonas = new ArrayList<>();
    private final Map<Item, List<RecipeEntry<?>>> recetas = new HashMap<>();
    private final List<Item> objetos = new ArrayList<>();
    private Item objeto;
    private int receta, pagina;
    private String categoria = CATEGORIAS[0];
    private Criatura criatura = CRIATURAS.get(0);
    private LivingEntity modelo;
    private ItemStack tooltip = ItemStack.EMPTY;

    public GuiaScreen() {
        super(Text.literal("Guia de Quiu"));
    }

    @Override
    protected void init() {
        recetas.clear();
        objetos.clear();
        for (RecipeEntry<?> e : client.world.getRecipeManager().values()) {
            if (!e.id().getNamespace().equals("quiu")) continue;
            Item salida = e.value().getResult(client.world.getRegistryManager()).getItem();
            recetas.computeIfAbsent(salida, k -> new ArrayList<>()).add(e);
        }
        for (Item i : Registries.ITEM) {
            Identifier id = Registries.ITEM.getId(i);
            if (id.getNamespace().equals("quiu") && (recetas.containsKey(i) || NOTAS.containsKey(id.getPath()))) objetos.add(i);
        }
        if (objeto == null && !objetos.isEmpty()) objeto = objetos.get(0);
    }

    @Override
    public boolean shouldPause() { return false; }

    private void cambiar(Vista nueva) {
        vista = nueva;
        inicioVista = Util.getMeasuringTimeMs();
        client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.0F));
    }

    /** Progreso 0..1 de la animacion desde que se abrio la vista. */
    private float progreso(int retraso, int duracion) {
        return Math.clamp((Util.getMeasuringTimeMs() - inicioVista - retraso) / (float) duracion, 0F, 1F);
    }

    private static float rebote(float t) {
        float u = t - 1;
        return 1 + 2.7F * u * u * u + 1.7F * u * u;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.drawTexture(TIERRA, 0, 0, 0, 0, width, height, 32, 32);
        ctx.fill(0, 0, width, height, 0x77000000);
        ctx.drawTexture(PASTO, 0, 0, 0, 0, width, 16, 16, 16);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta); // dibuja el fondo
        zonas.clear();
        tooltip = ItemStack.EMPTY;
        switch (vista) {
            case INICIO -> inicio(ctx, mouseX, mouseY);
            case CRAFTEOS -> crafteos(ctx, mouseX, mouseY);
            case CRIATURAS -> criaturas(ctx, mouseX, mouseY);
        }
        if (!tooltip.isEmpty()) ctx.drawItemTooltip(textRenderer, tooltip, mouseX, mouseY);
    }

    private void boton(DrawContext ctx, int mx, int my, int x, int y, int w, int h, String texto, boolean activo, Runnable accion) {
        Zona z = new Zona(x, y, w, h, accion);
        zonas.add(z);
        boolean encima = z.dentro(mx, my);
        ctx.fill(x - 1, y - 1, x + w + 1, y + h + 1, encima || activo ? 0xFFFFE27A : 0xFF1E2F10);
        ctx.fill(x, y, x + w, y + h, activo ? 0xFF5E9E2F : encima ? 0xFF4E8527 : 0xFF38611D);
        ctx.drawCenteredTextWithShadow(textRenderer, texto, x + w / 2, y + (h - 8) / 2, 0xFFFFFF);
    }

    private void inicio(DrawContext ctx, int mx, int my) {
        // El logo aparece creciendo con rebote y despues flota suavemente.
        int lado = Math.max(40, Math.min(height - 80, width - 40));
        float escala = rebote(progreso(0, 700));
        float flota = (float) Math.sin(Util.getMeasuringTimeMs() / 500.0) * 3F;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(width / 2F, 20 + lado / 2F + flota, 0);
        ctx.getMatrices().scale(escala, escala, 1);
        RenderSystem.enableBlend();
        ctx.drawTexture(LOGO, -lado / 2, -lado / 2, lado, lado, 0, 0, 512, 512, 512, 512);
        RenderSystem.disableBlend();
        ctx.getMatrices().pop();

        // Los botones suben desde abajo, uno despues del otro.
        int w = Math.min(130, width / 2 - 20);
        int y1 = height - 40 + (int) ((1 - rebote(progreso(450, 450))) * 60);
        int y2 = height - 40 + (int) ((1 - rebote(progreso(600, 450))) * 60);
        boton(ctx, mx, my, width / 2 - w - 8, y1, w, 24, "Crafteos", false, () -> cambiar(Vista.CRAFTEOS));
        boton(ctx, mx, my, width / 2 + 8, y2, w, 24, "Criaturas", false, () -> cambiar(Vista.CRIATURAS));
    }

    private void cabecera(DrawContext ctx, int mx, int my, String titulo) {
        boton(ctx, mx, my, 6, 20, 50, 16, "< Volver", false, () -> cambiar(Vista.INICIO));
        ctx.drawCenteredTextWithShadow(textRenderer, titulo, width / 2, 24, 0xFFE27A);
    }

    private void crafteos(DrawContext ctx, int mx, int my) {
        cabecera(ctx, mx, my, "Crafteos");
        int px = 8 - (int) ((1 - progreso(0, 250)) * 120); // la lista entra deslizandose
        int columnas = Math.max(3, (width / 2 - 20) / 20);
        int filas = Math.max(1, (height - 80) / 20);
        int porPagina = columnas * filas;
        int paginas = Math.max(1, (objetos.size() + porPagina - 1) / porPagina);
        pagina = Math.floorMod(pagina, paginas);
        for (int n = 0; n < porPagina && pagina * porPagina + n < objetos.size(); n++) {
            Item item = objetos.get(pagina * porPagina + n);
            int x = px + (n % columnas) * 20, y = 42 + (n / columnas) * 20;
            casilla(ctx, mx, my, x, y, new ItemStack(item), item == objeto);
            zonas.add(new Zona(x, y, 18, 18, () -> { objeto = item; receta = 0; }));
        }
        if (paginas > 1) {
            boton(ctx, mx, my, 8, height - 22, 18, 16, "<", false, () -> pagina--);
            ctx.drawTextWithShadow(textRenderer, (pagina + 1) + "/" + paginas, 32, height - 18, 0xFFFFFF);
            boton(ctx, mx, my, 56, height - 22, 18, 16, ">", false, () -> pagina++);
        }
        if (objeto != null) detalle(ctx, mx, my, Math.max(width / 2, 20 + columnas * 20));
    }

    private void detalle(DrawContext ctx, int mx, int my, int x) {
        int w = width - x - 8;
        ctx.fill(x, 40, x + w, height - 6, 0xB0000000);
        ctx.drawCenteredTextWithShadow(textRenderer, objeto.getName(), x + w / 2, 46, 0xFFFFFF);
        int y = 60;
        List<RecipeEntry<?>> lista = recetas.getOrDefault(objeto, List.of());
        if (!lista.isEmpty()) {
            receta = Math.floorMod(receta, lista.size());
            Recipe<?> r = lista.get(receta).value();
            int gx = x + Math.max(4, (w - 116) / 2);
            String tipo;
            if (r instanceof SmithingRecipe s) {
                tipo = "Mesa de herrería";
                casilla(ctx, mx, my, gx, y + 18, ranura(lista.get(receta).id() + "testTemplate", s::testTemplate), false);
                casilla(ctx, mx, my, gx + 20, y + 18, ranura(lista.get(receta).id() + "testBase", s::testBase), false);
                casilla(ctx, mx, my, gx + 40, y + 18, ranura(lista.get(receta).id() + "testAddition", s::testAddition), false);
            } else if (r instanceof AbstractCookingRecipe) {
                tipo = r instanceof BlastingRecipe ? "Alto horno" : "Horno";
                casilla(ctx, mx, my, gx + 20, y + 8, alternar(r.getIngredients().get(0)), false);
                casilla(ctx, mx, my, gx + 20, y + 30, new ItemStack(Items.COAL), false);
            } else {
                tipo = "Mesa de crafteo";
                int ancho = r instanceof ShapedRecipe s ? s.getWidth() : 3;
                var ingredientes = r.getIngredients();
                for (int i = 0; i < 9; i++) casilla(ctx, mx, my, gx + (i % 3) * 18, y + (i / 3) * 18, ItemStack.EMPTY, false);
                for (int i = 0; i < ingredientes.size(); i++) {
                    casilla(ctx, mx, my, gx + (i % ancho) * 18, y + (i / ancho) * 18, alternar(ingredientes.get(i)), false);
                }
            }
            ctx.drawTextWithShadow(textRenderer, "->", gx + 68, y + 23, 0xFFFFFF);
            casilla(ctx, mx, my, gx + 90, y + 18, r.getResult(client.world.getRegistryManager()), false);
            ctx.drawCenteredTextWithShadow(textRenderer, tipo, x + w / 2, y + 58, 0xBBBBBB);
            y += 70;
            if (lista.size() > 1) {
                boton(ctx, mx, my, x + w / 2 - 40, y, 80, 14, "Otra receta", false, () -> receta++);
                y += 18;
            }
        }
        String nota = NOTAS.get(Registries.ITEM.getId(objeto).getPath());
        if (nota != null) texto(ctx, nota, x + 6, y + 4, w - 12, height - 8);
    }

    private final Map<String, ItemStack> ranuras = new HashMap<>();

    /** Recorre los objetos una sola vez por ranura, no en cada frame. */
    private ItemStack ranura(String clave, java.util.function.Predicate<ItemStack> prueba) {
        return ranuras.computeIfAbsent(clave, k -> elegir(prueba));
    }

    private ItemStack elegir(java.util.function.Predicate<ItemStack> prueba) {
        for (Item i : Registries.ITEM) {
            ItemStack s = new ItemStack(i);
            if (!s.isEmpty() && prueba.test(s)) return s;
        }
        return ItemStack.EMPTY;
    }

    private ItemStack alternar(Ingredient ingrediente) {
        ItemStack[] opciones = ingrediente.getMatchingStacks();
        return opciones.length == 0 ? ItemStack.EMPTY : opciones[(int) (Util.getMeasuringTimeMs() / 1000 % opciones.length)];
    }

    private void casilla(DrawContext ctx, int mx, int my, int x, int y, ItemStack stack, boolean marcada) {
        ctx.fill(x, y, x + 18, y + 18, marcada ? 0xFFFFE27A : 0xFF2B1B10);
        ctx.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B7560);
        if (stack.isEmpty()) return;
        ctx.drawItem(stack, x + 1, y + 1);
        if (mx >= x && mx < x + 18 && my >= y && my < y + 18) tooltip = stack;
    }

    private void texto(DrawContext ctx, String s, int x, int y, int w, int abajo) {
        for (OrderedText linea : textRenderer.wrapLines(Text.literal(s), w)) {
            if (y + 9 > abajo) break;
            ctx.drawTextWithShadow(textRenderer, linea, x, y, 0xFFFFFF);
            y += 10;
        }
    }

    private void criaturas(DrawContext ctx, int mx, int my) {
        cabecera(ctx, mx, my, "Criaturas");
        int tab = (width - 16) / CATEGORIAS.length;
        for (int i = 0; i < CATEGORIAS.length; i++) {
            String c = CATEGORIAS[i];
            boton(ctx, mx, my, 8 + i * tab, 40, tab - 4, 16, c, c.equals(categoria), () -> {
                categoria = c;
                elegirCriatura(CRIATURAS.stream().filter(k -> k.categoria().equals(c)).findFirst().orElseThrow());
            });
        }
        int anchoLista = Math.min(130, width / 3);
        int y = 62;
        for (Criatura c : CRIATURAS) {
            if (!c.categoria().equals(categoria)) continue;
            String nombre = textRenderer.trimToWidth(c.tipo().getName().getString(), anchoLista - 6);
            boton(ctx, mx, my, 8, y, anchoLista, 18, nombre, c == criatura, () -> elegirCriatura(c));
            y += 22;
        }

        int x = 16 + anchoLista, w = width - x - 8;
        int alto = Math.max(40, (height - 66) / 2);
        ctx.fill(x, 60, x + w, height - 6, 0xB0000000);
        if (modelo == null) modelo = criatura.tipo().create(client.world);
        if (modelo != null) {
            var dim = criatura.tipo().getDimensions();
            int escala = (int) Math.min(50, Math.min((alto - 10) / dim.height(), w / (dim.width() * 2.5F)));
            InventoryScreen.drawEntity(ctx, x, 60, x + w, 60 + alto, Math.max(4, escala), 0.0625F, mx, my, modelo);
        }
        ctx.drawCenteredTextWithShadow(textRenderer, criatura.tipo().getName(), x + w / 2, 64 + alto, 0xFFE27A);
        texto(ctx, criatura.texto(), x + 6, 78 + alto, w - 12, height - 8);
    }

    private void elegirCriatura(Criatura c) {
        criatura = c;
        modelo = null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (Zona z : zonas) {
                if (z.dentro(mouseX, mouseY)) {
                    client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    z.accion().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (vista == Vista.CRAFTEOS && vertical != 0) {
            pagina -= (int) Math.signum(vertical);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (GuiaKey.TECLA.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
