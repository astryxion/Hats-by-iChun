package hats.client.core;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.gameevent.TickEvent.Phase;
import hats.api.RenderOnEntityHelper;
import hats.client.gui.GuiHatSelection;
import hats.client.gui.GuiHatUnlocked;
import hats.client.gui.GuiTradeReq;
import hats.common.Hats;
import hats.common.core.HatHandler;
import hats.common.core.HatInfo;
import hats.common.entity.EntityHat;
import hats.common.packet.PacketPing;
import hats.common.packet.PacketRequestMobHats;
import ichun.common.core.network.PacketHandler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import org.lwjgl.input.Keyboard;

public class TickHandlerClient {
   public HashMap<String, HatInfo> playerWornHats = new HashMap();
   public HashMap<String, EntityHat> hats = new HashMap();
   public HashMap<Integer, EntityHat> mobHats = new HashMap();
   public HashMap<Integer, EntityHat> rendered = new HashMap();
   public HashMap<String, Integer> availableHats = new HashMap();
   public HashMap<String, Integer> serverHats = new HashMap();
   public ArrayList<String> requestedHats = new ArrayList();
   public ArrayList<Integer> requestMobHats = new ArrayList();
   public ArrayList<Integer> requestedMobHats = new ArrayList();
   public World worldInstance;
   public long clock;
   public long lastHitKey;
   public float rotationYaw;
   public float rotationPitch;
   public double posX;
   public double posY;
   public double posZ;
   public boolean isActive;
   public boolean hasScreen;
   public int currentHatRenders;
   public int requestCooldown;
   public GuiHatUnlocked guiHatUnlocked;
   public GuiTradeReq guiNewTradeReq;
   public String tradeReq;
   public int tradeReqTimeout;

   @SubscribeEvent
   public void renderTick(TickEvent.RenderTickEvent event) {
      Minecraft mc = Minecraft.getMinecraft();
      if (mc.theWorld != null) {
         WorldClient world = mc.theWorld;
         if (event.phase == Phase.START) {
            this.currentHatRenders = 0;

            for(Map.Entry<String, EntityHat> e : this.hats.entrySet()) {
               if (((EntityHat)e.getValue()).parent != null) {
                  EntityHat hat = (EntityHat)e.getValue();
                  this.updateHatPosAndAngle(hat, hat.renderingParent);
               }
            }

            for(Map.Entry<Integer, EntityHat> e : this.mobHats.entrySet()) {
               if (((EntityHat)e.getValue()).parent != null) {
                  EntityHat hat = (EntityHat)e.getValue();
                  this.updateHatPosAndAngle(hat, hat.parent);
               }
            }
         } else {
            if (this.guiHatUnlocked == null) {
               this.guiHatUnlocked = new GuiHatUnlocked(mc);
            }

            this.guiHatUnlocked.updateGui();
            if (this.guiNewTradeReq == null) {
               this.guiNewTradeReq = new GuiTradeReq(mc);
            }

            this.guiNewTradeReq.updateGui();
         }
      }

   }

   @SubscribeEvent
   public void worldTick(TickEvent.ClientTickEvent event) {
      if (event.phase == Phase.END && Minecraft.getMinecraft().theWorld != null) {
         Minecraft mc = Minecraft.getMinecraft();
         WorldClient world = mc.theWorld;
         if (this.worldInstance != world) {
            this.worldInstance = world;
            this.mobHats.clear();
            this.hats.clear();
            this.requestMobHats.clear();
            this.requestedMobHats.clear();
            this.requestCooldown = 40;
         }

         if (Hats.config.getSessionInt("showJoinMessage") == 1) {
            Hats.config.updateSession("showJoinMessage", 0);
            mc.thePlayer.addChatMessage(new ChatComponentTranslation(Hats.config.getSessionInt("playerHatsMode") == 4 ? StatCollector.translateToLocal("hats.firstJoin.hatHunting") : (Hats.config.getSessionInt("playerHatsMode") == 6 ? StatCollector.translateToLocal("hats.firstJoin.timeActive") : StatCollector.translateToLocal("hats.firstJoin.kingOfTheHat.hasKing")), new Object[0]));
         }

         if (Hats.config.getInt("enableInServersWithoutMod") == 1 && Hats.config.getSessionInt("serverHasMod") == 0 || Hats.config.getSessionInt("serverHasMod") == 1) {
            for(int i = 0; i < world.playerEntities.size(); ++i) {
               EntityPlayer player = (EntityPlayer)world.playerEntities.get(i);
               if ((Hats.config.getSessionInt("serverHasMod") != 0 || Hats.config.getInt("shouldOtherPlayersHaveHats") != 0 || player == Minecraft.getMinecraft().thePlayer) && player.isEntityAlive()) {
                  EntityHat hat = (EntityHat)this.hats.get(player.getCommandSenderName());
                  if (hat == null || hat.isDead) {
                     if (player.getCommandSenderName().equalsIgnoreCase(mc.thePlayer.getCommandSenderName())) {
                        for(Map.Entry<String, EntityHat> e : this.hats.entrySet()) {
                           ((EntityHat)e.getValue()).setDead();
                        }

                        for(Map.Entry<Integer, EntityHat> e : this.mobHats.entrySet()) {
                           ((EntityHat)e.getValue()).setDead();
                        }

                        this.requestedMobHats.clear();
                     }

                     HatInfo hatInfo = Hats.config.getSessionInt("serverHasMod") == 1 ? this.getPlayerHat(player.getCommandSenderName()) : (Hats.config.getInt("randomHat") != 1 && (Hats.config.getInt("randomHat") != 2 || player == mc.thePlayer) ? Hats.favouriteHatInfo : HatHandler.getRandomHatFromList(HatHandler.getAllHats(), false));
                     hat = new EntityHat(world, player, hatInfo);
                     this.hats.put(player.getCommandSenderName(), hat);
                     world.spawnEntityInWorld(hat);
                  }
               }
            }
         }

         if (this.clock != world.getWorldTime() || !world.getGameRules().getGameRuleBooleanValue("doDaylightCycle")) {
            this.clock = world.getWorldTime();
            if (this.requestCooldown > 0) {
               --this.requestCooldown;
            }

            if (this.tradeReqTimeout > 0) {
               --this.tradeReqTimeout;
               if (this.tradeReqTimeout == 0) {
                  if (mc.currentScreen instanceof GuiHatSelection) {
                     ((GuiHatSelection)mc.currentScreen).updateButtonList();
                  }

                  this.tradeReq = null;
               }
            }

            if (this.clock % 5L == 0L && this.requestCooldown <= 0 && this.requestMobHats.size() > 0) {
               PacketHandler.sendToServer(Hats.channels, new PacketRequestMobHats(this.requestMobHats));
               this.requestMobHats.clear();
            }

            if (Hats.config.getSessionInt("playerHatsMode") == 6) {
               ++this.lastHitKey;
               if (Keyboard.isKeyDown(mc.gameSettings.keyBindForward.getKeyCode()) || Keyboard.isKeyDown(mc.gameSettings.keyBindBack.getKeyCode()) || Keyboard.isKeyDown(mc.gameSettings.keyBindLeft.getKeyCode()) || Keyboard.isKeyDown(mc.gameSettings.keyBindRight.getKeyCode())) {
                  this.lastHitKey = 0L;
               }

               if (this.clock % 107L == 0L) {
                  if ((this.lastHitKey <= 100L && (this.lastHitKey != 0L || this.posX != mc.thePlayer.posX || this.posY != mc.thePlayer.posY || this.posZ != mc.thePlayer.posZ) || (this.rotationYaw != mc.thePlayer.rotationYaw || this.rotationPitch != mc.thePlayer.rotationPitch) && (this.posX != mc.thePlayer.posX || this.posY != mc.thePlayer.posY || this.posZ != mc.thePlayer.posZ) && mc.thePlayer.ridingEntity == null) && !this.hasScreen) {
                     if (!this.isActive) {
                        this.isActive = true;
                        PacketHandler.sendToServer(Hats.channels, new PacketPing(1, true));
                     }
                  } else if (this.isActive) {
                     this.isActive = false;
                     PacketHandler.sendToServer(Hats.channels, new PacketPing(1, false));
                  }

                  this.rotationYaw = mc.thePlayer.rotationYaw;
                  this.rotationPitch = mc.thePlayer.rotationPitch;
                  this.posX = mc.thePlayer.posX;
                  this.posY = mc.thePlayer.posY;
                  this.posZ = mc.thePlayer.posZ;
               }
            }
         }

         if (Hats.config.getInt("randomMobHat") > 0 && (Hats.config.getSessionInt("serverHasMod") != 1 || Hats.config.getSessionInt("playerHatsMode") != 4) || Hats.config.getSessionInt("serverHasMod") == 1 && Hats.config.getSessionInt("playerHatsMode") == 4) {
            for(int i = 0; i < world.loadedEntityList.size(); ++i) {
               Entity ent = (Entity)world.loadedEntityList.get(i);
               if (ent instanceof EntityLivingBase && (Hats.config.getSessionInt("serverHasMod") == 1 && Hats.config.getSessionInt("playerHatsMode") == 4 || HatHandler.canMobHat((EntityLivingBase)ent)) && !(ent instanceof EntityPlayer)) {
                  EntityLivingBase living = (EntityLivingBase)ent;
                  EntityHat hat = (EntityHat)this.mobHats.get(living.getEntityId());
                  if (hat == null || hat.isDead) {
                     if (Hats.config.getSessionInt("serverHasMod") != 0 && Hats.config.getSessionInt("playerHatsMode") == 4) {
                        if (!this.requestMobHats.contains(living.getEntityId()) && !this.requestedMobHats.contains(living.getEntityId())) {
                           this.requestMobHats.add(living.getEntityId());
                           this.requestedMobHats.add(living.getEntityId());
                        }
                     } else {
                        HatInfo hatInfo = living.getRNG().nextFloat() < (float)Hats.config.getInt("randomMobHat") / 100.0F ? (Hats.config.getInt("randomHat") >= 1 ? HatHandler.getRandomHatFromList(HatHandler.getAllHats(), false) : Hats.favouriteHatInfo) : new HatInfo();
                        hat = new EntityHat(world, living, hatInfo);
                        this.mobHats.put(living.getEntityId(), hat);
                        world.spawnEntityInWorld(hat);
                     }
                  }
               }
            }
         }

         Iterator<Map.Entry<String, EntityHat>> ite = this.hats.entrySet().iterator();

         while(ite.hasNext()) {
            Map.Entry<String, EntityHat> e = (Map.Entry)ite.next();
            if (((EntityHat)e.getValue()).worldObj.provider.dimensionId != world.provider.dimensionId || world.getWorldTime() - ((EntityHat)e.getValue()).lastUpdate > 10L) {
               ((EntityHat)e.getValue()).setDead();
               ite.remove();
            }
         }

         Iterator<Map.Entry<Integer, EntityHat>> ite1 = this.mobHats.entrySet().iterator();

         while(ite1.hasNext()) {
            Map.Entry<Integer, EntityHat> e = (Map.Entry)ite1.next();
            if (((EntityHat)e.getValue()).worldObj.provider.dimensionId != world.provider.dimensionId || world.getWorldTime() - ((EntityHat)e.getValue()).lastUpdate > 10L) {
               ((EntityHat)e.getValue()).setDead();
               ite1.remove();
            }
         }

         this.hasScreen = mc.currentScreen != null;
      }

   }

   public void updateHatPosAndAngle(EntityHat hat, EntityLivingBase parent) {
      hat.lastTickPosX = hat.parent.lastTickPosX;
      hat.lastTickPosY = hat.parent.lastTickPosY;
      hat.lastTickPosZ = hat.parent.lastTickPosZ;
      hat.prevPosX = hat.parent.prevPosX;
      hat.prevPosY = hat.parent.prevPosY;
      hat.prevPosZ = hat.parent.prevPosZ;
      hat.posX = hat.parent.posX;
      hat.posY = hat.parent.posY;
      hat.posZ = hat.parent.posZ;
      RenderOnEntityHelper helper = HatHandler.getRenderHelper(parent.getClass());
      if (helper != null) {
         hat.prevRotationPitch = helper.getPrevRotationPitch(parent);
         hat.rotationPitch = helper.getRotationPitch(parent);
         hat.prevRotationYaw = helper.getPrevRotationYaw(parent);
         hat.rotationYaw = helper.getRotationYaw(parent);
      }

   }

   public HatInfo getPlayerHat(String s) {
      HatInfo name = (HatInfo)this.playerWornHats.get(s);
      if (name == null) {
         return Hats.config.getSessionInt("playerHatsMode") == 2 ? new HatInfo(Hats.config.getSessionString("lockedHat").toLowerCase()) : new HatInfo();
      } else {
         return name;
      }
   }
}
