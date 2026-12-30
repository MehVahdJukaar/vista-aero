package net.mehvahdjukaar.vista_aero.client;

import net.mehvahdjukaar.moonlight.api.util.math.Vec2i;
import net.mehvahdjukaar.vista.api.ITvAccess;
import net.mehvahdjukaar.vista.api.VideoContent;
import net.mehvahdjukaar.vista.api.VistaClientApi;
import net.mehvahdjukaar.vista.api.client.IVideoSource;
import net.mehvahdjukaar.vista.common.cable.CableSignal;
import net.mehvahdjukaar.vista.common.tv.IntAnimationState;
import net.mehvahdjukaar.vista.common.tv.TVBlockEntity;
import net.mehvahdjukaar.vista_aero.common.tablet.TabletItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public class TabletScreen implements ITvAccess {

    private static final int EXPIRE_TICKS = 100;
    private static final int NOISE_STEPS = 16;


    //item renderers dont know who holds the item so its by what it plays
    private static final Map<Key, TabletScreen> SCREENS = new HashMap<>();
    private static int nextId = 0;

    private final String id = "tablet_" + nextId++;
    private final IVideoSource videoSource;
    private final IntAnimationState noiseAnimation = new IntAnimationState(NOISE_STEPS, NOISE_STEPS);
    private int noise = 0;
    private int playbackTicks;
    private int unusedTicks = 0;

    private TabletScreen(VideoContent content, long startTime) {
        this.videoSource = VistaClientApi.createVideoSource(content);
        this.playbackTicks = (int) Math.max(0, getTvLevel().getGameTime() - startTime);
    }

    @Nullable
    public static TabletScreen get(ItemStack stack) {
        if (!TabletItem.isOn(stack)) {
            return null;
        }

        Key key = new Key(TabletItem.getContent(stack), TabletItem.getStartTime(stack));
        TabletScreen screen = SCREENS.computeIfAbsent(key, k -> new TabletScreen(k.content, k.startTime));

        CableSignal tuned = TabletItem.getTunedSignal(stack);
        screen.noise = tuned == null ? 0 : Math.round((1 - tuned.strength()) * NOISE_STEPS);
        screen.unusedTicks = 0;
        return screen;
    }

    public static void tickAll() {
        SCREENS.values().removeIf(s -> s.unusedTicks++ > EXPIRE_TICKS);
        for (TabletScreen s : SCREENS.values()) {
            s.playbackTicks++;
            s.noiseAnimation.moveTowards(s.noise);
        }
    }

    public static void clear() {
        SCREENS.clear();
    }

    public IVideoSource getVideoSource() {
        return videoSource;
    }

    @Override
    public @Nullable BlockEntity asBlockEntity() {
        return null;
    }

    @Override
    public String getScreenId() {
        return id;
    }

    @Override
    public Level getTvLevel() {
        return Minecraft.getInstance().level;
    }

    @Override
    public int getPlaybackTicks() {
        return playbackTicks;
    }

    @Override
    public Vec2i getScreenPixelSize() {
        return TVBlockEntity.MIN_SCREEN_PIXEL_SIZE_VEC;
    }

    @Override
    public Vec3 getSpeakerSourcePos() {
        return Minecraft.getInstance().player.getEyePosition();
    }

    @Override
    public boolean hasSpeaker() {
        return true;
    }

    @Override
    public boolean isPaused() {
        return false;
    }

    @Override
    public boolean showsTime() {
        return false;
    }

    @Override
    public IntAnimationState getFadeAnimation() {
        return IntAnimationState.NO_ANIM;
    }

    @Override
    public IntAnimationState getNoiseAnimation(float partialTick) {
        return noiseAnimation;
    }

    private record Key(VideoContent content, long startTime) {
    }
}
