package hats.common.core;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import hats.common.Hats;
import hats.common.packet.PacketPing;
import hats.common.packet.PacketSession;
import ichun.client.keybind.KeyEvent;
import ichun.common.core.network.PacketHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.MobSpawnerBaseLogic;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

public class EventHandler {
   @SideOnly(Side.CLIENT)
   @SubscribeEvent
   public void onKeyEvent(KeyEvent event) {
      Minecraft mc = Minecraft.getMinecraft();
      if (event.keyBind.isPressed() && event.keyBind == Hats.config.getKeyBind("guiKeyBind") && mc.currentScreen == null) {
         CommonProxy var10000 = Hats.proxy;
         if (!CommonProxy.tickHandlerClient.hasScreen) {
            if (Hats.config.getSessionInt("playerHatsMode") == 3) {
               PacketHandler.sendToServer(Hats.channels, new PacketPing(0, false));
            } else if (Hats.config.getSessionInt("playerHatsMode") == 2) {
               mc.thePlayer.addChatMessage(new ChatComponentTranslation("hats.lockedMode", new Object[0]));
            } else if (Hats.config.getSessionInt("playerHatsMode") == 5 && !Hats.config.getSessionString("currentKing").equalsIgnoreCase(mc.thePlayer.getCommandSenderName())) {
               mc.thePlayer.addChatMessage(new ChatComponentTranslation("hats.kingOfTheHat.notKing", new Object[]{Hats.config.getSessionString("currentKing")}));
            } else {
               Hats.proxy.openHatsGui();
            }
         }
      }

   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public void onEntitySpawn(EntityJoinWorldEvent event) {
      if (!FMLCommonHandler.instance().getEffectiveSide().isClient() && event.entity instanceof EntityLivingBase && HatHandler.canMobHat((EntityLivingBase)event.entity)) {
         CommonProxy var10000 = Hats.proxy;
         if (!CommonProxy.tickHandlerServer.mobHats.containsKey(event.entity)) {
            EntityLivingBase living = (EntityLivingBase)event.entity;
            boolean fromSpawner = false;

            for(int k = 0; k < event.entity.worldObj.loadedTileEntityList.size(); ++k) {
               TileEntity te = (TileEntity)event.entity.worldObj.loadedTileEntityList.get(k);
               if (HatHandler.isMobSpawner(te.getClass(), te.getClass())) {
                  MobSpawnerBaseLogic logic = HatHandler.getMobSpawnerLogic(te.getClass(), te);
                  if (logic.isActivated()) {
                     Entity entity = EntityList.createEntityByName(logic.getEntityNameToSpawn(), logic.getSpawnerWorld());
                     if (entity != null && living.getClass() == entity.getClass()) {
                        List list = logic.getSpawnerWorld().getEntitiesWithinAABB(entity.getClass(), AxisAlignedBB.getBoundingBox((double)logic.getSpawnerX(), (double)logic.getSpawnerY(), (double)logic.getSpawnerZ(), (double)(logic.getSpawnerX() + 1), (double)(logic.getSpawnerY() + 1), (double)(logic.getSpawnerZ() + 1)).expand((double)8.0F, (double)4.0F, (double)8.0F));
                        if (list.contains(living)) {
                           fromSpawner = true;
                           break;
                        }
                     }
                  }
               }
            }

            HatInfo hatInfo;
            if (living.getEntityData().hasKey("Hats_hatInfo")) {
               hatInfo = new HatInfo(living.getEntityData().getString("Hats_hatInfo"));
            } else {
               hatInfo = living.getRNG().nextFloat() < (float)Hats.config.getInt("randomMobHat") / 100.0F && !fromSpawner ? HatHandler.getRandomHatFromList(HatHandler.getHatsWithWeightedContributors(), Hats.config.getSessionInt("playerHatsMode") == 4 && Hats.config.getInt("hatRarity") == 1) : new HatInfo();
               living.getEntityData().setString("Hats_hatInfo", hatInfo.hatName);
            }

            if (!hatInfo.hatName.isEmpty()) {
               var10000 = Hats.proxy;
               CommonProxy.tickHandlerServer.mobHats.put(living, hatInfo.hatName);
            }

            return;
         }
      }

   }

   @SubscribeEvent
   public void onLivingDeath(LivingDeathEvent event) {
      if (FMLCommonHandler.instance().getEffectiveSide() == Side.SERVER) {
         if (Hats.config.getSessionInt("playerHatsMode") >= 4) {
            if (Hats.config.getSessionInt("playerHatsMode") == 4 && !(event.entityLiving instanceof EntityPlayer) && event.source.getEntity() instanceof EntityPlayer && !((EntityPlayer)event.source.getEntity()).capabilities.isCreativeMode) {
               CommonProxy var10000 = Hats.proxy;
               CommonProxy.tickHandlerServer.playerKilledEntity(event.entityLiving, (EntityPlayer)event.source.getEntity());
            }

            if (event.entityLiving instanceof EntityPlayer) {
               EntityPlayer player = (EntityPlayer)event.entityLiving;
               EntityPlayer executer = null;
               if (event.source.getEntity() instanceof EntityPlayer) {
                  executer = (EntityPlayer)event.source.getEntity();
               }

               if (Hats.config.getSessionInt("playerHatsMode") == 5) {
                  if (Hats.config.getSessionString("currentKing").equalsIgnoreCase(player.getCommandSenderName())) {
                     if (executer != null) {
                        CommonProxy var12 = Hats.proxy;
                        CommonProxy.tickHandlerServer.updateNewKing(executer.getCommandSenderName(), (EntityPlayer)null, true);
                        var12 = Hats.proxy;
                        CommonProxy.tickHandlerServer.updateNewKing(executer.getCommandSenderName(), executer, true);
                        FMLCommonHandler.instance().getMinecraftServerInstance().getConfigurationManager().sendChatMsg(new ChatComponentTranslation("hats.kingOfTheHat.update.playerSlayed", new Object[]{player.getCommandSenderName(), executer.getCommandSenderName()}));
                     } else {
                        List<EntityPlayerMP> players = FMLCommonHandler.instance().getMinecraftServerInstance().getConfigurationManager().playerEntityList;
                        List<EntityPlayerMP> list = new ArrayList(players);
                        list.remove(player);
                        if (!list.isEmpty()) {
                           EntityPlayer newKing = (EntityPlayer)list.get(player.worldObj.rand.nextInt(list.size()));
                           CommonProxy var14 = Hats.proxy;
                           CommonProxy.tickHandlerServer.updateNewKing(newKing.getCommandSenderName(), (EntityPlayer)null, true);
                           var14 = Hats.proxy;
                           CommonProxy.tickHandlerServer.updateNewKing(newKing.getCommandSenderName(), newKing, true);
                           FMLCommonHandler.instance().getMinecraftServerInstance().getConfigurationManager().sendChatMsg(new ChatComponentTranslation("hats.kingOfTheHat.update.playerDied", new Object[]{player.getCommandSenderName(), newKing.getCommandSenderName()}));
                        }
                     }
                  } else if (executer != null && Hats.config.getSessionString("currentKing").equalsIgnoreCase(executer.getCommandSenderName())) {
                     CommonProxy var16 = Hats.proxy;
                     TreeMap<String, Integer> playerHatsList = CommonProxy.tickHandlerServer.getPlayerHatsList(executer.getCommandSenderName());
                     ArrayList<String> newHats = HatHandler.getAllHatNamesAsList();

                     for(Map.Entry<String, Integer> e : playerHatsList.entrySet()) {
                        newHats.remove(e.getKey());
                     }

                     EntityPlayerMP newKingEnt = FMLCommonHandler.instance().getMinecraftServerInstance().getConfigurationManager().func_152612_a(executer.getCommandSenderName());
                     if (newKingEnt != null && !newHats.isEmpty()) {
                        HatHandler.unlockHat(newKingEnt, (String)newHats.get(newKingEnt.worldObj.rand.nextInt(newHats.size())));
                     }
                  }
               }

               if (Hats.config.getInt("resetPlayerHatsOnDeath") == 1) {
                  CommonProxy var17 = Hats.proxy;
                  CommonProxy.tickHandlerServer.playerDeath((EntityPlayer)event.entityLiving);
               }
            }
         }

         CommonProxy var18 = Hats.proxy;
         CommonProxy.tickHandlerServer.mobHats.remove(event.entityLiving);
      }

   }

   @SubscribeEvent
   public void onClientConnect(FMLNetworkEvent.ClientConnectedToServerEvent event) {
      CommonProxy var10000 = Hats.proxy;
      CommonProxy.tickHandlerClient.isActive = true;
      Hats.config.resetSession();
      Hats.config.updateSession("serverHasMod", 0);
      Hats.config.updateSession("playerHatsMode", 1);
      Hats.config.updateSession("hasVisited", 1);
      Hats.config.updateSession("lockedHat", "");
      Hats.config.updateSession("currentKing", "");
      Hats.config.updateSession("showJoinMessage", 0);
      HatHandler.repopulateHatsList();
   }

   @SubscribeEvent
   public void onClientDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
      CommonProxy var10000 = Hats.proxy;
      CommonProxy.tickHandlerClient.hats.clear();
      var10000 = Hats.proxy;
      CommonProxy.tickHandlerClient.mobHats.clear();
      var10000 = Hats.proxy;
      CommonProxy.tickHandlerClient.playerWornHats.clear();
      var10000 = Hats.proxy;
      CommonProxy.tickHandlerClient.requestedHats.clear();
      var10000 = Hats.proxy;
      if (CommonProxy.tickHandlerClient.guiHatUnlocked != null) {
         var10000 = Hats.proxy;
         CommonProxy.tickHandlerClient.guiHatUnlocked.hatList.clear();
      }

      var10000 = Hats.proxy;
      if (CommonProxy.tickHandlerClient.guiNewTradeReq != null) {
         var10000 = Hats.proxy;
         CommonProxy.tickHandlerClient.guiNewTradeReq.hatList.clear();
      }

      var10000 = Hats.proxy;
      CommonProxy.tickHandlerClient.worldInstance = null;
   }

   public static void sendPlayerSessionInfo(EntityPlayer player) {
      CommonProxy var10000 = Hats.proxy;
      TreeMap<String, Integer> playerHatsList = CommonProxy.tickHandlerServer.getPlayerHatsList(player.getCommandSenderName());
      StringBuilder sb = new StringBuilder();

      for(Map.Entry<String, Integer> e : playerHatsList.entrySet()) {
         sb.append((String)e.getKey());
         if ((Integer)e.getValue() != 1) {
            sb.append(">" + e.getValue());
         }

         sb.append(":");
      }

      PacketHandler.sendToPlayer(Hats.channels, new PacketSession(Hats.config.getSessionInt("playerHatsMode"), Hats.config.getInt("hatRarity") == 0 ? 0 : Hats.config.getSessionInt("hatGenerationSeed"), player.getEntityData().getCompoundTag("PlayerPersisted").getBoolean("Hats_hasVisited") && player.getEntityData().getCompoundTag("PlayerPersisted").getInteger("Hats_hatMode") == Hats.config.getSessionInt("playerHatsMode") || Hats.config.getInt("firstJoinMessage") != 1, Hats.config.getSessionString("lockedHat"), Hats.config.getSessionString("currentKing"), sb.toString().length() > 0 ? sb.toString().substring(0, sb.toString().length() - 1) : sb.toString()), player);
   }

   @SubscribeEvent
   public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
      if (Hats.config.getSessionInt("playerHatsMode") == 5 && Hats.config.getSessionString("currentKing").equalsIgnoreCase("")) {
         CommonProxy var10000 = Hats.proxy;
         CommonProxy.tickHandlerServer.updateNewKing(event.player.getCommandSenderName(), (EntityPlayer)null, false);
         FMLCommonHandler.instance().getMinecraftServerInstance().getConfigurationManager().sendChatMsg(new ChatComponentTranslation("hats.kingOfTheHat.update.playerJoin", new Object[]{event.player.getCommandSenderName()}));
      }

      String playerHats = event.player.getEntityData().getCompoundTag("PlayerPersisted").getString("Hats_unlocked");
      if (Hats.config.getSessionInt("playerHatsMode") == 5 && !Hats.config.getSessionString("currentKing").equalsIgnoreCase(event.player.getCommandSenderName())) {
         playerHats = "";
         NBTTagCompound persistentTag = event.player.getEntityData().getCompoundTag("PlayerPersisted");
         persistentTag.setString("Hats_unlocked", playerHats);
         persistentTag.setString("Hats_wornHat", "");
         event.player.getEntityData().setTag("PlayerPersisted", persistentTag);
      }

      CommonProxy var19 = Hats.proxy;
      TreeMap<String, Integer> playerHatsList = CommonProxy.tickHandlerServer.getPlayerHatsList(event.player.getCommandSenderName());
      playerHatsList.clear();
      String[] hatsWithCount = playerHats.split(":");

      for(String hat : hatsWithCount) {
         String[] hatAndCount = hat.split(">");
         if (!hatAndCount[0].trim().isEmpty()) {
            try {
               playerHatsList.put(hatAndCount[0], hatAndCount.length == 1 ? 1 : Integer.parseInt(hatAndCount[1]));
            } catch (NumberFormatException var11) {
               playerHatsList.put(hatAndCount[0], 1);
            }
         }
      }

      String hatName = event.player.getEntityData().getCompoundTag("PlayerPersisted").getString("Hats_wornHat");
      int r = event.player.getEntityData().getCompoundTag("PlayerPersisted").getInteger("Hats_colourR");
      int g = event.player.getEntityData().getCompoundTag("PlayerPersisted").getInteger("Hats_colourG");
      int b = event.player.getEntityData().getCompoundTag("PlayerPersisted").getInteger("Hats_colourB");
      int a = event.player.getEntityData().getCompoundTag("PlayerPersisted").getInteger("Hats_alpha");
      if (a == 0) {
         event.player.getEntityData().getCompoundTag("PlayerPersisted").setInteger("Hats_alpha", 255);
         a = 255;
      }

      if (!HatHandler.hasHat(hatName)) {
         HatHandler.requestHat(hatName, event.player);
      }

      var19 = Hats.proxy;
      CommonProxy.playerWornHats.put(event.player.getCommandSenderName(), new HatInfo(hatName, r, g, b, a));
      if (Hats.config.getSessionInt("playerHatsMode") == 6) {
         var19 = Hats.proxy;
         TimeActiveInfo info = (TimeActiveInfo)CommonProxy.tickHandlerServer.playerActivity.get(event.player.getCommandSenderName());
         if (info == null) {
            info = new TimeActiveInfo();
            info.timeLeft = event.player.getEntityData().getCompoundTag("PlayerPersisted").getInteger("Hats_activityTimeleft");
            info.levels = event.player.getEntityData().getCompoundTag("PlayerPersisted").getInteger("Hats_activityLevels");
            if (info.levels == 0 && info.timeLeft == 0) {
               info.levels = 0;
               info.timeLeft = Hats.config.getInt("startTime");
            }

            var19 = Hats.proxy;
            CommonProxy.tickHandlerServer.playerActivity.put(event.player.getCommandSenderName(), info);
         }

         info.active = true;
      }

      sendPlayerSessionInfo(event.player);
      NBTTagCompound persistentTag = event.player.getEntityData().getCompoundTag("PlayerPersisted");
      persistentTag.setBoolean("Hats_hasVisited", true);
      persistentTag.setInteger("Hats_hatMode", Hats.config.getSessionInt("playerHatsMode"));
      event.player.getEntityData().setTag("PlayerPersisted", persistentTag);
      if (Hats.config.getSessionInt("playerHatsMode") != 2) {
         Hats.proxy.sendPlayerListOfWornHats(event.player, true);
         Hats.proxy.sendPlayerListOfWornHats(event.player, false);
      }

   }

   @SubscribeEvent
   public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
      if (Hats.config.getSessionInt("playerHatsMode") == 5 && Hats.config.getSessionString("currentKing").equalsIgnoreCase(event.player.getCommandSenderName())) {
         List<EntityPlayerMP> players = FMLCommonHandler.instance().getMinecraftServerInstance().getConfigurationManager().playerEntityList;
         List<EntityPlayerMP> list = new ArrayList(players);
         list.remove(event.player);
         if (!list.isEmpty()) {
            EntityPlayer newKing = (EntityPlayer)list.get(event.player.worldObj.rand.nextInt(list.size()));
            CommonProxy var10000 = Hats.proxy;
            CommonProxy.tickHandlerServer.updateNewKing(newKing.getCommandSenderName(), (EntityPlayer)null, true);
            var10000 = Hats.proxy;
            CommonProxy.tickHandlerServer.updateNewKing(newKing.getCommandSenderName(), newKing, true);
            FMLCommonHandler.instance().getMinecraftServerInstance().getConfigurationManager().sendChatMsg(new ChatComponentTranslation("hats.kingOfTheHat.update.playerLeft", new Object[]{event.player.getCommandSenderName(), newKing.getCommandSenderName()}));
         }
      }

      CommonProxy var8 = Hats.proxy;
      TimeActiveInfo info = (TimeActiveInfo)CommonProxy.tickHandlerServer.playerActivity.get(event.player.getCommandSenderName());
      if (info != null) {
         NBTTagCompound persistentTag = event.player.getEntityData().getCompoundTag("PlayerPersisted");
         persistentTag.setInteger("Hats_activityLevels", info.levels);
         persistentTag.setInteger("Hats_activityTimeleft", info.timeLeft);
         event.player.getEntityData().setTag("PlayerPersisted", persistentTag);
         info.active = false;
      }

      var8 = Hats.proxy;
      CommonProxy.playerWornHats.remove(event.player.getCommandSenderName());
   }
}
