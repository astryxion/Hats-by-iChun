package hats.client.render.helper;

import hats.api.RenderOnEntityHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySilverfish;

public class HelperSilverfish extends RenderOnEntityHelper {
   public Class helperForClass() {
      return EntitySilverfish.class;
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
}
