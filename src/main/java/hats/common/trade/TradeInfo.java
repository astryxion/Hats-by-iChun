package hats.common.trade;

import hats.common.Hats;
import hats.common.packet.PacketString;
import hats.common.packet.PacketTradeOffers;
import hats.common.packet.PacketTradeReadyInfo;
import ichun.common.core.network.PacketHandler;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

public class TradeInfo {
   public final EntityPlayer trader1;
   public final EntityPlayer trader2;
   public boolean ready1;
   public boolean ready2;
   public boolean trade1;
   public boolean trade2;
   public TreeMap<String, Integer> trader1Hats = new TreeMap();
   public ArrayList<ItemStack> trader1Items = new ArrayList();
   public TreeMap<String, Integer> trader2Hats = new TreeMap();
   public ArrayList<ItemStack> trader2Items = new ArrayList();
   public boolean terminate;

   public TradeInfo(EntityPlayer t1, EntityPlayer t2) {
      this.trader1 = t1;
      this.trader2 = t2;
   }

   public TradeInfo initialize() {
      PacketHandler.sendToPlayer(Hats.channels, new PacketString(3, this.trader1.getCommandSenderName()), this.trader2);
      PacketHandler.sendToPlayer(Hats.channels, new PacketString(3, this.trader2.getCommandSenderName()), this.trader1);
      return this;
   }

   public void update() {
      boolean trader1Alive = this.trader1.isEntityAlive();
      boolean trader2Alive = this.trader2.isEntityAlive();
      boolean distanceCheck = (double)this.trader1.getDistanceToEntity(this.trader2) < (double)16.0F;
      boolean clearSpaceCheck = this.trader1.canEntityBeSeen(this.trader2);
      boolean sameDimension = this.trader1.dimension == this.trader2.dimension;
      if (!trader1Alive || !trader2Alive || !distanceCheck || !clearSpaceCheck || !sameDimension) {
         this.terminate(trader1Alive && trader2Alive ? (!distanceCheck ? 1 : (!clearSpaceCheck ? 2 : 4)) : 0, !trader1Alive ? this.trader1 : (!trader2Alive ? this.trader2 : null));
      }

   }

   public void terminate(int reason, EntityPlayer terminator) {
      this.terminate = true;
      switch (reason) {
         case 0:
            this.sendTradeMessage(StatCollector.translateToLocal("hats.trade.terminatePrefix") + " " + StatCollector.translateToLocalFormatted("hats.trade.terminate1", new Object[]{StatCollector.translateToLocal("hats.trade.you")}), terminator);
            this.sendTradeMessage(StatCollector.translateToLocal("hats.trade.terminatePrefix") + " " + StatCollector.translateToLocalFormatted("hats.trade.terminate1", new Object[]{terminator.getCommandSenderName()}), this.getOtherPlayer(terminator));
            break;
         case 1:
            this.sendTradeMessage(StatCollector.translateToLocal("hats.trade.terminatePrefix") + " " + StatCollector.translateToLocalFormatted("hats.trade.terminate2", new Object[]{this.trader2.getCommandSenderName()}), this.trader1);
            this.sendTradeMessage(StatCollector.translateToLocal("hats.trade.terminatePrefix") + " " + StatCollector.translateToLocalFormatted("hats.trade.terminate2", new Object[]{this.trader1.getCommandSenderName()}), this.trader2);
            break;
         case 2:
            this.sendTradeMessage(StatCollector.translateToLocal("hats.trade.terminatePrefix") + " " + StatCollector.translateToLocal("hats.trade.terminate3"), this.trader1, this.trader2);
            break;
         case 3:
            this.sendTradeMessage(StatCollector.translateToLocal("hats.trade.terminatePrefix") + " " + StatCollector.translateToLocalFormatted("hats.trade.terminate4", new Object[]{terminator.getCommandSenderName()}), this.getOtherPlayer(terminator));
            break;
         case 4:
            this.sendTradeMessage(StatCollector.translateToLocal("hats.trade.terminatePrefix") + " " + StatCollector.translateToLocalFormatted("hats.trade.terminate5", new Object[]{this.trader2.getCommandSenderName()}), this.trader1);
            this.sendTradeMessage(StatCollector.translateToLocal("hats.trade.terminatePrefix") + " " + StatCollector.translateToLocalFormatted("hats.trade.terminate5", new Object[]{this.trader1.getCommandSenderName()}), this.trader2);
      }

   }

   public void sendTradeMessage(String message, EntityPlayer... players) {
      for(EntityPlayer player : players) {
         PacketHandler.sendToPlayer(Hats.channels, new PacketString(2, message), player);
      }

   }

   public void sendReadyInfo() {
      PacketHandler.sendToPlayer(Hats.channels, new PacketTradeReadyInfo(this.trader1.getCommandSenderName(), this.ready1, this.trader2.getCommandSenderName(), this.ready2), this.trader1);
      PacketHandler.sendToPlayer(Hats.channels, new PacketTradeReadyInfo(this.trader1.getCommandSenderName(), this.ready1, this.trader2.getCommandSenderName(), this.ready2), this.trader2);
   }

   public EntityPlayer getOtherPlayer(EntityPlayer player) {
      return player == this.trader1 ? this.trader2 : this.trader1;
   }

   public boolean isPlayerInTrade(EntityPlayer player) {
      return this.trader1 == player || this.trader2 == player;
   }

   public void receiveTradeInfo(TreeMap<String, Integer> hats, ArrayList<ItemStack> items, EntityPlayerMP player) {
      PacketHandler.sendToPlayer(Hats.channels, new PacketTradeOffers(hats, items), this.getOtherPlayer(player));
      TreeMap<String, Integer> newHats = new TreeMap(hats);
      ArrayList<ItemStack> newItems = new ArrayList(items);
      EntityPlayer player1;
      EntityPlayer player2;
      TreeMap<String, Integer> oldHats;
      ArrayList<ItemStack> oldItems;
      if (player == this.trader1) {
         player1 = this.trader1;
         player2 = this.trader2;
         oldHats = new TreeMap(this.trader1Hats);
         oldItems = new ArrayList(this.trader1Items);
         this.trader1Hats = hats;
         this.trader1Items = items;
      } else {
         player1 = this.trader2;
         player2 = this.trader1;
         oldHats = new TreeMap(this.trader2Hats);
         oldItems = new ArrayList(this.trader2Items);
         this.trader2Hats = hats;
         this.trader2Items = items;
      }

      Iterator<Map.Entry<String, Integer>> ite = newHats.entrySet().iterator();

      while(ite.hasNext()) {
         Map.Entry<String, Integer> e = (Map.Entry)ite.next();

         for(Map.Entry<String, Integer> e1 : oldHats.entrySet()) {
            if (((String)e.getKey()).equals(e1.getKey())) {
               e.setValue((Integer)e.getValue() - (Integer)e1.getValue());
               if ((Integer)e.getValue() <= 0) {
                  ite.remove();
                  break;
               }
            }
         }
      }

      for(ItemStack is : oldItems) {
         for(int i = newItems.size() - 1; i >= 0; --i) {
            if (ItemStack.areItemStacksEqual((ItemStack)newItems.get(i), is)) {
               newItems.remove(i);
               break;
            }
         }
      }

      Iterator<Map.Entry<String, Integer>> ite1 = oldHats.entrySet().iterator();

      while(ite1.hasNext()) {
         Map.Entry<String, Integer> e = (Map.Entry)ite1.next();

         for(Map.Entry<String, Integer> e1 : hats.entrySet()) {
            if (((String)e.getKey()).equals(e1.getKey())) {
               e.setValue((Integer)e.getValue() - (Integer)e1.getValue());
               if ((Integer)e.getValue() <= 0) {
                  ite1.remove();
                  break;
               }
            }
         }
      }

      for(ItemStack is : items) {
         for(int i = oldItems.size() - 1; i >= 0; --i) {
            if (ItemStack.areItemStacksEqual((ItemStack)oldItems.get(i), is)) {
               oldItems.remove(i);
               break;
            }
         }
      }

      for(int i = oldItems.size() - 1; i >= 0; --i) {
         for(int j = newItems.size() - 1; j >= 0; --j) {
            ItemStack oldStack = (ItemStack)oldItems.get(i);
            ItemStack newStack = (ItemStack)newItems.get(j);
            if (oldStack.isItemEqual(newStack) && ItemStack.areItemStackTagsEqual(oldStack, newStack)) {
               int difference = oldStack.stackSize - newStack.stackSize;
               oldItems.remove(i);
               newItems.remove(j);
               if (difference < 0) {
                  ItemStack is = newStack.copy();
                  is.stackSize = Math.abs(difference);
                  newItems.add(j, is);
               } else {
                  ItemStack is = oldStack.copy();
                  is.stackSize = Math.abs(difference);
                  oldItems.add(i, is);
               }
            }
         }
      }

      for(Map.Entry<String, Integer> e : oldHats.entrySet()) {
         this.sendTradeMessage(StatCollector.translateToLocal("hats.trade.you") + " " + StatCollector.translateToLocal("hats.trade.removed") + " " + EnumChatFormatting.WHITE.toString() + (String)e.getKey(), player1);
         this.sendTradeMessage(player1.getCommandSenderName() + " " + StatCollector.translateToLocal("hats.trade.removed") + " " + EnumChatFormatting.WHITE.toString() + (String)e.getKey(), player2);
      }

      for(ItemStack is : oldItems) {
         this.sendTradeMessage(StatCollector.translateToLocal("hats.trade.you") + " " + StatCollector.translateToLocal("hats.trade.removed") + " " + EnumChatFormatting.WHITE.toString() + is.stackSize + " " + is.getDisplayName(), player1);
         this.sendTradeMessage(player1.getCommandSenderName() + " " + StatCollector.translateToLocal("hats.trade.removed") + " " + EnumChatFormatting.WHITE.toString() + is.stackSize + " " + is.getDisplayName(), player2);
      }

      for(Map.Entry<String, Integer> e : newHats.entrySet()) {
         this.sendTradeMessage(StatCollector.translateToLocal("hats.trade.you") + " " + StatCollector.translateToLocal("hats.trade.added") + " " + EnumChatFormatting.WHITE.toString() + (String)e.getKey(), player1);
         this.sendTradeMessage(player1.getCommandSenderName() + " " + StatCollector.translateToLocal("hats.trade.added") + " " + EnumChatFormatting.WHITE.toString() + (String)e.getKey(), player2);
      }

      for(ItemStack is : newItems) {
         this.sendTradeMessage(StatCollector.translateToLocal("hats.trade.you") + " " + StatCollector.translateToLocal("hats.trade.added") + " " + EnumChatFormatting.WHITE.toString() + is.stackSize + " " + is.getDisplayName(), player1);
         this.sendTradeMessage(player1.getCommandSenderName() + " " + StatCollector.translateToLocal("hats.trade.added") + " " + EnumChatFormatting.WHITE.toString() + is.stackSize + " " + is.getDisplayName(), player2);
      }

      this.resetReady();
   }

   public void resetReady() {
      this.toggleReadyTrader1(false);
      this.toggleReadyTrader2(false);
   }

   public void toggleReadyTrader1(boolean shouldReady) {
      if (!shouldReady && this.ready1) {
         this.sendTradeMessage(StatCollector.translateToLocal("hats.trade.notReady"), this.trader1);
         this.sendTradeMessage(StatCollector.translateToLocalFormatted("hats.trade.notReadyThem", new Object[]{this.trader1.getCommandSenderName()}), this.trader2);
         this.ready1 = false;
         this.trade1 = this.trade2 = false;
         this.sendReadyInfo();
      } else if (shouldReady && !this.ready1) {
         this.sendTradeMessage(StatCollector.translateToLocal("hats.trade.ready"), this.trader1);
         this.sendTradeMessage(StatCollector.translateToLocalFormatted("hats.trade.readyThem", new Object[]{this.trader1.getCommandSenderName()}), this.trader2);
         this.ready1 = true;
         this.sendReadyInfo();
      }

   }

   public void toggleReadyTrader2(boolean shouldReady) {
      if (!shouldReady && this.ready2) {
         this.sendTradeMessage(StatCollector.translateToLocal("hats.trade.notReady"), this.trader2);
         this.sendTradeMessage(StatCollector.translateToLocalFormatted("hats.trade.notReadyThem", new Object[]{this.trader2.getCommandSenderName()}), this.trader1);
         this.ready2 = false;
         this.trade1 = this.trade2 = false;
         this.sendReadyInfo();
      } else if (shouldReady && !this.ready2) {
         this.sendTradeMessage(StatCollector.translateToLocal("hats.trade.ready"), this.trader2);
         this.sendTradeMessage(StatCollector.translateToLocalFormatted("hats.trade.readyThem", new Object[]{this.trader2.getCommandSenderName()}), this.trader1);
         this.ready2 = true;
         this.sendReadyInfo();
      }

   }
}
