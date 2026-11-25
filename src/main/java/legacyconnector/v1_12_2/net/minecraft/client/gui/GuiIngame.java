package legacyconnector.v1_12_2.net.minecraft.client.gui;

import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.gui.chat.IChatListener;
import legacyconnector.v1_12_2.net.minecraft.util.text.ChatType;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The in-game HUD ({@code Minecraft.ingameGUI}) as a view over the modern one: chat, action bar and titles. */
public class GuiIngame extends Gui {
    public static final GuiIngame mcc$INSTANCE = new legacyconnector.v1_12_2.net.minecraftforge.client.GuiIngameForge(null);

    /** The 1.12 chat listener registry, exposed to translated mods through the legacy field accessor. */
    protected final Map<ChatType, List<IChatListener>> chatListeners = createChatListeners();

    public GuiIngame(Minecraft mcIn) {
    }

    private Map<ChatType, List<IChatListener>> createChatListeners() {
        Map<ChatType, List<IChatListener>> listeners = new EnumMap<>(ChatType.class);
        for (ChatType type : ChatType.values()) listeners.put(type, new ArrayList<>());

        IChatListener chatOutput = (type, message) -> {
            if (message == null || hud() == null) return;
            if (type == ChatType.GAME_INFO) hud().setOverlayMessage(message.mcc$modern(), false);
            else hud().getChat().addMessage(message.mcc$modern());
        };
        listeners.get(ChatType.CHAT).add(chatOutput);
        listeners.get(ChatType.CHAT).add(new DeferredNarratorChatListener());
        listeners.get(ChatType.SYSTEM).add(chatOutput);
        listeners.get(ChatType.SYSTEM).add(new DeferredNarratorChatListener());
        listeners.get(ChatType.GAME_INFO).add(chatOutput);
        return listeners;
    }

    /**
     * The old narrator listener is optional on modern hosts. Resolve it only when chat is actually spoken: some legacy mixins refer to host
     * narrator classes that do not exist in the current Minecraft version, and eagerly resolving that listener can poison Minecraft's own
     * static initialization before the title screen is reached.
     */
    private static final class DeferredNarratorChatListener implements IChatListener {
        private static final String LISTENER_CLASS = "legacyconnector.v1_12_2.net.minecraft.client.gui.chat.NarratorChatListener";
        private volatile boolean resolved;
        private IChatListener delegate;

        @Override
        public void say(ChatType chatTypeIn, ITextComponent message) {
            IChatListener listener = delegate;
            if (!resolved) {
                synchronized (this) {
                    if (!resolved) {
                        try {
                            Class<?> type = Class.forName(LISTENER_CLASS, true, GuiIngame.class.getClassLoader());
                            Field instance = type.getField("INSTANCE");
                            Object value = instance.get(null);
                            if (value instanceof IChatListener chatListener) delegate = listener = chatListener;
                        } catch (Throwable failure) {
                            if (failure instanceof ThreadDeath death) throw death;
                            if (failure instanceof VirtualMachineError fatal) throw fatal;
                            org.slf4j.LoggerFactory.getLogger("LegacyConnector/1.12.2")
                                    .warn("The legacy narrator listener could not load; chat narration is disabled", failure);
                        } finally {
                            resolved = true;
                        }
                    }
                }
                listener = delegate;
            }
            if (listener != null) listener.say(chatTypeIn, message);
        }
    }

    // ------------------------------------------------------------------ 1.12 fields over the modern HUD (phantoms)

    /** Phantom: the client. */
    @Deprecated
    protected Minecraft mc;
    protected final java.util.Random rand = new java.util.Random();
    /** Phantom: HUD ticks since the world was joined. */
    @Deprecated
    protected int updateCounter;
    /** Phantom: the action bar text. */
    @Deprecated
    protected String overlayMessage;
    @Deprecated
    protected int overlayMessageTime;
    @Deprecated
    protected boolean animateOverlayMessageColor;
    /** Phantom: ticks the held item's name stays shown. */
    @Deprecated
    protected int remainingHighlightTicks;
    @Deprecated
    protected int playerHealth;
    @Deprecated
    protected int lastPlayerHealth;
    @Deprecated
    protected long lastSystemTime;
    @Deprecated
    protected long healthUpdateCounter;
    /** Phantom: the tab list. */
    @Deprecated
    protected GuiPlayerTabOverlay overlayPlayerList;

    private static Class<?> hudClass() {
        return net.minecraft.client.gui.Gui.class;
    }

    private static int intField(String name) {
        return org.kylepitcock.legacyconnector.v1_12_2.client.Fields1122.getInt(hudClass(), hud(), name);
    }

    private static void setField(String name, Object value) {
        org.kylepitcock.legacyconnector.v1_12_2.client.Fields1122.set(hudClass(), hud(), name, value);
    }

    public static Minecraft mcc$get$mc(GuiIngame g) {
        return Minecraft.getMinecraft();
    }

    /** Phantom: the stack whose name the HUD shows above the hotbar after a slot change. */
    @Deprecated
    public legacyconnector.v1_12_2.net.minecraft.item.ItemStack highlightingItemStack;

    public static legacyconnector.v1_12_2.net.minecraft.item.ItemStack mcc$get$highlightingItemStack(GuiIngame g) {
        Object stack = org.kylepitcock.legacyconnector.v1_12_2.client.Fields1122.get(hudClass(), hud(), "lastToolHighlight");
        return stack instanceof net.minecraft.world.item.ItemStack s ? org.kylepitcock.legacyconnector.v1_12_2.bridge.Stacks1122.fromModern(s)
                : legacyconnector.v1_12_2.net.minecraft.item.ItemStack.EMPTY;
    }

    public static void mcc$set$highlightingItemStack(GuiIngame g, legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) {
        setField("lastToolHighlight", stack == null ? net.minecraft.world.item.ItemStack.EMPTY : org.kylepitcock.legacyconnector.v1_12_2.bridge.Stacks1122.toModern(stack));
    }

    public static int mcc$get$updateCounter(GuiIngame g) {
        return hud().getGuiTicks();
    }

    public static String mcc$get$overlayMessage(GuiIngame g) {
        Object c = org.kylepitcock.legacyconnector.v1_12_2.client.Fields1122.get(hudClass(), hud(), "overlayMessageString");
        return c instanceof net.minecraft.network.chat.Component comp ? comp.getString() : "";
    }

    public static void mcc$set$overlayMessage(GuiIngame g, String message) {
        setField("overlayMessageString", message == null ? null : net.minecraft.network.chat.Component.literal(message));
    }

    public static int mcc$get$overlayMessageTime(GuiIngame g) {
        return intField("overlayMessageTime");
    }

    public static void mcc$set$overlayMessageTime(GuiIngame g, int value) {
        setField("overlayMessageTime", value);
    }

    public static boolean mcc$get$animateOverlayMessageColor(GuiIngame g) {
        return org.kylepitcock.legacyconnector.v1_12_2.client.Fields1122.getBoolean(hudClass(), hud(), "animateOverlayMessageColor");
    }

    public static void mcc$set$animateOverlayMessageColor(GuiIngame g, boolean value) {
        setField("animateOverlayMessageColor", value);
    }

    public static int mcc$get$remainingHighlightTicks(GuiIngame g) {
        return intField("toolHighlightTimer");
    }

    public static void mcc$set$remainingHighlightTicks(GuiIngame g, int value) {
        setField("toolHighlightTimer", value);
    }

    public static int mcc$get$playerHealth(GuiIngame g) {
        return intField("lastHealth");
    }

    public static void mcc$set$playerHealth(GuiIngame g, int value) {
        setField("lastHealth", value);
    }

    public static int mcc$get$lastPlayerHealth(GuiIngame g) {
        return intField("displayHealth");
    }

    public static void mcc$set$lastPlayerHealth(GuiIngame g, int value) {
        setField("displayHealth", value);
    }

    public static long mcc$get$lastSystemTime(GuiIngame g) {
        return org.kylepitcock.legacyconnector.v1_12_2.client.Fields1122.getLong(hudClass(), hud(), "lastHealthTime");
    }

    public static void mcc$set$lastSystemTime(GuiIngame g, long value) {
        setField("lastHealthTime", value);
    }

    /** 1.12 counted the heart blink in ticks of the HUD; the modern HUD keeps the tick the blinking ends. */
    public static long mcc$get$healthUpdateCounter(GuiIngame g) {
        return org.kylepitcock.legacyconnector.v1_12_2.client.Fields1122.getLong(hudClass(), hud(), "healthBlinkTime");
    }

    public static void mcc$set$healthUpdateCounter(GuiIngame g, long value) {
        setField("healthBlinkTime", value);
    }

    public static GuiPlayerTabOverlay mcc$get$overlayPlayerList(GuiIngame g) {
        return GuiPlayerTabOverlay.mcc$INSTANCE;
    }

    public GuiPlayerTabOverlay getTabList() {
        return GuiPlayerTabOverlay.mcc$INSTANCE;
    }

    /** A chat message of the given kind: game info goes to the action bar, the rest to the chat. */
    public void addChatMessage(legacyconnector.v1_12_2.net.minecraft.util.text.ChatType chatTypeIn, legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent message) {
        if (message == null || hud() == null) return; // a mod chatting during init (before the HUD exists)
        for (IChatListener listener : chatListeners.get(chatTypeIn)) listener.say(chatTypeIn, message);
    }

    private static net.minecraft.client.gui.Gui hud() {
        return net.minecraft.client.Minecraft.getInstance().gui;
    }

    public GuiNewChat getChatGUI() {
        return GuiNewChat.mcc$INSTANCE;
    }

    public int getUpdateCounter() {
        return hud().getGuiTicks();
    }

    public FontRenderer getFontRenderer() {
        return FontRenderer.mcc$INSTANCE;
    }

    /** The action bar text ({@code animateColor}: the jukebox's rainbow). */
    public void setOverlayMessage(String message, boolean animateColor) {
        hud().setOverlayMessage(net.minecraft.network.chat.Component.literal(message), animateColor);
    }

    public void setOverlayMessage(legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent component, boolean animateColor) {
        if (component != null) hud().setOverlayMessage(component.mcc$modern(), animateColor);
    }

    public void setRecordPlayingMessage(String recordName) {
        hud().setNowPlaying(net.minecraft.network.chat.Component.literal(recordName));
    }

    public void displayTitle(String title, String subTitle, int timeFadeIn, int displayTime, int timeFadeOut) {
        var h = hud();
        if (title == null && subTitle == null && timeFadeIn < 0 && displayTime < 0 && timeFadeOut < 0) {
            h.clear();
            return;
        }
        if (title != null) h.setTitle(net.minecraft.network.chat.Component.literal(title));
        if (subTitle != null) h.setSubtitle(net.minecraft.network.chat.Component.literal(subTitle));
        if (timeFadeIn >= 0 || displayTime >= 0 || timeFadeOut >= 0) h.setTimes(timeFadeIn, displayTime, timeFadeOut);
    }

    /** The boss bars (area R2b). */
    public GuiBossOverlay getBossOverlay() {
        return GuiBossOverlay.mcc$INSTANCE;
    }

    // ------------------------------------------------------------------ vignette and spectator hotbar (runtime list, client)

    /** Phantom: the vignette's eased brightness (the modern HUD's). */
    @Deprecated
    public float prevVignetteBrightness;

    public static float mcc$get$prevVignetteBrightness(GuiIngame g) {
        return hud().vignetteBrightness;
    }

    public static void mcc$set$prevVignetteBrightness(GuiIngame g, float value) {
        hud().vignetteBrightness = value;
    }

    private GuiSpectator mcc$spectatorGui;

    /** Phantom: the spectator hotbar (a view of the modern HUD's). */
    @Deprecated
    protected GuiSpectator spectatorGui;

    public static GuiSpectator mcc$get$spectatorGui(GuiIngame g) {
        return g.getSpectatorGui();
    }

    public static void mcc$set$spectatorGui(GuiIngame g, GuiSpectator value) {
        g.mcc$spectatorGui = value;
    }

    public GuiSpectator getSpectatorGui() {
        if (mcc$spectatorGui == null) mcc$spectatorGui = new GuiSpectator(Minecraft.getMinecraft());
        return mcc$spectatorGui;
    }
}
