package hats.client.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import hats.client.core.ClientProxy;
import hats.client.core.HatInfoClient;
import hats.client.render.HatPreviewHelper;
import hats.client.render.HatPreviewHelper.PreviewTransform;
import hats.client.render.HatRendererHelper;
import ichun.common.core.techne.model.ModelTechne2;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import org.lwjgl.opengl.GL11;

@SideOnly(Side.CLIENT)
public class GuiHatUnlocked extends Gui {
   private static final ResourceLocation texAchi = new ResourceLocation("textures/gui/achievement/achievement_background.png");
   private Minecraft theGame;
   private int width;
   private int height;
   private String headerText;
   private String hatNameText;
   private long unlockedTime;
   public ArrayList<String> hatList = new ArrayList();
   private HatInfoClient info = null;
   private ModelTechne2 previewModel;
   private PreviewTransform previewTransform;

   public GuiHatUnlocked(Minecraft par1Minecraft) {
      this.theGame = par1Minecraft;
      this.headerText = "§e" + StatCollector.translateToLocal("hats.hatUnlocked");
      this.hatNameText = "";
   }

   public void queueHatUnlocked(String hat) {
      if (!this.hatNameText.equalsIgnoreCase(hat)) {
         if (!this.hatList.contains(hat)) {
            this.hatList.add(hat);
         }

         this.showNextHatUnlocked();
      }

   }

   public void showNextHatUnlocked() {
      if (this.hatList.size() > 0 && this.unlockedTime == 0L) {
         this.hatNameText = (String)this.hatList.get(0);
         this.unlockedTime = Minecraft.getSystemTime();
         this.hatList.remove(0);
         this.info = new HatInfoClient(this.hatNameText.toLowerCase(), 255, 255, 255, 255);
         this.previewModel = null;
         this.previewTransform = null;
      }

   }

   private void updateWindowScale() {
      GL11.glViewport(0, 0, this.theGame.displayWidth, this.theGame.displayHeight);
      GL11.glMatrixMode(5889);
      GL11.glLoadIdentity();
      GL11.glMatrixMode(5888);
      GL11.glLoadIdentity();
      this.width = this.theGame.displayWidth;
      this.height = this.theGame.displayHeight;
      ScaledResolution scaledresolution = new ScaledResolution(this.theGame, this.theGame.displayWidth, this.theGame.displayHeight);
      this.width = scaledresolution.getScaledWidth();
      this.height = scaledresolution.getScaledHeight();
      GL11.glClear(256);
      GL11.glMatrixMode(5889);
      GL11.glLoadIdentity();
      GL11.glOrtho((double)0.0F, (double)this.width, (double)this.height, (double)0.0F, (double)1000.0F, (double)3000.0F);
      GL11.glMatrixMode(5888);
      GL11.glLoadIdentity();
      GL11.glTranslatef(0.0F, 0.0F, -2000.0F);
   }

   public void updateGui() {
      GL11.glPushMatrix();
      if (this.unlockedTime != 0L) {
         double d0 = (double)(Minecraft.getSystemTime() - this.unlockedTime) / (double)3000.0F;
         if (!(d0 < (double)0.0F) && !(d0 > (double)1.0F) && !this.hatNameText.equalsIgnoreCase("")) {
            this.updateWindowScale();
            GL11.glDisable(2929);
            GL11.glDepthMask(false);
            double d1 = d0 * (double)2.0F;
            if (d1 > (double)1.0F) {
               d1 = (double)2.0F - d1;
            }

            d1 *= (double)4.0F;
            d1 = (double)1.0F - d1;
            if (d1 < (double)0.0F) {
               d1 = (double)0.0F;
            }

            d1 *= d1;
            d1 *= d1;
            int i = this.width - 160;
            int j = 0 - (int)(d1 * (double)36.0F);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glEnable(3553);
            this.theGame.getTextureManager().bindTexture(texAchi);
            GL11.glDisable(2896);
            this.drawTexturedModalRect(i, j, 96, 202, 160, 32);
            this.theGame.fontRenderer.drawString(this.headerText, i + 30, j + 7, -256);
            this.theGame.fontRenderer.drawString(this.hatNameText, i + 30, j + 18, -1);
            RenderHelper.enableGUIStandardItemLighting();
            GL11.glDisable(2896);
            GL11.glEnable(32826);
            GL11.glEnable(2903);
            GL11.glEnable(2896);
            GL11.glTranslatef((float)i + 16.0F, (float)j + 16.0F, 50.0F);
            GL11.glEnable(2929);
            GL11.glDepthMask(true);
            GL11.glScalef(1.0F, -1.0F, 1.0F);
            GL11.glScalef(20.0F, 20.0F, 20.0F);
            GL11.glRotatef(10.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(-22.5F, 0.0F, 1.0F, 0.0F);
            GL11.glRotatef((float)(Minecraft.getSystemTime() - this.unlockedTime) / 6.0F, 0.0F, 1.0F, 0.0F);
            ModelTechne2 model = (ModelTechne2)ClientProxy.models.get(this.info.hatName);
            if (model != null) {
               if (model != this.previewModel || this.previewTransform == null) {
                  this.previewModel = model;
                  this.previewTransform = HatPreviewHelper.getPreviewTransform(model);
               }

               GL11.glScalef(this.previewTransform.scale, this.previewTransform.scale, this.previewTransform.scale);
               GL11.glTranslatef(this.previewTransform.offsetX, this.previewTransform.offsetY, this.previewTransform.offsetZ);
               int scaleFactor = (new ScaledResolution(this.theGame, this.theGame.displayWidth, this.theGame.displayHeight)).getScaleFactor();
               int clipLeft = Math.max(0, (i + 2) * scaleFactor);
               int clipBottom = Math.max(0, this.theGame.displayHeight - (j + 30) * scaleFactor);
               int clipRight = Math.min(this.theGame.displayWidth, (i + 30) * scaleFactor);
               int clipTop = Math.min(this.theGame.displayHeight, this.theGame.displayHeight - (j + 2) * scaleFactor);
               if (clipRight > clipLeft && clipTop > clipBottom) {
                  GL11.glPushAttrib(524288);
                  GL11.glEnable(3089);
                  GL11.glScissor(clipLeft, clipBottom, clipRight - clipLeft, clipTop - clipBottom);
                  HatRendererHelper.renderHat(this.info, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, true, true, 1.0F);
                  GL11.glPopAttrib();
               }
            }

            GL11.glDepthMask(true);
            GL11.glEnable(2929);
            GL11.glDisable(2896);
         } else {
            this.unlockedTime = 0L;
            this.showNextHatUnlocked();
         }
      }

      GL11.glPopMatrix();
   }
}
