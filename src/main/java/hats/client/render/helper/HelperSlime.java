package hats.client.render.helper;

import hats.api.RenderOnEntityHelper;
import hats.common.Hats;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySlime;

public class HelperSlime extends RenderOnEntityHelper {
   public Class helperForClass() {
      return EntitySlime.class;
   }

   public boolean canWearHat(EntityLivingBase living) {
      return Hats.config.getInt("hatSlime") == 1;
   }

   public float getPrevRotationYaw(EntityLivingBase living) {
      return living.prevRenderYawOffset;
   }

   public float getRotationYaw(EntityLivingBase living) {
      return living.renderYawOffset;
   }

   public float getPrevRotationPitch(EntityLivingBase living) {
      return 0.0F;
   }

   public float getRotationPitch(EntityLivingBase living) {
      return 0.0F;
   }

   public float getRotatePointVert(EntityLivingBase ent) {
      return 0.5078125F;
   }
}
