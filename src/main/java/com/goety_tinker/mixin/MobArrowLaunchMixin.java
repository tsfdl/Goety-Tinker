package com.goety_tinker.mixin;

import com.goety_tinker.tinkering.MobLongbow;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;

// Only the projectile returned by the shared factory is pending. Dedicated paths consume it first.
@Mixin(AbstractArrow.class)
abstract class MobArrowLaunchMixin {
    @WrapMethod(method="shoot",require=1)
    private void goety_tinker$launch(double x,double y,double z,float speed,float accuracy,Operation<Void> original) {
        AbstractArrow arrow = (AbstractArrow)(Object)this;
        var shot = com.goety_tinker.compat.ServantCrossbow.current();
        if (shot != null && shot.projectile() == arrow) {
            original.call(x,y,z,shot.velocity(),shot.accuracy());
            return;
        }
        if (MobLongbow.isPending(arrow) && arrow.getOwner() instanceof LivingEntity owner) {
            MobLongbow.shoot(owner,arrow,x,y,z,speed,accuracy,(a,dx,dy,dz,v,i) -> original.call(dx,dy,dz,v,i));
        } else original.call(x,y,z,speed,accuracy);
    }
}
