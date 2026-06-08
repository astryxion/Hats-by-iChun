package hats.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import hats.client.core.ClientProxy;
import hats.client.core.HatInfoClient;
import hats.common.Hats;
import hats.common.core.CommonProxy;
import hats.common.core.HatHandler;
import ichun.common.core.techne.model.ModelTechne2;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import org.lwjgl.opengl.GL11;

@SideOnly(Side.CLIENT)
public class HatRendererHelper {
   public static void renderHat(HatInfoClient info, float alpha, float hatScale, float mobRenderScaleX, float mobRenderScaleY, float mobRenderScaleZ, float renderYawOffset, float rotationYaw, float rotationPitch, float rotationRoll, float rotatePointVert, float rotatePointHori, float rotatePointSide, float offsetVert, float offsetHori, float offsetSide, boolean isPlayer, boolean bindTexture, float renderTick) {
      if (info != null) {
         ModelTechne2 model = (ModelTechne2)ClientProxy.models.get(info.hatName);
         if (model != null) {
            CommonProxy var10000 = Hats.proxy;
            if (CommonProxy.tickHandlerClient.currentHatRenders >= Hats.config.getInt("maxHatRenders") && !isPlayer) {
               return;
            }

            GL11.glAlphaFunc(516, 0.001F);
            GL11.glPushMatrix();
            GL11.glEnable(3042);
            GL11.glBlendFunc(770, 771);
            GL11.glScalef(1.001F, 1.001F, 1.001F);
            GL11.glScalef(mobRenderScaleX, mobRenderScaleY, mobRenderScaleZ);
            GL11.glRotatef(renderYawOffset, 0.0F, -1.0F, 0.0F);
            GL11.glTranslatef(-rotatePointSide, 0.0F, rotatePointHori);
            GL11.glRotatef(renderYawOffset, 0.0F, 1.0F, 0.0F);
            GL11.glTranslatef(0.0F, rotatePointVert, 0.0F);
            GL11.glRotatef(180.0F, 0.0F, 1.0F, 0.0F);
            GL11.glRotatef(rotationYaw, 0.0F, -1.0F, 0.0F);
            GL11.glRotatef(rotationPitch, -1.0F, 0.0F, 0.0F);
            GL11.glRotatef(rotationRoll, 0.0F, 0.0F, 1.0F);
            GL11.glTranslatef(0.0F, 1.0F, 0.0F);
            GL11.glTranslatef(offsetSide, offsetVert, -offsetHori);
            GL11.glTranslatef(0.0F, -1.0F, 0.0F);
            GL11.glScalef(hatScale, hatScale, hatScale);
            GL11.glTranslatef(0.0F, 1.0F, 0.0F);
            if (bindTexture) {
               if (info.recolour > 0) {
                  float diffR = (float)(info.colourR - info.prevColourR);
                  float diffG = (float)(info.colourG - info.prevColourG);
                  float diffB = (float)(info.colourB - info.prevColourB);
                  float diffA = (float)(info.alpha - info.prevAlpha);
                  diffR *= ((float)info.recolour - renderTick) / 20.0F;
                  diffG *= ((float)info.recolour - renderTick) / 20.0F;
                  diffB *= ((float)info.recolour - renderTick) / 20.0F;
                  diffA *= ((float)info.recolour - renderTick) / 20.0F;
                  GL11.glColor4f(((float)info.colourR - diffR) / 255.0F, ((float)info.colourG - diffG) / 255.0F, ((float)info.colourB - diffB) / 255.0F, MathHelper.clamp_float(alpha * (((float)info.alpha - diffA) / 255.0F), 0.0F, 1.0F));
               } else {
                  GL11.glColor4f((float)info.colourR / 255.0F, (float)info.colourG / 255.0F, (float)info.colourB / 255.0F, MathHelper.clamp_float(alpha * ((float)info.alpha / 255.0F), 0.0F, 1.0F));
               }
            } else {
               GL11.glColor4f(1.0F, 1.0F, 1.0F, MathHelper.clamp_float(alpha, 0.0F, 1.0F));
            }

            GL11.glScalef(-1.0F, -1.0F, 1.0F);
            model.render(bindTexture, 0.0625F);
            GL11.glDisable(3042);
            GL11.glPopMatrix();
            GL11.glAlphaFunc(516, 0.1F);
            var10000 = Hats.proxy;
            ++CommonProxy.tickHandlerClient.currentHatRenders;
         } else if (!HatHandler.reloadingHats) {
            CommonProxy var30 = Hats.proxy;
            if (!CommonProxy.tickHandlerClient.requestedHats.contains(info.hatName)) {
               HatHandler.requestHat(info.hatName, (EntityPlayer)null);
               var30 = Hats.proxy;
               CommonProxy.tickHandlerClient.requestedHats.add(info.hatName);
            }
         }

      }
   }
}
