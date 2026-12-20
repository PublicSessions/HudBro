package com.ciallo.module.render;

import com.ciallo.module.Category;
import com.ciallo.module.Module;
import com.ciallo.setting.BooleanSetting;
import com.ciallo.setting.EnumSetting;
import com.ciallo.setting.NumberSetting;
import com.ciallo.setting.TextSetting;
import com.ciallo.util.KeyBinds;
import com.ciallo.util.MC;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Free look: turn the camera without turning the body, so the player keeps moving the way they were
 * facing. Ported from the {@code freelook} mod by Celibistrial.
 *
 * <p>How it works: {@link MixinEntityFreeLook} diverts the mouse rotation into a camera rotation stored
 * on the player and cancels {@code Entity#turn}, so the body never moves; {@link MixinCameraFreeLook}
 * then points the camera at that rotation. Free looking is driven by the key binds, not by the module
 * toggle: the module being enabled is only the master switch.</p>
 *
 * <p>Two modes, as in the original. In hold mode the keys are held down and the view springs back on
 * release; in toggle mode a key press starts free looking and pressing the same perspective again stops
 * it. Each of the three perspectives can have its own key, plus one that uses the configured
 * perspective.</p>
 */
public class FreeLook extends Module {
    public static FreeLook INSTANCE;

    private static final double NANOS_PER_MILLI = 1_000_000.0;

    private final BooleanSetting holdMode = this.m28(new BooleanSetting("HoldMode", true));
    private final EnumSetting<CameraType> perspective =
            this.m28(new EnumSetting<>("Perspective", CameraType.THIRD_PERSON_BACK));
    private final NumberSetting maxHeadYaw =
            this.m28(new NumberSetting("MaxHeadYaw", 360.0, 5.0, 360.0, 5.0));
    /** How long the slide between first and third person takes. */
    private final NumberSetting transitionMs =
            this.m28(new NumberSetting("TransitionMs", 250.0, 0.0, 1000.0, 10.0));
    private final TextSetting disabledServers =
            this.m28(new TextSetting("DisabledServers", "hypixel.net", "Comma separated"));

    /** Whether the free look rotation is currently being applied. Read by both mixins. */
    private static boolean active;
    /** True while connected to a server the free look is blocked on. */
    private static boolean blocked;

    private CameraType lastPerspective;
    private CameraType freeLookPerspective;
    private KeyMapping currentHoldKey;
    /** Whether the slide between the head and the detached camera is still running. */
    private boolean transitioning;
    /** Factor the camera settles at when no slide is running: 0 at the head, 1 at the third person distance. */
    private float settleFactor = 1.0f;
    private float transitionFrom;
    private float transitionTo = 1.0f;
    private long transitionStartNanos;
    private long transitionDurationNanos;
    /** Perspective to switch to once the slide ends, or null to leave it alone. */
    private CameraType pendingType;
    /** Whether the view is easing from the free look angle back to the body's own rotation. */
    private boolean returningView;
    private float viewReturnFromYaw;
    private float viewReturnFromPitch;
    private long viewReturnStartNanos;
    private long viewReturnDurationNanos;

    public FreeLook() {
        super("FreeLook", "Look around without turning your body.", Category.RENDER);
        this.setChinese("自由视角");
        this.setChineseDescription("只转动视角，不改变身体朝向；可在模块设置里调整模式、默认视角与转头范围");
        // Free look is started by its key binds rather than from the HUD list, so it starts switched on:
        // the module toggle only acts as a master switch that stops a running free look.
        this.setFlag3(true);
        INSTANCE = this;
    }

    /** Whether the free look camera rotation is being applied right now. */
    public boolean isFreeLooking() {
        return active;
    }

    /** Whether free looking is switched off for the server that is connected to. */
    public static boolean isBlocked() {
        return blocked;
    }

    /** Widest the head may turn away from the direction it was facing, in degrees. */
    public float getMaxHeadYaw() {
        return (float) this.maxHeadYaw.getValue();
    }

    @Override
    public void onDisable() {
        // The module was switched off mid free look, so hand the camera back before losing the module.
        stopFreeLooking(MC.getMc());
    }

    /**
     * Called every client tick: drives the mode, the keys and the perspective animation.
     */
    public void onTick(Minecraft client) {
        if (!this.isEnabled() || blocked) {
            if (active) {
                stopFreeLooking(client);
            }
            return;
        }
        if (this.holdMode.getValue()) {
            this.tickHoldMode(client);
        } else {
            this.tickToggleMode(client);
        }
    }

    private void tickHoldMode(Minecraft client) {
        KeyMapping pressed = this.getPressedHoldKey();
        if (!active) {
            if (pressed != null) {
                startFreeLooking(client, perspectiveFor(pressed));
                this.currentHoldKey = pressed;
            }
        } else if (this.currentHoldKey != null && !this.currentHoldKey.isDown()) {
            stopFreeLooking(client);
        }
    }

    private void tickToggleMode(Minecraft client) {
        CameraType requested = this.consumeToggleKey();
        if (requested == null) {
            return;
        }
        if (!active) {
            startFreeLooking(client, requested);
        } else if (this.freeLookPerspective == requested) {
            // Pressing the same perspective again turns free looking off.
            stopFreeLooking(client);
        } else {
            setFreeLookPerspective(client, requested);
        }
    }

    private KeyMapping getPressedHoldKey() {
        if (KeyBinds.FREE_LOOK_FIRST_PERSON.isDown()) {
            return KeyBinds.FREE_LOOK_FIRST_PERSON;
        }
        if (KeyBinds.FREE_LOOK_SECOND_PERSON.isDown()) {
            return KeyBinds.FREE_LOOK_SECOND_PERSON;
        }
        if (KeyBinds.FREE_LOOK_THIRD_PERSON.isDown()) {
            return KeyBinds.FREE_LOOK_THIRD_PERSON;
        }
        if (KeyBinds.FREE_LOOK.isDown()) {
            return KeyBinds.FREE_LOOK;
        }
        return null;
    }

    private CameraType consumeToggleKey() {
        if (KeyBinds.FREE_LOOK_FIRST_PERSON.consumeClick()) {
            return CameraType.FIRST_PERSON;
        }
        if (KeyBinds.FREE_LOOK_SECOND_PERSON.consumeClick()) {
            return CameraType.THIRD_PERSON_FRONT;
        }
        if (KeyBinds.FREE_LOOK_THIRD_PERSON.consumeClick()) {
            return CameraType.THIRD_PERSON_BACK;
        }
        if (KeyBinds.FREE_LOOK.consumeClick()) {
            return this.perspective.getValue();
        }
        return null;
    }

    private CameraType perspectiveFor(KeyMapping key) {
        if (key == KeyBinds.FREE_LOOK_FIRST_PERSON) {
            return CameraType.FIRST_PERSON;
        }
        if (key == KeyBinds.FREE_LOOK_SECOND_PERSON) {
            return CameraType.THIRD_PERSON_FRONT;
        }
        if (key == KeyBinds.FREE_LOOK_THIRD_PERSON) {
            return CameraType.THIRD_PERSON_BACK;
        }
        return this.perspective.getValue();
    }

    private void startFreeLooking(Minecraft client, CameraType requested) {
        this.lastPerspective = client.options.getCameraType();
        this.freeLookPerspective = requested;
        this.settleFactor = this.lastPerspective.isFirstPerson() ? 0.0f : 1.0f;
        this.transitioning = false;
        this.pendingType = null;
        this.returningView = false;
        active = true;
        if (client.player instanceof CameraOverriddenEntity camera) {
            // Start from the direction the body is facing, which also re-anchors the yaw limit.
            camera.freelook$setCameraYaw(client.player.getYRot());
            camera.freelook$setCameraPitch(client.player.getXRot());
        }
        applyPerspective(client, requested);
    }

    private void setFreeLookPerspective(Minecraft client, CameraType requested) {
        this.freeLookPerspective = requested;
        applyPerspective(client, requested);
    }

    /**
     * Switches to the requested perspective, sliding the camera out of or into the player's head when
     * that changes whether the camera is detached at all.
     *
     * <p>The order of the switch and the slide matters. {@code Camera#move} is only called while the
     * camera is detached, so a slide <em>towards</em> the head has to keep the third person type and
     * switch to first person once it arrives, while a slide <em>away</em> from the head has to switch
     * to third person first and then animate the distance out.</p>
     *
     * <p>Front and back third person sit at the same distance, so swapping between them is instant,
     * which is what the game itself does on F5.</p>
     */
    private void applyPerspective(Minecraft client, CameraType requested) {
        boolean targetDetached = !requested.isFirstPerson();
        boolean currentlyDetached = !client.options.getCameraType().isFirstPerson();
        float targetFactor = targetDetached ? 1.0f : 0.0f;

        if (targetDetached == currentlyDetached) {
            // No head to cross, so the distance stays the same and only the flip changes. Keep any
            // slide that is still running instead of snapping it to its end.
            client.options.setCameraType(requested);
            if (this.transitioning) {
                startTransition(targetFactor, null);
            } else {
                this.settleFactor = targetFactor;
            }
            return;
        }
        if (targetDetached) {
            // Leaving the head: become third person now, otherwise Camera#move is never called and
            // there would be no distance to animate.
            client.options.setCameraType(requested);
            startTransition(1.0f, null);
        } else {
            // Heading for the head: stay detached so the distance can be animated, and only switch to
            // first person once the camera has arrived there.
            startTransition(0.0f, requested);
        }
    }

    private void stopFreeLooking(Minecraft client) {
        active = false;
        this.freeLookPerspective = null;
        this.currentHoldKey = null;
        beginViewReturn();
        if (this.lastPerspective == null) {
            return;
        }
        applyPerspective(client, this.lastPerspective);
    }

    /**
     * Starts blending the view from wherever free look left it back to the body's own rotation, so
     * letting go does not whip the camera around in a single frame.
     */
    private void beginViewReturn() {
        if (!(MC.getMc().player instanceof CameraOverriddenEntity camera)) {
            this.returningView = false;
            return;
        }
        this.viewReturnFromYaw = camera.freelook$getCameraYaw();
        this.viewReturnFromPitch = camera.freelook$getCameraPitch();
        this.viewReturnDurationNanos = this.transitionDuration();
        this.viewReturnStartNanos = System.nanoTime();
        this.returningView = this.viewReturnDurationNanos > 0L;
    }

    /**
     * Starts a slide towards the given factor, picking up wherever the current one had got to so an
     * interrupted slide never jumps.
     *
     * @param pendingType perspective to switch to when the slide ends, or null to leave it alone
     */
    private void startTransition(float target, CameraType pendingType) {
        this.transitionFrom = this.transitionFactor();
        this.transitionTo = target;
        this.pendingType = pendingType;
        this.transitionDurationNanos = this.transitionDuration();
        this.transitionStartNanos = System.nanoTime();
        this.transitioning = this.transitionDurationNanos > 0L && this.transitionFrom != target;
        if (!this.transitioning) {
            finishTransition();
        }
    }

    /** Ends the slide, settling the camera and applying the perspective that was waiting for it. */
    private void finishTransition() {
        this.transitioning = false;
        this.settleFactor = this.transitionTo;
        CameraType pending = this.pendingType;
        this.pendingType = null;
        if (pending != null) {
            MC.getMc().options.setCameraType(pending);
        }
    }

    private long transitionDuration() {
        return Math.max(0L, Math.round(this.transitionMs.getValue() * NANOS_PER_MILLI));
    }

    /**
     * Called at the start of every client tick: retires animations whose time has run out.
     *
     * <p>The animations themselves are evaluated per frame from wall clock time, not advanced here; a
     * tick is only used to decide when they are over, because the perspective can only be changed
     * between frames.</p>
     */
    public void startTick() {
        long now = System.nanoTime();
        if (this.transitioning) {
            boolean expired = now - this.transitionStartNanos >= this.transitionDurationNanos;
            // A slide into the head is finished a moment early: the last few frames would otherwise sit
            // inside the player's head in third person, waiting for the tick to switch the type, and the
            // remaining distance is too small to see.
            boolean arrived = this.transitionTo == 0.0f && this.transitionFactor() <= 0.01f;
            if (expired || arrived) {
                finishTransition();
            }
        }
        if (this.returningView && now - this.viewReturnStartNanos >= this.viewReturnDurationNanos) {
            this.returningView = false;
        }
    }

    /**
     * How far along the perspective animation is, 0 at the head and 1 at the third person distance.
     *
     * <p>Evaluated from wall clock time so the camera moves on every rendered frame instead of in one
     * step per tick. Advancing per tick gave twenty steps a second, which reads as a stutter no matter
     * how smooth the curve is.</p>
     */
    public float transitionFactor() {
        if (!this.transitioning) {
            return this.settleFactor;
        }
        float progress = this.transitionProgress(this.transitionStartNanos, this.transitionDurationNanos);
        return Mth.lerp(ease(progress), this.transitionFrom, this.transitionTo);
    }

    /** Whether the perspective animation is still running. */
    public boolean isTransitioning() {
        return this.transitioning;
    }

    /** Whether the view is still easing back to the body's rotation after free look ended. */
    public boolean isReturningView() {
        return this.returningView;
    }

    /** How far the view has eased back to the body's rotation, 0 at the free look angle and 1 at the body's. */
    public float viewReturnFactor() {
        if (!this.returningView) {
            return 1.0f;
        }
        return ease(this.transitionProgress(this.viewReturnStartNanos, this.viewReturnDurationNanos));
    }

    /** Free look yaw the view is easing back from. */
    public float viewReturnFromYaw() {
        return this.viewReturnFromYaw;
    }

    /** Free look pitch the view is easing back from. */
    public float viewReturnFromPitch() {
        return this.viewReturnFromPitch;
    }

    /** Progress of an animation in 0..1, clamped so a late frame cannot overshoot. */
    private float transitionProgress(long startNanos, long durationNanos) {
        if (durationNanos <= 0L) {
            return 1.0f;
        }
        long elapsed = System.nanoTime() - startNanos;
        if (elapsed >= durationNanos) {
            return 1.0f;
        }
        return (float) ((double) elapsed / (double) durationNanos);
    }

    /**
     * Ease in and out cubic: the camera leaves and arrives at rest, so neither end of the slide pops.
     * A one sided curve starts at full speed, which reads as a jerk on the first frame; a straight line
     * reads as mechanical.
     */
    private static float ease(float t) {
        if (t < 0.5f) {
            return 4.0f * t * t * t;
        }
        float inverse = -2.0f * t + 2.0f;
        return 1.0f - inverse * inverse * inverse * 0.5f;
    }

    /** Re-checks the blocked server list, called when joining a server. */
    public void onServerJoined() {
        ServerData server = MC.getMc().getCurrentServer();
        blocked = false;
        if (server == null || server.ip == null) {
            return;
        }
        String address = server.ip.toLowerCase(Locale.ROOT);
        for (String blockedServer : this.getDisabledServers()) {
            if (!blockedServer.isEmpty() && address.contains(blockedServer.toLowerCase(Locale.ROOT))) {
                blocked = true;
                return;
            }
        }
    }

    /** Clears the blocked flag, called when leaving a server. */
    public void onServerLeft() {
        blocked = false;
    }

    private List<String> getDisabledServers() {
        List<String> servers = new ArrayList<>();
        for (String entry : this.disabledServers.getValue().split(",")) {
            String trimmed = entry.trim();
            if (!trimmed.isEmpty()) {
                servers.add(trimmed);
            }
        }
        return servers;
    }
}