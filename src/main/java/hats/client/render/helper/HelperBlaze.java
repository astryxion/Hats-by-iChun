package hats.client.render.helper;

import hats.api.RenderOnEntityHelper;
import hats.common.Hats;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityBlaze;

public class HelperBlaze extends RenderOnEntityHelper {
   public Class helperForClass() {
      return EntityBlaze.class;
   }

   public boolean canWearHat(EntityLivingBase living) {
      return Hats.config.getInt("hatBlaze") == 1;
   }

   public float getRotatePointVert(EntityLivingBase ent) {
      return 1.5F;
   }

   public float getOffsetPointVert(EntityLivingBase ent) {
      return 0.25F;
   }
}
