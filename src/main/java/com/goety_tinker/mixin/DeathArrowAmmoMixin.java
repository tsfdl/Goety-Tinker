package com.goety_tinker.mixin;

import com.goety_tinker.tinkering.AmmoRecovery;
import com.Polarice3.Goety.common.entities.projectiles.DeathArrow;
import com.goety_tinker.tinkering.DeathArrowAmmo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.entity.ReusableProjectile;
import slimeknights.tconstruct.library.modifiers.hook.build.ConditionalStatModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ProjectileShootModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ScheduledProjectileTaskModifierHook;
import slimeknights.tconstruct.library.tools.IndestructibleItemEntity;
import slimeknights.tconstruct.library.tools.capability.EntityModifierCapability;
import slimeknights.tconstruct.library.tools.capability.PersistentDataCapability;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.library.tools.item.ModifiableArrowItem;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.library.utils.Schedule;

// Arrow factories and entity persistence have no shared material-ammo hook. Preserve the original projectile.
@Mixin(
   value = {DeathArrow.class},
   remap = false
)
public abstract class DeathArrowAmmoMixin extends Arrow implements DeathArrowAmmo, ReusableProjectile, AmmoRecovery.Linked {
   public void goety_tinker$allowRecovery(boolean paid) {
      if (this.goety_tinker$ammoTool == null) return;
      this.goety_tinker$reclaim = paid && ModifierUtil.checkVolatileFlag(this.goety_tinker$ammo, IndestructibleItemEntity.INDESTRUCTIBLE_ENTITY);
      this.pickup = this.goety_tinker$reclaim ? Pickup.ALLOWED : Pickup.DISALLOWED;
   }
   @Unique
   private static final String GOETY_TINKER_AMMO = "goety_tinker:arrow_ammo";
   @Unique
   private static final String GOETY_TINKER_SPECTRAL = "goety_tinker:spectral";
   @Unique
   private static final EntityDataAccessor<Float> GOETY_TINKER_WATER_INERTIA = SynchedEntityData.defineId(DeathArrow.class, EntityDataSerializers.FLOAT);
   @Unique
   private static final EntityDataAccessor<Boolean> GOETY_TINKER_AMMO_GRAVITY = SynchedEntityData.defineId(DeathArrow.class, EntityDataSerializers.BOOLEAN);
   @Unique
   private ItemStack goety_tinker$ammo = ItemStack.EMPTY;
   @Unique
   private IToolStackView goety_tinker$ammoTool;
   @Unique
   private Schedule goety_tinker$tasks = Schedule.EMPTY;
   @Unique
   private boolean goety_tinker$reclaim;
   @Unique
   private boolean goety_tinker$hitDiscarded;
   @Unique
   private boolean goety_tinker$dealtDamage;
   @Unique
   private boolean goety_tinker$spectral;

   protected DeathArrowAmmoMixin(EntityType<? extends Arrow> type, Level level) {
      super(type, level);
   }

   public void goety_tinker$defineAmmoData() {
      this.getEntityData().define(GOETY_TINKER_WATER_INERTIA, Float.NaN);
      this.getEntityData().define(GOETY_TINKER_AMMO_GRAVITY, false);
   }

   public void goety_tinker$bindAmmo(ItemStack ammo, LivingEntity shooter) {
      this.goety_tinker$setAmmo(ammo.copyWithCount(1), shooter instanceof Player);
      if (!(shooter instanceof Player)) this.pickup = Pickup.DISALLOWED;

      EntityModifierCapability.getCapability(this).addModifiers(this.goety_tinker$ammoTool.getModifiers());
      this.setBaseDamage((double)ConditionalStatModifierHook.getModifiedStat(this.goety_tinker$ammoTool, shooter, ToolStats.PROJECTILE_DAMAGE));
      this.getEntityData().set(GOETY_TINKER_WATER_INERTIA, ConditionalStatModifierHook.getModifiedStat(this.goety_tinker$ammoTool, shooter, ToolStats.WATER_INERTIA));
   }

   @Unique
   private void goety_tinker$setAmmo(ItemStack ammo, boolean allowReclaim) {
      this.goety_tinker$ammo = ammo;
      this.goety_tinker$ammoTool = ammo.isEmpty() ? null : ToolStack.from(ammo);
      this.goety_tinker$reclaim = allowReclaim && !ammo.isEmpty() && ModifierUtil.checkVolatileFlag(ammo, IndestructibleItemEntity.INDESTRUCTIBLE_ENTITY);
   }

   public void goety_tinker$markSpectral() {
      this.goety_tinker$spectral = true;
   }

   @Inject(
      method = {"doPostHurtEffects(Lnet/minecraft/world/entity/LivingEntity;)V", "m_7761_(Lnet/minecraft/world/entity/LivingEntity;)V"},
      at = {@At("TAIL")},
      require = 1,
      allow = 1
   )
   private void goety_tinker$applySpectralEffect(LivingEntity target, CallbackInfo ci) {
      if (this.goety_tinker$spectral) {
         target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0), this.getEffectSource());
      }

   }

   public float goety_tinker$launchVelocity(float original) {
      return this.goety_tinker$ammoTool == null ? original : original * ConditionalStatModifierHook.getModifiedStat(this.goety_tinker$ammoTool, ModifierUtil.asLiving(this.getOwner()), ToolStats.VELOCITY);
   }

   public float goety_tinker$launchInaccuracy(float original) {
      return this.goety_tinker$ammoTool == null ? original : original * ModifierUtil.getInaccuracy(this.goety_tinker$ammoTool, ModifierUtil.asLiving(this.getOwner()));
   }

   public void goety_tinker$afterLaunch() {
      IToolStackView tool = this.goety_tinker$ammoTool;
      if (tool != null) {
         LivingEntity shooter = ModifierUtil.asLiving(this.getOwner());
         ModDataNBT data = PersistentDataCapability.getOrWarn(this);

         for(ModifierEntry modifier : tool.getModifiers()) {
            ((ProjectileShootModifierHook)modifier.getHook(ModifierHooks.PROJECTILE_SHOT)).onProjectileShoot(tool, modifier, shooter, this.goety_tinker$ammo, this, this, data, true);
         }

         this.goety_tinker$tasks = ScheduledProjectileTaskModifierHook.createSchedule(tool, this.goety_tinker$ammo, this, this, data);
         if (this.isNoGravity()) {
            this.getEntityData().set(GOETY_TINKER_AMMO_GRAVITY, true);
         }

      }
   }

   @ModifyArg(
      method = {"tick()V"},
      at = @At(
   value = "INVOKE",
   target = "Lcom/Polarice3/Goety/common/entities/projectiles/DeathArrow;setNoGravity(Z)V"
),
      index = 0,
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$ammoGravity",
      min = 1,
      max = 1
   )
   private boolean goety_tinker$keepAmmoGravityDev(boolean nativeValue) {
      return this.goety_tinker$keepAmmoGravity(nativeValue);
   }

   @ModifyArg(
      method = {"m_8119_()V"},
      at = @At(
   value = "INVOKE",
   target = "Lcom/Polarice3/Goety/common/entities/projectiles/DeathArrow;m_20242_(Z)V"
),
      index = 0,
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$ammoGravity",
      min = 1,
      max = 1
   )
   private boolean goety_tinker$keepAmmoGravitySrg(boolean nativeValue) {
      return this.goety_tinker$keepAmmoGravity(nativeValue);
   }

   @Unique
   private boolean goety_tinker$keepAmmoGravity(boolean nativeValue) {
      return this.getEntityData().get(GOETY_TINKER_AMMO_GRAVITY) ? this.isNoGravity() : nativeValue;
   }

   @Inject(
      method = {"tick()V", "m_8119_()V"},
      at = {@At("TAIL")},
      require = 1,
      allow = 1
   )
   private void goety_tinker$runAmmoTasks(CallbackInfo ci) {
      if (this.goety_tinker$ammoTool != null && !this.goety_tinker$tasks.isEmpty()) {
         ScheduledProjectileTaskModifierHook.checkSchedule(this.goety_tinker$ammoTool, this.goety_tinker$ammo, this, this, this.goety_tinker$tasks);
      }

   }

   public float goety_tinker$waterInertia(float original) {
      float inertia = this.getEntityData().get(GOETY_TINKER_WATER_INERTIA);
      return Float.isNaN(inertia) ? original : inertia;
   }

   public boolean goety_tinker$hasAmmo() {
      return this.goety_tinker$ammoTool != null;
   }

   public ItemStack goety_tinker$pickupItem(ItemStack original) {
      if (this.goety_tinker$spectral) {
         return new ItemStack(Items.SPECTRAL_ARROW);
      } else {
         return this.goety_tinker$ammoTool == null ? original : this.goety_tinker$ammo.copy();
      }
   }

   public boolean isReusable() {
      return this.goety_tinker$reclaim;
   }

   public boolean goety_tinker$hasReclaimed() {
      return this.goety_tinker$dealtDamage;
   }

   public boolean goety_tinker$captureImpactDiscard() {
      if (this.goety_tinker$reclaim && this.getDeltaMovement().lengthSqr() >= 1.0E-7D) {
         this.goety_tinker$hitDiscarded = true;
         return true;
      } else {
         return false;
      }
   }

   @Inject(
      method = {"onHitEntity(Lnet/minecraft/world/phys/EntityHitResult;)V", "m_5790_(Lnet/minecraft/world/phys/EntityHitResult;)V"},
      at = {@At("TAIL")},
      require = 1,
      allow = 1
   )
   private void goety_tinker$finishReclaimHit(EntityHitResult hit, CallbackInfo ci) {
      if (this.goety_tinker$hitDiscarded) {
         this.goety_tinker$hitDiscarded = false;
         this.goety_tinker$dealtDamage = true;
         this.setDeltaMovement(this.getDeltaMovement().multiply(-0.01D, -0.1D, -0.01D));
      }

   }

   public void goety_tinker$writeAmmoData(CompoundTag tag) {
      if (this.goety_tinker$spectral) {
         tag.putBoolean("goety_tinker:spectral", true);
      }

      if (this.goety_tinker$ammoTool != null) {
         CompoundTag ammoTag = new CompoundTag();
         ammoTag.put("stack", this.goety_tinker$ammo.save(new CompoundTag()));
         ammoTag.putFloat("water_inertia", this.getEntityData().get(GOETY_TINKER_WATER_INERTIA));
         ammoTag.putBoolean("ammo_gravity", this.getEntityData().get(GOETY_TINKER_AMMO_GRAVITY));
         ammoTag.putBoolean("dealt_damage", this.goety_tinker$dealtDamage);
         ammoTag.putBoolean("player_reclaim", this.goety_tinker$reclaim);
         if (!this.goety_tinker$tasks.isEmpty()) {
            ListTag tasks = this.goety_tinker$tasks.serialize();

            for(int i = 0; i < tasks.size(); ++i) {
               CompoundTag task = tasks.getCompound(i);
               task.putInt("time", Math.max(0, task.getInt("time") - this.tickCount));
            }

            ammoTag.put("tasks", tasks);
         }

         tag.put("goety_tinker:arrow_ammo", ammoTag);
      }
   }

   public void goety_tinker$clearAmmoData() {
      this.goety_tinker$setAmmo(ItemStack.EMPTY, false);
      this.goety_tinker$tasks = Schedule.EMPTY;
      this.goety_tinker$hitDiscarded = false;
      this.goety_tinker$dealtDamage = false;
      this.goety_tinker$spectral = false;
      this.getEntityData().set(GOETY_TINKER_WATER_INERTIA, Float.NaN);
      this.getEntityData().set(GOETY_TINKER_AMMO_GRAVITY, false);
   }

   public void goety_tinker$readAmmoData(CompoundTag tag) {
      this.goety_tinker$spectral = tag.getBoolean("goety_tinker:spectral");
      CompoundTag ammoTag = tag.getCompound("goety_tinker:arrow_ammo");
      ItemStack ammo = ItemStack.of(ammoTag.getCompound("stack"));
      if (!ammo.isEmpty() && ammo.getItem() instanceof ModifiableArrowItem) {
         this.goety_tinker$setAmmo(ammo, ammoTag.contains("player_reclaim") ? ammoTag.getBoolean("player_reclaim") : this.pickup == Pickup.ALLOWED);
         this.goety_tinker$dealtDamage = ammoTag.getBoolean("dealt_damage");
         if (ammoTag.contains("water_inertia", 99)) {
            this.getEntityData().set(GOETY_TINKER_WATER_INERTIA, ammoTag.getFloat("water_inertia"));
         }

         this.getEntityData().set(GOETY_TINKER_AMMO_GRAVITY, ammoTag.getBoolean("ammo_gravity"));
         ListTag tasks = ammoTag.getList("tasks", 10);
         if (this.tickCount != 0 && !tasks.isEmpty()) {
            tasks = tasks.copy();

            for(int i = 0; i < tasks.size(); ++i) {
               CompoundTag task = tasks.getCompound(i);
               long dueTick = (long)this.tickCount + (long)Math.max(0, task.getInt("time"));
               task.putInt("time", (int)Math.min(2147483647L, dueTick));
            }
         }

         this.goety_tinker$tasks = Schedule.deserialize(tasks);
      }
   }
}
