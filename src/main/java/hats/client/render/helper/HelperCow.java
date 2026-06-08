package hats.client.render.helper;

import hats.api.RenderOnEntityHelper;
import hats.common.Hats;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityCow;

public class HelperCow extends RenderOnEntityHelper {
   public Class helperForClass() {
      return EntityCow.class;
   }

   public boolean canWearHat(EntityLivingBase living) {
      return Hats.config.getInt("hatCow") == 1;
   }

   public float getRotatePointVert(EntityLivingBase ent) {
      return 1.2625F;
   }

   public float getRotatePointHori(EntityLivingBase ent) {
      return 0.5F;
   }

   public float getOffsetPointVert(EntityLivingBase ent) {
      return 0.21875F;
   }

   public float getOffsetPointHori(EntityLivingBase ent) {
      return 0.125F;
   }
}
