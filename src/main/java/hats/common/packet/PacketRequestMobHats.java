package hats.common.packet;

import cpw.mods.fml.relauncher.Side;
import hats.common.Hats;
import hats.common.core.CommonProxy;
import ichun.common.core.network.AbstractPacket;
import ichun.common.core.network.PacketHandler;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

public class PacketRequestMobHats extends AbstractPacket {
   public ArrayList<Integer> entIds;

   public PacketRequestMobHats() {
   }

   public PacketRequestMobHats(ArrayList<Integer> list) {
      this.entIds = new ArrayList(list);
   }

   public void writeTo(ByteBuf buffer, Side side) {
      for(Integer i : this.entIds) {
         buffer.writeInt(i);
      }

      buffer.writeInt(-2);
   }

   public void readFrom(ByteBuf buffer, Side side) {
      this.entIds = new ArrayList();

      for(int id = buffer.readInt(); id != -2; id = buffer.readInt()) {
         this.entIds.add(id);
      }

   }

   public void execute(Side side, EntityPlayer player) {
      ArrayList<Integer> ids = new ArrayList();
      ArrayList<String> names = new ArrayList();

      for(Integer id : this.entIds) {
         Entity ent = player.worldObj.getEntityByID(id);
         if (ent instanceof EntityLivingBase) {
            CommonProxy var10000 = Hats.proxy;
            String hatName = (String)CommonProxy.tickHandlerServer.mobHats.get((EntityLivingBase)ent);
            if (hatName != null) {
               ids.add(id);
               names.add(hatName.trim());
            }
         }
      }

      ids.add(-2);
      PacketHandler.sendToPlayer(Hats.channels, new PacketMobHatsList(ids, names), player);
   }
}
