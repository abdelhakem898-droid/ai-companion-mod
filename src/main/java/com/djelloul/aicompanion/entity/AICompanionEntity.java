package com.djelloul.aicompanion.entity;

import com.djelloul.aicompanion.ai.CompanionBrain;
import com.djelloul.aicompanion.ai.task.*;
import com.djelloul.aicompanion.compat.EpicFightCompat;
import com.djelloul.aicompanion.compat.PlayerActionReplicator;
import com.djelloul.aicompanion.compat.PunchyCompat;
import com.djelloul.aicompanion.config.CompanionConfig;
import com.djelloul.aicompanion.inventory.CompanionInventory;
import com.djelloul.aicompanion.network.PacketHandler;
import com.djelloul.aicompanion.network.packet.CompanionCommandPacket;
import com.djelloul.aicompanion.network.packet.CompanionSyncPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.UUID;

public class AICompanionEntity extends TamableAnimal {
    // Data watchers
    public static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(AICompanionEntity.class, EntityDataSerializers.BYTE);
    public static final EntityDataAccessor<Integer> DATA_OWNER_ID = SynchedEntityData.defineId(AICompanionEntity.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Integer> DATA_COMMAND = SynchedEntityData.defineId(AICompanionEntity.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Integer> DATA_TARGET_BLOCK_X = SynchedEntityData.defineId(AICompanionEntity.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Integer> DATA_TARGET_BLOCK_Y = SynchedEntityData.defineId(AICompanionEntity.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Integer> DATA_TARGET_BLOCK_Z = SynchedEntityData.defineId(AICompanionEntity.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<String> DATA_CUSTOM_NAME = SynchedEntityData.defineId(AICompanionEntity.class, EntityDataSerializers.STRING);
    public static final EntityDataAccessor<Boolean> DATA_SITTING = SynchedEntityData.defineId(AICompanionEntity.class, EntityDataSerializers.BOOLEAN);

    // Flags
    private static final int FLAG_FOLLOWING = 1;
    private static final int FLAG_ATTACKING = 2;
    private static final int FLAG_FARMING = 4;
    private static final int FLAG_MINING = 8;
    private static final int FLAG_WAITING = 16;
    private static final int FLAG_EPIC_FIGHT = 32;
    private static final int FLAG_PUNCHY = 64;

    // Commands
    public enum Command {
        FOLLOW(0), STAY(1), ATTACK_TARGET(2), FARM(3), MINE(4), BUILD(5), DEPOSIT(6), PATROL(7), GUARD(8);

        private final int id;
        Command(int id) { this.id = id; }
        public int getId() { return id; }
        public static Command fromId(int id) {
            for (Command c : values()) if (c.id == id) return c;
            return FOLLOW;
        }
    }

    // State
    private final CompanionInventory inventory;
    private final CompanionBrain brain;
    private final Queue<Runnable> taskQueue = new ConcurrentLinkedQueue<>();
    private Command currentCommand = Command.FOLLOW;
    private LivingEntity attackTarget;
    private BlockPos targetBlockPos;
    private BlockPos homePos;
    private int commandCooldown = 0;
    private int epicFightCombo = 0;
    private boolean isEpicFightActive = false;
    private boolean isPunchyActive = false;

    public AICompanionEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        this.inventory = new CompanionInventory(CompanionConfig.COMMON.inventorySize.get());
        this.brain = new CompanionBrain(this);
        this.setMaxUpStep(1.0f);
    }

    public AICompanionEntity(PlayMessages.SpawnEntity spawnEntity, Level level) {
        this(ModEntities.AI_COMPANION.get(), level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_FLAGS, (byte) 0);
        this.entityData.define(DATA_OWNER_ID, -1);
        this.entityData.define(DATA_COMMAND, Command.FOLLOW.getId());
        this.entityData.define(DATA_TARGET_BLOCK_X, 0);
        this.entityData.define(DATA_TARGET_BLOCK_Y, 0);
        this.entityData.define(DATA_TARGET_BLOCK_Z, 0);
        this.entityData.define(DATA_CUSTOM_NAME, "");
        this.entityData.define(DATA_SITTING, false);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.put("Inventory", inventory.serializeNBT());
        compound.putInt("Command", currentCommand.getId());
        compound.putInt("HomeX", homePos != null ? homePos.getX() : 0);
        compound.putInt("HomeY", homePos != null ? homePos.getY() : 0);
        compound.putInt("HomeZ", homePos != null ? homePos.getZ() : 0);
        compound.putBoolean("EpicFightActive", isEpicFightActive);
        compound.putBoolean("PunchyActive", isPunchyActive);
        if (getCustomName() != null) {
            compound.putString("CustomName", getCustomName().getString());
        }
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        inventory.deserializeNBT(compound.getCompound("Inventory"));
        currentCommand = Command.fromId(compound.getInt("Command"));
        homePos = new BlockPos(compound.getInt("HomeX"), compound.getInt("HomeY"), compound.getInt("HomeZ"));
        isEpicFightActive = compound.getBoolean("EpicFightActive");
        isPunchyActive = compound.getBoolean("PunchyActive");
        if (compound.contains("CustomName")) {
            setCustomName(Component.literal(compound.getString("CustomName")));
        }
        updateFlags();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, CompanionConfig.COMMON.maxHealth.get())
                .add(Attributes.MOVEMENT_SPEED, 0.35)
                .add(Attributes.ATTACK_DAMAGE, CompanionConfig.COMMON.attackDamage.get())
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.ATTACK_KNOCKBACK, 0.5)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(2, new CompanionFollowOwnerGoal(this, 1.0, 10.0f, 2.0f));
        this.goalSelector.addGoal(3, new CompanionAttackGoal(this, 1.2, true));
        this.goalSelector.addGoal(4, new CompanionFarmGoal(this, 1.0));
        this.goalSelector.addGoal(5, new CompanionMineGoal(this, 1.0));
        this.goalSelector.addGoal(6, new CompanionBuildGoal(this, 1.0));
        this.goalSelector.addGoal(7, new CompanionDepositGoal(this, 1.0));
        this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0f));
        this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, true));
    }

    @Override
    public void tick() {
        super.tick();

        if (commandCooldown > 0) commandCooldown--;

        if (level().isClientSide()) {
            clientTick();
        } else {
            serverTick();
        }
    }

    private void clientTick() {
        // Client-side animations, particles, etc.
        if (isEpicFightActive && isAttacking()) {
            // Epic Fight animation handling would go here
        }
    }

    private void serverTick() {
        brain.tick();

        // Process queued tasks
        while (!taskQueue.isEmpty()) {
            Runnable task = taskQueue.poll();
            if (task != null) task.run();
        }

        // Check distance to owner
        Player owner = getOwner();
        if (owner != null && isFollowing() && !isWaiting()) {
            double distance = distanceTo(owner);
            if (distance > CompanionConfig.COMMON.maxFollowDistance.get()) {
                teleportToOwner(owner);
            }
        }

        // Epic Fight / Punchy compatibility checks
        checkModCompatibility();

        // Replicate player actions if owner is a ServerPlayer
        if (owner instanceof ServerPlayer serverPlayer) {
            replicatePlayerActions(serverPlayer);
        }

        // Sync data to clients periodically
        if (tickCount % 20 == 0) {
            syncToClients();
        }
    }

    private void checkModCompatibility() {
        // Check if Epic Fight is loaded and entity has capabilities
        isEpicFightActive = CompanionConfig.COMMON.useEpicFight.get() &&
                level().getServer() != null &&
                level().getServer().getModList().isLoaded("epicfight");

        // Check if Punchy is loaded
        isPunchyActive = CompanionConfig.COMMON.usePunchy.get() &&
                level().getServer() != null &&
                level().getServer().getModList().isLoaded("punchy");
    }

    public void setCommand(Command command, @Nullable Player sender) {
        if (commandCooldown > 0) return;
        this.currentCommand = command;
        this.entityData.set(DATA_COMMAND, command.getId());
        commandCooldown = 10; // 0.5 second cooldown

        // Clear previous target
        attackTarget = null;
        targetBlockPos = null;

        // Execute command immediately
        executeCommand(command, sender);
        updateFlags();
        syncToClients();
    }

    private void executeCommand(Command command, @Nullable Player sender) {
        switch (command) {
            case FOLLOW -> {
                setFollowing(true);
                setWaiting(false);
                if (sender != null) homePos = sender.blockPosition();
            }
            case STAY -> {
                setFollowing(false);
                setWaiting(true);
                homePos = blockPosition();
                navigation.stop();
            }
            case ATTACK_TARGET -> {
                if (sender != null) {
                    LivingEntity target = getTargetFromPlayer(sender);
                    if (target != null) {
                        setAttackTarget(target);
                    }
                }
            }
            case FARM -> {
                setFarming(true);
                findNearbyFarm();
            }
            case MINE -> {
                setMining(true);
                findNearbyOre();
            }
            case BUILD -> {
                // Build mode - would need blueprint system
            }
            case DEPOSIT -> {
                findAndDepositItems();
            }
            case PATROL -> {
                // Patrol around home position
            }
            case GUARD -> {
                setWaiting(true);
                homePos = blockPosition();
            }
        }
    }

    @Nullable
    private LivingEntity getTargetFromPlayer(Player player) {
        // Ray trace from player's look vector
        Vec3 viewVector = player.getViewVector(1.0f);
        Vec3 start = player.getEyePosition(1.0f);
        Vec3 end = start.add(viewVector.scale(20.0));

        var hitResult = level().clip(new net.minecraft.world.phys.BlockClipContext(
                start, end, net.minecraft.world.phys.BlockClipContext.Block.COLLIDER,
                net.minecraft.world.phys.BlockClipContext.Fluid.NONE, player));

        // Check for entities in path
        var entities = level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().expandTowards(viewVector.scale(20.0)).inflate(2.0),
                e -> e != this && e != player && e.isAlive());

        return entities.isEmpty() ? null : entities.get(0);
    }

    private void findNearbyFarm() {
        BlockPos pos = blockPosition();
        for (int x = -16; x <= 16; x++) {
            for (int z = -16; z <= 16; z++) {
                for (int y = -4; y <= 4; y++) {
                    BlockPos checkPos = pos.offset(x, y, z);
                    BlockState state = level().getBlockState(checkPos);
                    if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
                        targetBlockPos = checkPos;
                        entityData.set(DATA_TARGET_BLOCK_X, checkPos.getX());
                        entityData.set(DATA_TARGET_BLOCK_Y, checkPos.getY());
                        entityData.set(DATA_TARGET_BLOCK_Z, checkPos.getZ());
                        return;
                    }
                }
            }
        }
    }

    private void findNearbyOre() {
        BlockPos pos = blockPosition();
        for (int x = -16; x <= 16; x++) {
            for (int z = -16; z <= 16; z++) {
                for (int y = -16; y <= 16; y++) {
                    BlockPos checkPos = pos.offset(x, y, z);
                    BlockState state = level().getBlockState(checkPos);
                    if (state.is(BlockTags.MINEABLE_WITH_PICKAXE) && !state.is(Blocks.STONE) &&
                            !state.is(Blocks.COBBLESTONE) && !state.is(Blocks.DEEPSLATE)) {
                        targetBlockPos = checkPos;
                        entityData.set(DATA_TARGET_BLOCK_X, checkPos.getX());
                        entityData.set(DATA_TARGET_BLOCK_Y, checkPos.getY());
                        entityData.set(DATA_TARGET_BLOCK_Z, checkPos.getZ());
                        return;
                    }
                }
            }
        }
    }

    private void findAndDepositItems() {
        BlockPos pos = blockPosition();
        for (int x = -16; x <= 16; x++) {
            for (int z = -16; z <= 16; z++) {
                for (int y = -4; y <= 4; y++) {
                    BlockPos checkPos = pos.offset(x, y, z);
                    if (level().getBlockEntity(checkPos) instanceof net.minecraft.world.level.block.entity.ContainerBlockEntity) {
                        targetBlockPos = checkPos;
                        entityData.set(DATA_TARGET_BLOCK_X, checkPos.getX());
                        entityData.set(DATA_TARGET_BLOCK_Y, checkPos.getY());
                        entityData.set(DATA_TARGET_BLOCK_Z, checkPos.getZ());
                        return;
                    }
                }
            }
        }
    }

    public void setAttackTarget(LivingEntity target) {
        this.attackTarget = target;
        setAttacking(true);
        setFollowing(false);
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        boolean result = super.hurt(source, amount);
        if (result && source.getEntity() instanceof LivingEntity attacker) {
            // Retaliate if not following a command
            if (currentCommand == Command.FOLLOW || currentCommand == Command.STAY) {
                setAttackTarget(attacker);
            }
        }
        return result;
    }

    @Override
    public @NotNull InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (stack.is(ModItems.COMPANION_COMMAND_TOOL.get())) {
            if (!level().isClientSide()) {
                openCommandGui((ServerPlayer) player);
            }
            return InteractionResult.SUCCESS;
        }

        if (stack.is(Items.NAME_TAG)) {
            return super.mobInteract(player, hand);
        }

        // Right-click with empty hand to cycle commands
        if (stack.isEmpty() && player.isSecondaryUseActive()) {
            if (!level().isClientSide()) {
                cycleCommand();
            }
            return InteractionResult.SUCCESS;
        }

        // Feed to heal
        if (stack.is(ItemTags.FOOD) && getHealth() < getMaxHealth()) {
            if (!level().isClientSide()) {
                heal(stack.getFoodProperties(new net.minecraft.world.entity.LivingEntity()).getNutrition());
                stack.shrink(1);
                playSound(SoundEvents.PLAYER_BURP, 0.5f, 1.0f);
            }
            return InteractionResult.SUCCESS;
        }

        // Open inventory with sneak + right-click
        if (player.isShiftKeyDown() && stack.isEmpty()) {
            if (!level().isClientSide()) {
                openInventory((ServerPlayer) player);
            }
            return InteractionResult.SUCCESS;
        }

        return super.mobInteract(player, hand);
    }

    private void cycleCommand() {
        Command[] commands = Command.values();
        int nextIndex = (currentCommand.getId() + 1) % commands.length;
        setCommand(commands[nextIndex], getOwner());
        playSound(SoundEvents.UI_BUTTON_CLICK, 0.5f, 1.0f);
    }

    private void openCommandGui(ServerPlayer player) {
        // Send packet to open GUI
        PacketHandler.sendToPlayer(new CompanionSyncPacket(this), player);
    }

    private void openInventory(ServerPlayer player) {
        player.openMenu(new net.minecraft.world.inventory.SimpleContainerMenuProvider(
                (id, inventory, p) -> new net.minecraft.world.inventory.Container(id, inventory, inventory.getItems()),
                getDisplayName()));
    }

    public void addTask(Runnable task) {
        taskQueue.offer(task);
    }

    // Flag getters/setters
    public boolean isFollowing() { return (entityData.get(DATA_FLAGS) & FLAG_FOLLOWING) != 0; }
    public void setFollowing(boolean value) { setFlag(FLAG_FOLLOWING, value); }

    public boolean isAttacking() { return (entityData.get(DATA_FLAGS) & FLAG_ATTACKING) != 0; }
    public void setAttacking(boolean value) { setFlag(FLAG_ATTACKING, value); }

    public boolean isFarming() { return (entityData.get(DATA_FLAGS) & FLAG_FARMING) != 0; }
    public void setFarming(boolean value) { setFlag(FLAG_FARMING, value); }

    public boolean isMining() { return (entityData.get(DATA_FLAGS) & FLAG_MINING) != 0; }
    public void setMining(boolean value) { setFlag(FLAG_MINING, value); }

    public boolean isWaiting() { return (entityData.get(DATA_FLAGS) & FLAG_WAITING) != 0; }
    public void setWaiting(boolean value) { setFlag(FLAG_WAITING, value); }

    private void setFlag(int flag, boolean value) {
        byte flags = entityData.get(DATA_FLAGS);
        if (value) flags |= flag; else flags &= ~flag;
        entityData.set(DATA_FLAGS, flags);
    }

    private void updateFlags() {
        byte flags = 0;
        if (isFollowing()) flags |= FLAG_FOLLOWING;
        if (isAttacking()) flags |= FLAG_ATTACKING;
        if (isFarming()) flags |= FLAG_FARMING;
        if (isMining()) flags |= FLAG_MINING;
        if (isWaiting()) flags |= FLAG_WAITING;
        if (isEpicFightActive) flags |= FLAG_EPIC_FIGHT;
        if (isPunchyActive) flags |= FLAG_PUNCHY;
        entityData.set(DATA_FLAGS, flags);
    }

    public void syncToClients() {
        if (level() instanceof ServerLevel serverLevel) {
            PacketHandler.sendToTracking(new CompanionSyncPacket(this), this);
        }
    }

    public void teleportToOwner(LivingEntity owner) {
        if (owner.level() != level()) return;
        Vec3 pos = LandRandomPos.getPos(this, 8, 4, owner.position());
        if (pos != null) {
            this.moveTo(pos.x, pos.y, pos.z, getYRot(), getXRot());
        }
    }

    /**
     * Replicate player's combat actions in real-time
     * This enables "any move player does, bot does"
     */
    private void replicatePlayerActions(ServerPlayer owner) {
        // Only replicate if in combat or following
        if (!(isAttacking() || isFollowing())) return;

        // Replicate Epic Fight state
        if (EpicFightCompat.isAvailable() && EpicFightCompat.hasCapabilities(owner)) {
            // Copy attack target
            LivingEntity efTarget = EpicFightCompat.getAttackTarget(owner);
            if (efTarget != null && efTarget.isAlive() && efTarget != this.attackTarget) {
                this.setAttackTarget(efTarget);
                EpicFightCompat.setAttackTarget(this, efTarget);
            }

            // Copy combo
            int combo = EpicFightCompat.getCombo(owner);
            if (combo != this.epicFightCombo) {
                this.epicFightCombo = combo;
                EpicFightCompat.setCombo(this, combo);
            }

            // Copy current animation
            String anim = EpicFightCompat.getCurrentAnimation(owner);
            if (anim != null && !anim.isEmpty()) {
                EpicFightCompat.playAnimation(this, anim, true);
            }
        }

        // Replicate Punchy state
        if (PunchyCompat.isAvailable() && PunchyCompat.hasCapabilities(owner)) {
            // Copy combo
            int combo = PunchyCompat.getCombo(owner);
            if (combo != this.epicFightCombo) { // Reuse same field for Punchy combo
                this.epicFightCombo = combo;
                PunchyCompat.setCombo(this, combo);
            }

            // Copy current move
            Object move = PunchyCompat.getCurrentMove(owner);
            if (move != null) {
                PunchyCompat.executeMove(this, move);
            }
        }
    }

    /**
     * Called when entity is tamed by a player
     */
    @Override
    public void setOwner(@Nullable LivingEntity owner) {
        super.setOwner(owner);
        if (owner instanceof ServerPlayer serverPlayer) {
            PlayerActionReplicator.registerCompanion(serverPlayer, this);
            this.entityData.set(DATA_OWNER_ID, owner.getId());
        }
    }

    /**
     * Called when entity is removed from world
     */
    @Override
    public void remove(@NotNull RemovalReason reason) {
        if (getOwner() instanceof ServerPlayer serverPlayer) {
            PlayerActionReplicator.unregisterCompanion(serverPlayer, this);
        }
        super.remove(reason);
    }

    @Override
    public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.VILLAGER_AMBIENT;
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(@NotNull DamageSource source) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    // Inventory capability
    private final LazyOptional<IItemHandler> inventoryHandler = LazyOptional.of(() -> inventory);

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull net.minecraftforge.common.capabilities.Capability<T> cap, @Nullable net.minecraft.core.Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return inventoryHandler.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        inventoryHandler.invalidate();
    }

    // Getters
    public CompanionInventory getCompanionInventory() { return inventory; }
    public CompanionBrain getBrain() { return brain; }
    public Command getCurrentCommand() { return currentCommand; }
    public LivingEntity getAttackTargetEntity() { return attackTarget; }
    public BlockPos getTargetBlockPos() { return targetBlockPos; }
    public void setTargetBlockPos(BlockPos pos) { this.targetBlockPos = pos; }
    public BlockPos getHomePos() { return homePos; }
    public boolean isEpicFightActive() { return isEpicFightActive; }
    public boolean isPunchyActive() { return isPunchyActive; }
    public int getEpicFightCombo() { return epicFightCombo; }
    public void setEpicFightCombo(int combo) { this.epicFightCombo = combo; }

    // Data accessor getters for packets
    public byte getDataFlags() { return entityData.get(DATA_FLAGS); }
    public int getDataCommand() { return entityData.get(DATA_COMMAND); }
    public int getDataTargetBlockX() { return entityData.get(DATA_TARGET_BLOCK_X); }
    public int getDataTargetBlockY() { return entityData.get(DATA_TARGET_BLOCK_Y); }
    public int getDataTargetBlockZ() { return entityData.get(DATA_TARGET_BLOCK_Z); }
    public String getDataCustomName() { return entityData.get(DATA_CUSTOM_NAME); }
    public boolean getDataSitting() { return entityData.get(DATA_SITTING); }

    @Override
    public boolean canBeLeashed(@NotNull Player player) {
        return false;
    }

    @Override
    public boolean isFood(@NotNull ItemStack stack) {
        return stack.is(ItemTags.FOOD);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty,
                                         @NotNull MobSpawnType spawn, @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        // Initialize with random equipment
        if (random.nextFloat() < 0.3f) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        }
        if (random.nextFloat() < 0.2f) {
            setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        }
        return super.finalizeSpawn(level, difficulty, spawn, data, tag);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(@NotNull ServerLevel level, @NotNull AgeableMob otherParent) {
        return ModEntities.AI_COMPANION.get().create(level);
    }
}