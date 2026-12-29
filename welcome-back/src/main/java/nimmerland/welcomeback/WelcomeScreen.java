package nimmerland.welcomeback;

import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;

final class WelcomeScreen extends Screen {
    private enum Step { ASK, BUSY, DONE, FAILED }

    private final Screen title;
    private final List<MoveIn.Old> found;
    private MoveIn move;
    private int pick;
    private Step step = Step.ASK;
    private String error = "";
    private long shown = -1;
    private MultiLineLabel text = MultiLineLabel.EMPTY;

    WelcomeScreen(Screen title, List<MoveIn.Old> found) {
        super(t("title"));
        this.title = title;
        this.found = found;
    }

    private static Component t(String key, Object... args) {
        return Component.translatable("nimmerland_welcome_back." + key, args);
    }

    @Override
    protected void init() {
        text = MultiLineLabel.create(font, message(), Math.min(width - 40, 340));
        int y = Math.min(height - 30, top() + text.getLineCount() * 11 + 16);
        if (step == Step.ASK) {
            boolean more = found.size() > 1;
            if (more) y = Math.min(y, height - 54);
            addRenderableWidget(Button.builder(t("yes"), b -> start()).bounds(width / 2 - 155, y, 150, 20).build());
            addRenderableWidget(Button.builder(t("no"), b -> finish("no")).bounds(width / 2 + 5, y, 150, 20).build());
            if (more) addRenderableWidget(Button.builder(t("other", pick + 1, found.size()), b -> {
                pick = (pick + 1) % found.size();
                rebuildWidgets();
            }).bounds(width / 2 - 75, y + 24, 150, 20).build());
        } else if (step != Step.BUSY) {
            addRenderableWidget(Button.builder(t("play"), b -> minecraft.setScreen(title)).bounds(width / 2 - 75, y, 150, 20).build());
        }
    }

    private int top() {
        return Math.max(34, height / 2 - 80);
    }

    private Component message() {
        return switch (step) {
            case ASK -> t("question", found.get(pick).name(), DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).format(found.get(pick).played().toInstant().atZone(ZoneId.systemDefault())));
            case BUSY -> t("busy", move.copied.get() >> 20, move.total >> 20);
            case DONE -> move.left.isEmpty() ? t("done") : t("done").copy().append("\n\n").append(t("left", String.join(", ", move.left)));
            case FAILED -> t("failed", error);
        };
    }

    private void start() {
        MoveIn.Old old = found.get(pick);
        move = new MoveIn();
        show(Step.BUSY);
        CompletableFuture.runAsync(() -> {
            try {
                move.copy(old.folder(), WelcomeBack.GAME);
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }, Util.ioPool()).whenCompleteAsync((ok, problem) -> {
            try {
                // the settings come even if a folder could not be copied
                MoveIn.copyOptions(old.folder(), WelcomeBack.GAME);
                String language = minecraft.options.languageCode;
                List<String> packs = List.copyOf(minecraft.options.resourcePacks);
                minecraft.options.load();
                minecraft.resizeDisplay();
                if (problem != null) throw problem;
                MoveIn.done(WelcomeBack.GAME, "yes");
                WelcomeBack.LOG.info("Brought {} MB over from {}", move.copied.get() >> 20, old.name());
                chooseShader(MoveIn.shader(old.folder(), WelcomeBack.GAME));
                show(Step.DONE);
                boolean newLanguage = !language.equals(minecraft.options.languageCode);
                if (newLanguage) minecraft.getLanguageManager().setSelected(minecraft.options.languageCode);
                // the game only knows the packs that were there when it started
                if (!packs.equals(minecraft.options.resourcePacks)) {
                    minecraft.getResourcePackRepository().reload();
                    minecraft.options.loadSelectedResourcePacks(minecraft.getResourcePackRepository());
                    minecraft.reloadResourcePacks();
                } else if (newLanguage) minecraft.reloadResourcePacks();
            } catch (Throwable e) {
                WelcomeBack.LOG.error("Could not bring everything over", e);
                Throwable cause = e;
                while (cause.getCause() != null) cause = cause.getCause();
                error = cause.getClass().getSimpleName() + ": " + cause.getMessage();
                show(Step.FAILED);
            }
        }, minecraft);
    }

    /** Only chosen, not switched on: shaders stay off until the player wants them. Iris holds its settings in memory, so its file can't just be written. */
    private static void chooseShader(String name) {
        if (name.isEmpty() || !ModList.get().isLoaded("iris")) return;
        try {
            Object config = Class.forName("net.irisshaders.iris.Iris").getMethod("getIrisConfig").invoke(null);
            config.getClass().getMethod("setShaderPackName", String.class).invoke(config, name);
            config.getClass().getMethod("save").invoke(config);
        } catch (ReflectiveOperationException e) {
            WelcomeBack.LOG.warn("Could not choose the old shader {}", name, e);
        }
    }

    private void show(Step next) {
        step = next;
        rebuildWidgets();
    }

    private void finish(String answer) {
        try {
            MoveIn.done(WelcomeBack.GAME, answer);
        } catch (IOException e) {
            WelcomeBack.LOG.warn("Could not save the answer", e);
        }
        minecraft.setScreen(title);
    }

    @Override
    public void tick() {
        if (step == Step.BUSY && shown != move.copied.get() >> 20) {
            shown = move.copied.get() >> 20;
            rebuildWidgets();
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        g.drawCenteredString(font, getTitle(), width / 2, top() - 20, 0xFFD27F);
        text.renderCentered(g, width / 2, top(), 11, 0xFFFFFF);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
