package hats.common.packet;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import hats.client.gui.GuiTradeWindow;
import hats.common.Hats;
import hats.common.core.CommonProxy;
import hats.common.trade.TradeInfo;
import ichun.common.core.network.AbstractPacket;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;

public class PacketTradeOffers extends AbstractPacket {
   public TreeMap<String, Integer> tradeHats;
   public ArrayList<ItemStack> tradeItems;

   public PacketTradeOffers() {
   }

   public PacketTradeOffers(TreeMap<String, Integer> hats, ArrayList<ItemStack> items) {
      this.tradeHats = hats;
      this.tradeItems = items;
   }

   public void writeTo(ByteBuf buffer, Side side) {
      buffer.writeInt(this.tradeHats.size());

      for(Map.Entry<String, Integer> e : this.tradeHats.entrySet()) {
         ByteBufUtils.writeUTF8String(buffer, (String)e.getKey());
         buffer.writeInt((Integer)e.getValue());
      }

      buffer.writeInt(this.tradeItems.size());

      for(ItemStack is : this.tradeItems) {
         ByteBufUtils.writeTag(buffer, is.writeToNBT(new NBTTagCompound()));
      }

   }

   public void readFrom(ByteBuf buffer, Side side) {
      this.tradeHats = new TreeMap();
      this.tradeItems = new ArrayList();
      int hatCount = buffer.readInt();

      for(int i = 0; i < hatCount; ++i) {
         this.tradeHats.put(ByteBufUtils.readUTF8String(buffer), buffer.readInt());
      }

      int itemCount = buffer.readInt();

      for(int i = 0; i < itemCount; ++i) {
         ItemStack is = ItemStack.loadItemStackFromNBT(ByteBufUtils.readTag(buffer));
         if (is != null) {
            this.tradeItems.add(is);
         }
      }

   }

   public void execute(Side side, EntityPlayer player) {
      if (side.isServer()) {
         CommonProxy var10000 = Hats.proxy;

         for(TradeInfo ti : CommonProxy.tickHandlerServer.activeTrades) {
            if (ti.isPlayerInTrade(player)) {
               ti.receiveTradeInfo(this.tradeHats, this.tradeItems, (EntityPlayerMP)player);
               break;
            }
         }
      } else {
         this.handleClient(side, player);
      }

   }

   @SideOnly(Side.CLIENT)
   public void handleClient(Side side, EntityPlayer player) {
      if (Minecraft.getMinecraft().currentScreen instanceof GuiTradeWindow) {
         GuiTradeWindow trade = (GuiTradeWindow)Minecraft.getMinecraft().currentScreen;
         HashMap<String, Integer> oldHats = new HashMap(trade.theirHatsForTrade);
         ArrayList<ItemStack> oldItems = new ArrayList(trade.theirItemsForTrade);
         trade.theirHatsForTrade = this.tradeHats;
         trade.theirItemsForTrade = this.tradeItems;
         int tradeSize = oldItems.size();
         int hatsSize = oldHats.size();
         trade.theirCanScroll = trade.theirHatsForTrade.size() > 3 || trade.theirItemsForTrade.size() > 6;
         if (!trade.theirCanScroll) {
            trade.theirScrollProg = 0.0F;
         } else if (tradeSize == trade.theirItemsForTrade.size() || (trade.theirItemsForTrade.size() % 6 != 1 || tradeSize % 6 != 0) && (trade.theirItemsForTrade.size() % 6 != 0 || tradeSize % 6 != 1)) {
            if (hatsSize != trade.theirHatsForTrade.size() && (trade.theirHatsForTrade.size() % 3 == 1 && hatsSize % 3 == 0 || trade.theirHatsForTrade.size() % 3 == 0 && hatsSize % 3 == 1)) {
               float currentBoxes = (float)Math.ceil((double)((float)Math.max(hatsSize, 3) / 3.0F)) * 2.0F + (float)Math.ceil((double)((float)Math.max(trade.theirItemsForTrade.size(), 6) / 6.0F)) - 3.0F;
               if (currentBoxes > 0.0F) {
                  trade.theirScrollProg = MathHelper.clamp_float(trade.theirScrollProg * (trade.theirHatsForTrade.size() > hatsSize ? currentBoxes / (currentBoxes + 2.0F) : currentBoxes / (currentBoxes - 2.0F)), 0.0F, 1.0F);
               }
            }
         } else {
            float currentBoxes = (float)Math.ceil((double)((float)Math.max(trade.theirHatsForTrade.size(), 3) / 3.0F)) * 2.0F + (float)Math.ceil((double)((float)Math.max(tradeSize, 6) / 6.0F)) - 3.0F;
            if (currentBoxes > 0.0F) {
               trade.theirScrollProg = MathHelper.clamp_float(trade.theirScrollProg * (trade.theirItemsForTrade.size() > tradeSize ? currentBoxes / (currentBoxes + 1.0F) : currentBoxes / (currentBoxes - 1.0F)), 0.0F, 1.0F);
            }
         }
      }

   }
}
