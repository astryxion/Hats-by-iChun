package hats.common.packet;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.relauncher.Side;
import hats.common.core.HatHandler;
import ichun.common.core.network.AbstractPacket;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayer;

public class PacketHatFragment extends AbstractPacket {
   public String hatName;
   public byte packetTotal;
   public byte packetNumber;
   public int fileSize;
   public byte[] data;

   public PacketHatFragment() {
   }

   public PacketHatFragment(String name, int pktTotal, int pktNum, int fSize, byte[] dataArray) {
      this.hatName = name;
      this.packetTotal = (byte)pktTotal;
      this.packetNumber = (byte)pktNum;
      this.fileSize = fSize;
      this.data = dataArray;
   }

   public void writeTo(ByteBuf buffer, Side side) {
      ByteBufUtils.writeUTF8String(buffer, this.hatName);
      buffer.writeByte(this.packetTotal);
      buffer.writeByte(this.packetNumber);
      buffer.writeInt(this.fileSize);
      buffer.writeBytes(this.data);
   }

   public void readFrom(ByteBuf buffer, Side side) {
      this.hatName = ByteBufUtils.readUTF8String(buffer);
      this.packetTotal = buffer.readByte();
      this.packetNumber = buffer.readByte();
      this.fileSize = buffer.readInt();
      this.data = new byte[this.fileSize];
      buffer.readBytes(this.data);
   }

   public void execute(Side side, EntityPlayer player) {
      HatHandler.receiveHatData(this.hatName, this.packetTotal, this.packetNumber, this.data, side.isServer() ? player : null, side.isServer());
   }
}
