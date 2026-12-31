package client.movement;

import client.module.ClientModule;
import client.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

/**
 * Singleplayer-only Scaffold practice module for local world testing.
 */
public final class Scaffold extends ClientModule {

    private final Setting.ModeValue mode = new Setting.ModeValue(
            "Mode", "Normal", new String[] {"Normal", "Fast", "Expand", "Diagonal", "GodBridge", "TellyBridge"});
    private final Setting.NumberValue delay = new Setting.NumberValue("Place Delay (ms)", 35.0f, 0.0f, 500.0f);
    private final Setting.NumberValue expandLength = new Setting.NumberValue("Expand Blocks", 2.0f, 1.0f, 5.0f);
    private final Setting.BooleanValue autoJump = new Setting.BooleanValue("Auto Jump", false);
    private final Setting.NumberValue jumpDelay = new Setting.NumberValue("Jump Delay (ms)", 120.0f, 0.0f, 500.0f);
    private final Setting.BooleanValue tower = new Setting.BooleanValue("Tower", true);
    private final Setting.NumberValue towerBoost = new Setting.NumberValue("Tower Boost", 0.42f, 0.30f, 0.60f);
    private final Setting.BooleanValue safeWalk = new Setting.BooleanValue("SafeWalk", true);
    private final Setting.BooleanValue silentSwap = new Setting.BooleanValue("Silent Swap", true);
    private final Setting.BooleanValue swingHand = new Setting.BooleanValue("Swing Hand", true);
    private final Setting.BooleanValue preview = new Setting.BooleanValue("Preview", true);
    private final Setting.BooleanValue keepY = new Setting.BooleanValue("Keep Y", false);

    // Fail closed: the module stays inactive until a trusted local-world check sets this.
    private boolean singleplayerContext = false;
    private float placeTimerMs = 0.0f;
    private float jumpTimerMs = 0.0f;
    private double lockedY = Double.NaN;
    private int godBridgeStepCount = 0;

    public Scaffold() {
        super("Scaffold", "Singleplayer practice bridging with delay, jump, and tower controls.", Category.MOVEMENT, 0);
        addSetting(mode);
        addSetting(delay);
        addSetting(expandLength);
        addSetting(autoJump);
        addSetting(jumpDelay);
        addSetting(tower);
        addSetting(towerBoost);
        addSetting(safeWalk);
        addSetting(silentSwap);
        addSetting(swingHand);
        addSetting(preview);
        addSetting(keepY);
    }

    /** Must be called with the actual current-world singleplayer status. */
    public void setSingleplayerContext(boolean singleplayer) {
        this.singleplayerContext = singleplayer;
        if (!singleplayer) {
            placeTimerMs = 0.0f;
            jumpTimerMs = 0.0f;
            lockedY = Double.NaN;
            godBridgeStepCount = 0;
        }
    }

    public boolean canRunInCurrentWorld() {
        return singleplayerContext;
    }

    @Override
    public void onTick(float deltaTime) {
        if (!canRunInCurrentWorld()) return;

        Minecraft client = Minecraft.getInstance();
        if (client == null || client.player == null || client.level == null || client.gameMode == null) {
            lockedY = Double.NaN;
            return;
        }

        LocalPlayer player = client.player;
        Level level = client.level;
        float dtMs = deltaTime > 1.0f ? deltaTime : deltaTime * 1000.0f;
        placeTimerMs += dtMs;
        jumpTimerMs += dtMs;

        if (keepY.getValue()) {
            if (Double.isNaN(lockedY) || player.onGround()) lockedY = Math.floor(player.getY()) - 1.0;
        } else {
            lockedY = Double.NaN;
        }

        String activeMode = mode.getValue();
        handleJumpAndTower(player, activeMode);

        if (safeWalk.getValue() && player.onGround() && !player.input.jumping) {
            applyEdgeClamp(level, player);
        }

        if (placeTimerMs < delay.getValue()) return;

        int blockSlot = findBlockSlot(player);
        if (blockSlot == -1) return;

        List<BlockPos> targets = getTargetsForMode(player, activeMode);
        if (targets.isEmpty()) return;

        int previousSlot = player.getInventory().selected;
        boolean swapped = false;

        for (BlockPos target : targets) {
            if (!level.getBlockState(target).canBeReplaced()) continue;
            if (!swapped && previousSlot != blockSlot) {
                player.getInventory().selected = blockSlot;
                swapped = true;
            }
            if (placeBlock(client, level, player, target)) {
                placeTimerMs = 0.0f;
                godBridgeStepCount++;
            }
        }

        if (swapped && silentSwap.getValue()) {
            player.getInventory().selected = previousSlot;
        }
    }

    private void handleJumpAndTower(LocalPlayer player, String activeMode) {
        boolean moving = Math.abs(player.getDeltaMovement().x) > 0.05 || Math.abs(player.getDeltaMovement().z) > 0.05;

        if (activeMode.equals("GodBridge") && player.onGround() && moving && godBridgeStepCount >= 7) {
            player.jumpFromGround();
            godBridgeStepCount = 0;
            jumpTimerMs = 0.0f;
        } else if ((autoJump.getValue() || activeMode.equals("TellyBridge"))
                && player.onGround() && moving && jumpTimerMs >= jumpDelay.getValue()) {
            player.jumpFromGround();
            jumpTimerMs = 0.0f;
        }

        if (tower.getValue() && player.input.jumping && !moving) {
            Vec3 vel = player.getDeltaMovement();
            player.setDeltaMovement(vel.x * 0.3, towerBoost.getValue(), vel.z * 0.3);
        }
    }

    private List<BlockPos> getTargetsForMode(LocalPlayer player, String activeMode) {
        List<BlockPos> targets = new ArrayList<>();
        double targetY = Double.isNaN(lockedY) ? (player.getY() - 1.0) : lockedY;
        BlockPos below = BlockPos.containing(player.getX(), targetY, player.getZ());

        switch (activeMode) {
            case "Fast" -> {
                targets.add(below);
                Vec3 m = player.getDeltaMovement();
                BlockPos ahead = BlockPos.containing(player.getX() + m.x * 2.2, targetY, player.getZ() + m.z * 2.2);
                if (!ahead.equals(below)) targets.add(ahead);
            }
            case "Expand" -> {
                targets.add(below);
                Direction facing = player.getDirection();
                int count = Math.round(expandLength.getValue());
                for (int i = 1; i <= count; i++) targets.add(below.relative(facing, i));
            }
            case "Diagonal" -> {
                targets.add(below);
                Vec3 look = player.getLookAngle();
                int sx = look.x > 0.25 ? 1 : (look.x < -0.25 ? -1 : 0);
                int sz = look.z > 0.25 ? 1 : (look.z < -0.25 ? -1 : 0);
                if (sx != 0) targets.add(below.offset(sx, 0, 0));
                if (sz != 0) targets.add(below.offset(0, 0, sz));
                if (sx != 0 && sz != 0) targets.add(below.offset(sx, 0, sz));
            }
            case "GodBridge" -> {
                targets.add(below);
                targets.add(below.relative(player.getDirection(), 1));
            }
            case "TellyBridge" -> {
                if (!player.onGround()) {
                    targets.add(below);
                    targets.add(below.relative(player.getDirection(), 1));
                }
            }
            default -> targets.add(below);
        }
        return targets;
    }

    private boolean placeBlock(Minecraft client, Level level, LocalPlayer player, BlockPos target) {
        for (Direction dir : Direction.values()) {
            BlockPos support = target.relative(dir);
            if (!level.getBlockState(support).isAir() && level.getBlockState(support).getFluidState().isEmpty()) {
                Direction face = dir.getOpposite();
                Vec3 hit = Vec3.atCenterOf(support).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
                client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, support, false));
                if (swingHand.getValue()) player.swing(InteractionHand.MAIN_HAND);
                return true;
            }
        }
        return false;
    }

    private void applyEdgeClamp(Level level, LocalPlayer player) {
        Vec3 vel = player.getDeltaMovement();
        BlockPos next = BlockPos.containing(player.getX() + vel.x * 1.5, player.getY() - 1.0, player.getZ() + vel.z * 1.5);
        if (level.getBlockState(next).isAir()) {
            player.setDeltaMovement(vel.x * 0.15, vel.y, vel.z * 0.15);
        }
    }

    private int findBlockSlot(LocalPlayer player) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof BlockItem) return slot;
        }
        return -1;
    }
}