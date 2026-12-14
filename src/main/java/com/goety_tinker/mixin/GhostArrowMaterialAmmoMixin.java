package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.projectiles.GhostArrow;
import com.goety_tinker.compat.GhostArrowMaterialAmmo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.build.ConditionalStatModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ProjectileShootModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ScheduledProjectileTaskModifierHook;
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
@Mixin({GhostArrow.class})
public abstract class GhostArrowMaterialAmmoMixin extends Arrow implements GhostArrowMaterialAmmo {
   @Unique
   private static final String GOETY_TINKER_GHOST_AMMO = "goety_tinker:ghost_ammo";
   @Unique
   private static final EntityDataAccessor<Float> GOETY_TINKER_GHOST_WATER_INERTIA = SynchedEntityData.defineId(GhostArrow.class, EntityDataSerializers.FLOAT);
   @Unique
   private ItemStack goety_tinker$ghostAmmo = ItemStack.EMPTY;
   @Unique
   private IToolStackView goety_tinker$ghostAmmoTool;
   @Unique
   private Schedule goety_tinker$ghostTasks = Schedule.EMPTY;
   @Unique
   private boolean goety_tinker$stackingLaunchEffects;

   protected GhostArrowMaterialAmmoMixin(EntityType<? extends Arrow> type, Level level) {
      super(type, level);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.getEntityData().define(GOETY_TINKER_GHOST_WATER_INERTIA, Float.NaN);
   }

   public void goety_tinker$bindMaterialAmmo(ItemStack ammoSnapshot, LivingEntity shooter) {
      this.goety_tinker$ghostAmmo = ammoSnapshot;
      IToolStackView tool = ToolStack.from(ammoSnapshot);
      this.goety_tinker$ghostAmmoTool = tool;
      EntityModifierCapability.getCapability(this).addModifiers(tool.getModifiers());
      this.setBaseDamage(this.getBaseDamage() - 2.0D + (double)ConditionalStatModifierHook.getModifiedStat(tool, shooter, ToolStats.PROJECTILE_DAMAGE));
      this.getEntityData().set(GOETY_TINKER_GHOST_WATER_INERTIA, ConditionalStatModifierHook.getModifiedStat(tool, shooter, ToolStats.WATER_INERTIA));
   }

   public float goety_tinker$materialVelocity(LivingEntity shooter) {
      return ConditionalStatModifierHook.getModifiedStat(this.goety_tinker$ghostAmmoTool, shooter, ToolStats.VELOCITY);
   }

   public float goety_tinker$materialInaccuracy(LivingEntity shooter) {
      return ModifierUtil.getInaccuracy(this.goety_tinker$ghostAmmoTool, shooter);
   }

   public void goety_tinker$launchMaterialAmmo(LivingEntity shooter, Runnable launchWeapon) {
      IToolStackView tool = this.goety_tinker$ghostAmmoTool;
      ModDataNBT data = PersistentDataCapability.getOrWarn(this);
      AbstractArrow.Pickup nativePickup = this.pickup;
      boolean previous = this.goety_tinker$stackingLaunchEffects;
      this.goety_tinker$stackingLaunchEffects = true;

      try {
         for(ModifierEntry modifier : tool.getModifiers()) {
            ((ProjectileShootModifierHook)modifier.getHook(ModifierHooks.PROJECTILE_SHOT)).onProjectileShoot(tool, modifier, shooter, this.goety_tinker$ghostAmmo, this, this, data, true);
         }

         this.goety_tinker$ghostTasks = ScheduledProjectileTaskModifierHook.createSchedule(tool, this.goety_tinker$ghostAmmo, this, this, data);
         launchWeapon.run();
      } finally {
         this.goety_tinker$stackingLaunchEffects = previous;
         this.pickup = nativePickup;
      }

   }

   public void setPierceLevel(byte level) {
      super.setPierceLevel(this.goety_tinker$stackingLaunchEffects ? (byte)(this.getPierceLevel() + level) : level);
   }

   public void setKnockback(int knockback) {
      super.setKnockback(this.goety_tinker$stackingLaunchEffects ? this.getKnockback() + knockback : knockback);
   }

   protected float getWaterInertia() {
      float inertia = this.getEntityData().get(GOETY_TINKER_GHOST_WATER_INERTIA);
      return Float.isNaN(inertia) ? super.getWaterInertia() : inertia;
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide && !this.isRemoved() && this.goety_tinker$ghostAmmoTool != null && !this.goety_tinker$ghostTasks.isEmpty()) {
         ScheduledProjectileTaskModifierHook.checkSchedule(this.goety_tinker$ghostAmmoTool, this.goety_tinker$ghostAmmo, this, this, this.goety_tinker$ghostTasks);
      }

   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      if (this.goety_tinker$ghostAmmoTool != null) {
         CompoundTag data = new CompoundTag();
         data.put("stack", this.goety_tinker$ghostAmmo.save(new CompoundTag()));
         data.putFloat("water_inertia", this.getEntityData().get(GOETY_TINKER_GHOST_WATER_INERTIA));
         data.putInt("knockback", this.getKnockback());
         if (!this.goety_tinker$ghostTasks.isEmpty()) {
            ListTag tasks = this.goety_tinker$ghostTasks.serialize();

            for(int i = 0; i < tasks.size(); ++i) {
               CompoundTag task = tasks.getCompound(i);
               task.putInt("time", Math.max(0, task.getInt("time") - this.tickCount));
            }

            data.put("tasks", tasks);
         }

         tag.put("goety_tinker:ghost_ammo", data);
      }
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      CompoundTag data = tag.getCompound("goety_tinker:ghost_ammo");
      ItemStack stack = ItemStack.of(data.getCompound("stack"));
      boolean hadAmmo = this.goety_tinker$ghostAmmoTool != null;
      this.goety_tinker$ghostAmmo = ItemStack.EMPTY;
      this.goety_tinker$ghostAmmoTool = null;
      this.goety_tinker$ghostTasks = Schedule.EMPTY;
      this.getEntityData().set(GOETY_TINKER_GHOST_WATER_INERTIA, Float.NaN);
      if (!stack.isEmpty() && stack.getItem().getClass() == ModifiableArrowItem.class) {
         this.goety_tinker$ghostAmmo = stack;
         this.goety_tinker$ghostAmmoTool = ToolStack.from(stack);
         if (data.contains("water_inertia", 99)) {
            this.getEntityData().set(GOETY_TINKER_GHOST_WATER_INERTIA, data.getFloat("water_inertia"));
         }

         this.setKnockback(data.getInt("knockback"));
         ListTag tasks = data.getList("tasks", 10).copy();

         for(int i = 0; i < tasks.size(); ++i) {
            CompoundTag task = tasks.getCompound(i);
            long due = (long)this.tickCount + (long)Math.max(0, task.getInt("time"));
            task.putInt("time", (int)Math.min(2147483647L, due));
         }

         this.goety_tinker$ghostTasks = Schedule.deserialize(tasks);
      } else {
         if (hadAmmo) {
            this.setKnockback(0);
         }

      }
   }
}
