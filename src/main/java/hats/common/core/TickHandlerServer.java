package hats.common.core;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.gameevent.TickEvent.Phase;
import hats.api.RenderOnEntityHelper;
import hats.common.Hats;
import hats.common.packet.PacketKingOfTheHatInfo;
import hats.common.packet.PacketPing;
import hats.common.trade.TradeInfo;
import hats.common.trade.TradeRequest;
import ichun.common.core.network.PacketHandler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.TreeMap;
import java.util.WeakHashMap;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

public class TickHandlerServer {
   public WeakHashMap<EntityLivingBase, String> mobHats = new WeakHashMap();
   public HashMap<String, TreeMap<String, Integer>> playerHats = new HashMap();
   public HashMap<String, TimeActiveInfo> playerActivity = new HashMap();
   public HashMap<String, TradeRequest> playerTradeRequests = new HashMap();
   public ArrayList<TradeInfo> activeTrades = new ArrayList();

   @SubscribeEvent
   public void serverTick(TickEvent.ServerTickEvent event) {
      if (event.phase == Phase.START) {
         Iterator<Map.Entry<EntityLivingBase, String>> iterator1 = this.mobHats.entrySet().iterator();

         while(iterator1.hasNext()) {
            Map.Entry<EntityLivingBase, String> e = (Map.Entry)iterator1.next();
            if (((EntityLivingBase)e.getKey()).isDead) {
               iterator1.remove();
            }
         }

         for(Map.Entry<String, TimeActiveInfo> e : this.playerActivity.entrySet()) {
            TimeActiveInfo info = (TimeActiveInfo)e.getValue();
            info.tick();
            if (info.timeLeft == 0 && info.active) {
               ++info.levels;
               info.timeLeft = Hats.config.getInt("startTime");
               CommonProxy var10000 = Hats.proxy;
               TreeMap<String, Integer> playerHatsList = CommonProxy.tickHandlerServer.getPlayerHatsList((String)e.getKey());
               ArrayList<String> newHats = HatHandler.getAllHatNamesAsList();

               for(Map.Entry<String, Integer> e1 : playerHatsList.entrySet()) {
                  newHats.remove(e1.getKey());
               }

               EntityPlayerMP player = FMLCommonHandler.instance().getMinecraftServerInstance().getConfigurationManager().func_152612_a((String)e.getKey());
               if (player != null && !newHats.isEmpty()) {
                  HatHandler.unlockHat(player, HatHandler.getRandomHatFromList(newHats, Hats.config.getInt("hatRarity") == 1).hatName);
               }

               for(int i = 0; i < info.levels; ++i) {
                  info.timeLeft = (int)((float)info.timeLeft * (1.0F + (float)Hats.config.getInt("timeIncrement") / 10000.0F));
               }
            }
         }

         Iterator<Map.Entry<String, TradeRequest>> ite = this.playerTradeRequests.entrySet().iterator();

         while(ite.hasNext()) {
            Map.Entry<String, TradeRequest> e = (Map.Entry)ite.next();
            TradeRequest tr = (TradeRequest)e.getValue();
            ++tr.timePending;
            if (tr.timePending >= 1200) {
               ite.remove();
            }
         }

         for(int i = this.activeTrades.size() - 1; i >= 0; --i) {
            TradeInfo ti = (TradeInfo)this.activeTrades.get(i);
            ti.update();
            if (ti.trade1 && ti.trade2) {
               CommonProxy var34 = Hats.proxy;
               TreeMap<String, Integer> trader1Hats = CommonProxy.tickHandlerServer.getPlayerHatsList(ti.trader1.getCommandSenderName());
               var34 = Hats.proxy;
               TreeMap<String, Integer> trader2Hats = CommonProxy.tickHandlerServer.getPlayerHatsList(ti.trader2.getCommandSenderName());
               this.transferHat(trader1Hats, trader2Hats, ti.trader1Hats);
               this.transferHat(trader2Hats, trader1Hats, ti.trader2Hats);
               StringBuilder sb = new StringBuilder();

               for(Map.Entry<String, Integer> e1 : trader1Hats.entrySet()) {
                  String hatName = HatHandler.getNameForHat((String)e1.getKey());
                  sb.append(hatName);
                  if ((Integer)e1.getValue() > 1) {
                     sb.append(">" + e1.getValue());
                  }

                  sb.append(":");
               }

               NBTTagCompound persistentTag = ti.trader1.getEntityData().getCompoundTag("PlayerPersisted");
               persistentTag.setString("Hats_unlocked", sb.toString().length() > 0 ? sb.toString().substring(0, sb.toString().length() - 1) : sb.toString());
               ti.trader1.getEntityData().setTag("PlayerPersisted", persistentTag);
               StringBuilder sb1 = new StringBuilder();

               for(Map.Entry<String, Integer> e1 : trader2Hats.entrySet()) {
                  String hatName = HatHandler.getNameForHat((String)e1.getKey());
                  sb1.append(hatName);
                  if ((Integer)e1.getValue() > 1) {
                     sb1.append(">" + e1.getValue());
                  }

                  sb1.append(":");
               }

               persistentTag = ti.trader2.getEntityData().getCompoundTag("PlayerPersisted");
               persistentTag.setString("Hats_unlocked", sb1.toString().length() > 0 ? sb1.toString().substring(0, sb1.toString().length() - 1) : sb1.toString());
               ti.trader2.getEntityData().setTag("PlayerPersisted", persistentTag);
               EventHandler.sendPlayerSessionInfo(ti.trader1);
               EventHandler.sendPlayerSessionInfo(ti.trader2);
               this.removeItems(ti.trader1, ti.trader1Items);
               this.removeItems(ti.trader2, ti.trader2Items);

               for(ItemStack is : ti.trader2Items) {
                  if (!ti.trader1.inventory.addItemStackToInventory(is)) {
                     ti.trader1.dropPlayerItemWithRandomChoice(is, false);
                  }
               }

               for(ItemStack is : ti.trader1Items) {
                  if (!ti.trader2.inventory.addItemStackToInventory(is)) {
                     ti.trader2.dropPlayerItemWithRandomChoice(is, false);
                  }
               }

               PacketHandler.sendToPlayer(Hats.channels, new PacketPing(3, false), ti.trader1);
               PacketHandler.sendToPlayer(Hats.channels, new PacketPing(3, false), ti.trader2);
               ti.terminate = true;
               this.activeTrades.remove(i);
            } else if (ti.terminate) {
               this.activeTrades.remove(i);
            }
         }
      }

   }

   public void transferHat(TreeMap<String, Integer> origin, TreeMap<String, Integer> destination, TreeMap<String, Integer> hatsList) {
      HashMap<String, Integer> temp = new HashMap();
      Iterator<Map.Entry<String, Integer>> ite = origin.entrySet().iterator();

      while(ite.hasNext()) {
         Map.Entry<String, Integer> e = (Map.Entry)ite.next();

         for(Map.Entry<String, Integer> e1 : hatsList.entrySet()) {
            if (((String)e.getKey()).equals(e1.getKey())) {
               if ((Integer)e.getValue() - (Integer)e1.getValue() <= 0) {
                  ite.remove();
                  break;
               }

               temp.put(e.getKey(), (Integer)e.getValue() - (Integer)e1.getValue());
            }
         }
      }

      for(Map.Entry<String, Integer> e : temp.entrySet()) {
         origin.put(e.getKey(), e.getValue());
      }

      temp.clear();
      Iterator<Map.Entry<String, Integer>> ite1 = hatsList.entrySet().iterator();

      while(ite1.hasNext()) {
         Map.Entry<String, Integer> e = (Map.Entry)ite1.next();

         for(Map.Entry<String, Integer> e1 : destination.entrySet()) {
            if (((String)e.getKey()).equals(e1.getKey())) {
               temp.put(e1.getKey(), (Integer)e.getValue() + (Integer)e1.getValue());
               ite1.remove();
               break;
            }
         }
      }

      for(Map.Entry<String, Integer> e : temp.entrySet()) {
         destination.put(e.getKey(), e.getValue());
      }

      temp.clear();

      for(Map.Entry<String, Integer> e : hatsList.entrySet()) {
         destination.put(e.getKey(), e.getValue());
      }

   }

   public void removeItems(EntityPlayer origin, ArrayList<ItemStack> itemsList) {
      ArrayList<ItemStack> itemsListCopy = new ArrayList();

      for(ItemStack is : itemsList) {
         itemsListCopy.add(is.copy());
      }

      for(int i = origin.inventory.mainInventory.length - 1; i >= 0; --i) {
         ItemStack is = origin.inventory.mainInventory[i];
         if (is != null) {
            for(int j = itemsListCopy.size() - 1; j >= 0; --j) {
               ItemStack is1 = (ItemStack)itemsListCopy.get(j);
               if (is1.isItemEqual(is) && ItemStack.areItemStackTagsEqual(is, is1)) {
                  while(is.stackSize > 0 && is1.stackSize > 0) {
                     --is.stackSize;
                     --is1.stackSize;
                  }

                  if (is1.stackSize <= 0) {
                     itemsListCopy.remove(j);
                  }
               }
            }

            if (is.stackSize <= 0) {
               origin.inventory.mainInventory[i] = null;
            }

            origin.inventory.markDirty();
         }
      }

      for(ItemStack is : itemsListCopy) {
         for(int i = itemsList.size() - 1; i >= 0; --i) {
            ItemStack is1 = (ItemStack)itemsList.get(i);
            if (is1.isItemEqual(is) && ItemStack.areItemStackTagsEqual(is, is1)) {
               while(is.stackSize > 0 && is1.stackSize > 0) {
                  --is.stackSize;
                  --is1.stackSize;
               }

               if (is1.stackSize <= 0) {
                  itemsList.remove(i);
               }
            }
         }
      }

   }

   public void playerKilledEntity(EntityLivingBase living, EntityPlayer player) {
      String hat = (String)this.mobHats.get(living);
      RenderOnEntityHelper helper = HatHandler.getRenderHelper(living.getClass());
      if ((helper == null || helper.canUnlockHat(living)) && hat != null) {
         HatHandler.unlockHat(player, hat);
      }

      this.mobHats.remove(living);
   }

   public void playerDeath(EntityPlayer player) {
      NBTTagCompound persistentTag = player.getEntityData().getCompoundTag("PlayerPersisted");
      persistentTag.setString("Hats_unlocked", "");
      player.getEntityData().setTag("PlayerPersisted", persistentTag);
      CommonProxy var10000 = Hats.proxy;
      CommonProxy.playerWornHats.put(player.getCommandSenderName(), new HatInfo());
      PacketHandler.sendToPlayer(Hats.channels, new PacketPing(1, false), player);
      Hats.proxy.sendPlayerListOfWornHats(player, false, false);
   }

   public void updateNewKing(String newKing, EntityPlayer player, boolean send) {
      if (!Hats.config.getSessionString("currentKing").equalsIgnoreCase("") && !Hats.config.getSessionString("currentKing").equalsIgnoreCase(newKing)) {
         EntityPlayerMP oldKing = FMLCommonHandler.instance().getMinecraftServerInstance().getConfigurationManager().func_152612_a(Hats.config.getSessionString("currentKing"));
         if (oldKing != null) {
            this.playerDeath(oldKing);
         }

         CommonProxy var10000 = Hats.proxy;
         TreeMap<String, Integer> playerHatsList = CommonProxy.tickHandlerServer.getPlayerHatsList(Hats.config.getSessionString("currentKing"));
         var10000 = Hats.proxy;
         CommonProxy.tickHandlerServer.playerHats.put(Hats.config.getSessionString("currentKing"), null);
         var10000 = Hats.proxy;
         CommonProxy.tickHandlerServer.playerHats.put(newKing, playerHatsList);
      }

      Hats.config.updateSession("currentKing", newKing);
      if (send) {
         if (player != null) {
            if (player.getCommandSenderName().equalsIgnoreCase(Hats.config.getSessionString("currentKing"))) {
               StringBuilder sb = new StringBuilder();
               CommonProxy var12 = Hats.proxy;
               TreeMap<String, Integer> hats = (TreeMap)CommonProxy.tickHandlerServer.playerHats.get(newKing);
               if (hats != null) {
                  for(Map.Entry<String, Integer> e : hats.entrySet()) {
                     sb.append((String)e.getKey());
                     if ((Integer)e.getValue() != 1) {
                        sb.append(">" + e.getValue());
                     }

                     sb.append(":");
                  }
               }

               PacketHandler.sendToPlayer(Hats.channels, new PacketKingOfTheHatInfo(Hats.config.getSessionString("currentKing"), sb.toString().length() > 0 ? sb.toString().substring(0, sb.toString().length() - 1) : sb.toString()), player);
            } else {
               PacketHandler.sendToPlayer(Hats.channels, new PacketKingOfTheHatInfo(Hats.config.getSessionString("currentKing"), ""), player);
            }
         } else {
            PacketHandler.sendToAll(Hats.channels, new PacketKingOfTheHatInfo(Hats.config.getSessionString("currentKing"), ""));
         }
      }

   }

   public void initializeTrade(EntityPlayerMP player, EntityPlayerMP plyr) {
      if (player != null && plyr != null) {
         this.activeTrades.add((new TradeInfo(player, plyr)).initialize());
      }
   }

   public TreeMap<String, Integer> getPlayerHatsList(String player) {
      CommonProxy var10000 = Hats.proxy;
      TreeMap<String, Integer> playerHatsList = (TreeMap)CommonProxy.tickHandlerServer.playerHats.get(player);
      if (playerHatsList == null) {
         playerHatsList = new TreeMap();
         var10000 = Hats.proxy;
         CommonProxy.tickHandlerServer.playerHats.put(player, playerHatsList);
      }

      return playerHatsList;
   }
}
