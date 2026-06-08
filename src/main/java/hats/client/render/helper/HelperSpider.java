package hats.client.render.helper;

import hats.api.RenderOnEntityHelper;
import hats.common.Hats;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySpider;

public class HelperSpider extends RenderOnEntityHelper {
   public Class helperForClass() {
      return EntitySpider.class;
   }

   public boolean canWearHat(EntityLivingBase living) {
      return Hats.config.getInt("hatSpider") == 1;
   }

   public float getRotatePointVert(EntityLivingBase ent) {
      return 0.578125F;
   }

   public float getRotatePointHori(EntityLivingBase ent) {
      return 0.1875F;
   }

   public float getOffsetPointVert(EntityLivingBase ent) {
      return 0.2375F;
   }

   public float getOffsetPointHori(EntityLivingBase ent) {
      return 0.25F;
   }
}
