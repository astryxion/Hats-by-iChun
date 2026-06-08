package hats.common.core;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import hats.api.RenderOnEntityHelper;
import hats.common.Hats;
import hats.common.packet.PacketHatFragment;
import hats.common.packet.PacketPing;
import hats.common.packet.PacketRequestHat;
import hats.common.packet.PacketString;
import ichun.common.core.network.PacketHandler;
import ichun.common.core.techne.TC2Info;
import ichun.common.core.util.MD5Checksum;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.MobSpawnerBaseLogic;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;

public class HatHandler {
   public static boolean reloadingHats;
   public static File hatsFolder;
   public static HashMap<String, ArrayList<String>> queuedHats = new HashMap();
   public static HashMap<String, ArrayList<byte[]>> hatParts = new HashMap();
   private static HashMap<File, String> hatNames = new HashMap();
   public static HashMap<String, File> checksums = new HashMap();
   public static HashMap<String, ArrayList<String>> categories = new HashMap();
   public static Random rand = new Random();
   public static Random hatGen = new Random();
   private static HashMap<Class<? extends TileEntity>, Boolean> mobSpawners = new HashMap();
   private static HashMap<Class<? extends TileEntity>, Field> mobSpawnerLogic = new HashMap();

   public static boolean isHatReadable(File file) {
      if (file.getName().endsWith(".tc2")) {
         return TabulaToTC2Converter.readHatModel(file) != null;
      } else {
         return false;
      }
   }

   public static boolean readHatFromFile(File file) {
      return readHatFromFile(file, false);
   }

   public static boolean readHatFromFile(File file, boolean category) {
      String md5 = MD5Checksum.getMD5Checksum(file);
      if (checksums.get(md5) == null) {
         checksums.put(md5, file);
         if (file.getName().endsWith(".tc2")) {
            TC2Info info = TabulaToTC2Converter.readHatModel(file);
            if (info == null) {
               Hats.console("Failed to load: " + file.getName() + " threw a generic exception! If no exception was printed, it's most likely the model has an invalid texture", true);
               return false;
            } else if (Hats.config.getInt("safeLoad") == 1 && info.tampered) {
               Hats.console("Rejecting " + file.getName() + "! It contains files which are not XML or PNG files!", true);
               return false;
            } else {
               Hats.proxy.loadHatFile(file);
               return true;
            }
         } else {
            return false;
         }
      } else if (!category) {
         Hats.console("Rejecting " + file.getName() + "! Identical to " + ((File)checksums.get(md5)).getName(), true);
         return true;
      } else {
         return false;
      }
   }

   public static int loadCategory(File dir) {
      int hatCount = 0;
      if (dir.isDirectory()) {
         ArrayList<String> hatsToLoad = new ArrayList();
         ArrayList<String> categoryHats = new ArrayList();
         File[] files = dir.listFiles();

         for(File file : files) {
            if (file.getName().endsWith(".tc2")) {
               String hatName = file.getName().substring(0, file.getName().length() - 4);
               hatsToLoad.add(hatName.toLowerCase());
               categoryHats.add(hatName);

               for(Map.Entry<File, String> e : getActualHatNamesMap().entrySet()) {
                  String hatEntryName = (String)e.getValue();

                  for(int i = hatsToLoad.size() - 1; i >= 0; --i) {
                     String hatCategoryEntryName = (String)hatsToLoad.get(i);
                     if (hatCategoryEntryName.equalsIgnoreCase(hatEntryName)) {
                        hatsToLoad.remove(i);
                        break;
                     }
                  }
               }

               if (!file.isDirectory() && readHatFromFile(file, true) && !dir.getName().equalsIgnoreCase("Favourites")) {
                  ++hatCount;
               }
            }
         }

         categories.put(dir.getName(), categoryHats);
      }

      return hatCount;
   }

   public static void deleteHat(String hatName, boolean disable) {
      deleteHat(hatsFolder, hatName, disable);
   }

   public static void deleteHat(File dir, String hatName, boolean disable) {
      File[] files = dir.listFiles();

      for(File file : files) {
         if (!file.isDirectory() && file.getName().equalsIgnoreCase(hatName + ".tc2")) {
            if (disable) {
               File disabledDir = new File(dir, "/Disabled");
               if (!disabledDir.exists()) {
                  disabledDir.mkdirs();
               }

               File disabledName = new File(disabledDir, hatName + ".tc2");
               if (disabledName.exists()) {
                  disabledName.delete();
               }

               if (!file.renameTo(disabledName)) {
                  Hats.console("Failed to disable hat: " + file.getName());
               }
            } else if (!file.delete()) {
               Hats.console("Failed to delete hat: " + file.getName());
            }
            break;
         }
      }

      files = dir.listFiles();

      for(File file : files) {
         if (file.isDirectory() && !file.getName().equalsIgnoreCase("Disabled")) {
            deleteHat(file, hatName, disable);
         }
      }

   }

   public static boolean isInFavourites(String hatName) {
      return isInCategory(hatName, "Favourites");
   }

   public static boolean isInCategory(String hatName, String category) {
      if (category.equalsIgnoreCase("Contributors")) {
         return false;
      } else {
         ArrayList<String> favs = (ArrayList)categories.get(category);
         if (favs != null) {
            for(String s : favs) {
               if (s.equalsIgnoreCase(hatName)) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   public static boolean isContributor(String hatName) {
      ArrayList<String> favs = (ArrayList)categories.get("Contributors");
      if (favs != null) {
         for(String s : favs) {
            if (s.equalsIgnoreCase(hatName)) {
               return true;
            }
         }
      }

      return false;
   }

   public static void addToCategory(String hatName, String category) {
      ArrayList<String> favs = (ArrayList)categories.get(category);
      if (favs != null) {
         boolean contained = false;

         for(int i = favs.size() - 1; i >= 0; --i) {
            String fav = (String)favs.get(i);
            if (fav.equalsIgnoreCase(hatName)) {
               contained = true;
               break;
            }
         }

         if (!contained) {
            for(Map.Entry<File, String> e : getHatNames().entrySet()) {
               if (hatName.toLowerCase().equalsIgnoreCase((String)e.getValue())) {
                  File favFile = new File(hatsFolder, "/" + category + "/" + hatName + ".tc2");
                  InputStream inStream = null;
                  OutputStream outStream = null;

                  try {
                     inStream = new FileInputStream((File)e.getKey());
                     outStream = new FileOutputStream(favFile);
                     byte[] buffer = new byte[1024];

                     int length;
                     while((length = inStream.read(buffer)) > 0) {
                        outStream.write(buffer, 0, length);
                     }
                  } catch (Exception var13) {
                  }

                  try {
                     if (inStream != null) {
                        inStream.close();
                     }
                  } catch (IOException var12) {
                  }

                  try {
                     if (outStream != null) {
                        outStream.close();
                     }
                  } catch (IOException var11) {
                  }

                  favs.add(hatName);
                  break;
               }
            }
         }
      }

   }

   public static void removeFromCategory(String hatName, String category) {
      ArrayList<String> favs = (ArrayList)categories.get(category);
      if (favs != null) {
         for(int i = favs.size() - 1; i >= 0; --i) {
            String fav = (String)favs.get(i);
            if (fav.equalsIgnoreCase(hatName)) {
               File favFile = new File(hatsFolder, "/" + category + "/" + hatName + ".tc2");
               File hatFile = new File(hatsFolder, hatName + ".tc2");
               if (!hatFile.exists()) {
                  favFile.renameTo(hatFile);
               } else {
                  favFile.delete();
               }

               favs.remove(i);
               break;
            }
         }
      }

   }

   public static void requestHat(String name, EntityPlayer player) {
      if (player != null) {
         PacketHandler.sendToPlayer(Hats.channels, new PacketRequestHat(name), player);
      } else {
         PacketHandler.sendToServer(Hats.channels, new PacketRequestHat(name));
      }

   }

   public static void receiveHatData(String hatName, byte packets, byte packetNumber, byte[] byteValues, EntityPlayer player, boolean isServer) {
      if (Hats.config.getInt("allowReceivingOfHats") == 1) {
         try {
            ArrayList<byte[]> byteArray = (ArrayList)hatParts.get(hatName);
            if (byteArray == null) {
               byteArray = new ArrayList();
               hatParts.put(hatName, byteArray);

               for(int i = 0; i < packets; ++i) {
                  byteArray.add(new byte[0]);
               }
            }

            byteArray.set(packetNumber, byteValues);
            boolean hasAllInfo = true;

            for(int i = 0; i < byteArray.size(); ++i) {
               byte[] byteList = (byte[])byteArray.get(i);
               if (byteList.length == 0) {
                  hasAllInfo = false;
               }
            }

            if (hasAllInfo) {
               File file = new File(hatsFolder, hatName + ".tc2");
               if (file.exists()) {
                  Hats.console(file.getName() + " already exists! Will not save.");
                  return;
               }

               FileOutputStream fis = new FileOutputStream(file);

               for(int i = 0; i < byteArray.size(); ++i) {
                  byte[] byteList = (byte[])byteArray.get(i);
                  fis.write(byteList);
               }

               fis.close();
               String md5 = MD5Checksum.getMD5Checksum(file);
               boolean newHat = checksums.get(md5) == null;
               if (readHatFromFile(file)) {
                  if (isServer) {
                     ArrayList<String> queuedLists = (ArrayList)queuedHats.get(hatName.toLowerCase());
                     if (queuedLists != null) {
                        queuedHats.remove(hatName);

                        for(String name : queuedLists) {
                           EntityPlayer player1 = FMLCommonHandler.instance().getMinecraftServerInstance().getConfigurationManager().func_152612_a(name);
                           if (player1 != null) {
                              sendHat(hatName, player1);
                           }
                        }
                     }

                     if (newHat) {
                        Hats.console("Received " + file.getName() + " from " + player.getCommandSenderName());
                     } else {
                        Hats.proxy.remap(file.getName().substring(0, file.getName().length() - 4).toLowerCase(), ((File)checksums.get(md5)).getName().substring(0, ((File)checksums.get(md5)).getName().length() - 4).toLowerCase());
                        Hats.console("Deleting " + file.getName() + " from " + (isServer ? player.getCommandSenderName() : "server") + "! Duplicate hat file with different name. Remapping hat to original file.", true);
                        if (!file.delete()) {
                           Hats.console("Failed to delete file! We're doomed!", true);
                        }

                        CommonProxy var10000 = Hats.proxy;
                        HatInfo info = (HatInfo)CommonProxy.playerWornHats.get(player.getCommandSenderName());
                        var10000 = Hats.proxy;
                        CommonProxy.playerWornHats.put(player.getCommandSenderName(), new HatInfo(((File)checksums.get(md5)).getName().substring(0, ((File)checksums.get(md5)).getName().length() - 4).toLowerCase(), info.colourR, info.colourG, info.colourB, info.alpha));
                     }

                     Hats.proxy.sendPlayerListOfWornHats(player, false);
                  } else {
                     CommonProxy var24 = Hats.proxy;
                     CommonProxy.tickHandlerClient.requestedHats.remove(hatName.toLowerCase());
                     if (newHat) {
                        Hats.console("Received " + file.getName() + " from server.");
                        repopulateHatsList();
                     } else {
                        Hats.proxy.remap(file.getName().substring(0, file.getName().length() - 4).toLowerCase(), ((File)checksums.get(md5)).getName().substring(0, ((File)checksums.get(md5)).getName().length() - 4).toLowerCase());
                        Hats.console("Deleting " + file.getName() + " from " + (isServer ? player.getCommandSenderName() : "server") + "! Duplicate hat file with different name. Remapping hat to original file.", true);
                        if (!file.delete()) {
                           Hats.console("Failed to delete file! We're doomed!", true);
                        }
                     }
                  }
               } else {
                  Hats.console("Deleting " + file.getName() + " from " + (isServer ? player.getCommandSenderName() : "server") + "! SafeLoad is on, and the Model file contains files which are not XML or PNG files.", true);
                  if (!file.delete()) {
                     Hats.console("Failed to delete file! We're doomed!", true);
                  }
               }
            }
         } catch (IOException var16) {
         }

      }
   }

   public static void sendHat(String hatName, EntityPlayer player) {
      if (Hats.config.getInt("allowSendingOfHats") == 1) {
         File file = null;

         for(Map.Entry<File, String> e : getHatNames().entrySet()) {
            if (((String)e.getValue()).equalsIgnoreCase(hatName)) {
               file = (File)e.getKey();
            }
         }

         if (file != null) {
            int fileSize = (int)file.length();
            if (fileSize > 250000) {
               Hats.console("Unable to send " + file.getName() + ". It is above the size limit!", true);
               return;
            }

            if (fileSize == 0) {
               Hats.console("Unable to send " + file.getName() + ". The file is empty!", true);
               return;
            }

            Hats.console("Sending " + file.getName() + " to " + (player == null ? "the server" : player.getCommandSenderName()));

            try {
               FileInputStream fis = new FileInputStream(file);
               String hatFullName = file.getName().substring(0, file.getName().length() - 4);
               int packetsToSend = (int)Math.ceil((double)((float)fileSize / 32000.0F));

               for(int packetCount = 0; fileSize > 0; fileSize -= 32000) {
                  byte[] fileBytes = new byte[fileSize > 32000 ? 32000 : fileSize];
                  fis.read(fileBytes);
                  if (player != null) {
                     PacketHandler.sendToPlayer(Hats.channels, new PacketHatFragment(hatFullName, packetsToSend, packetCount, fileSize > 32000 ? 32000 : fileSize, fileBytes), player);
                  } else {
                     PacketHandler.sendToServer(Hats.channels, new PacketHatFragment(hatFullName, packetsToSend, packetCount, fileSize > 32000 ? 32000 : fileSize, fileBytes));
                  }

                  ++packetCount;
               }

               fis.close();
            } catch (IOException var9) {
            }
         } else if (player != null) {
            ArrayList<String> queuedLists = (ArrayList)queuedHats.get(hatName.toLowerCase());
            if (queuedLists == null) {
               queuedLists = new ArrayList();
               queuedHats.put(hatName, queuedLists);
            }

            queuedLists.add(player.getCommandSenderName());
         }

      }
   }

   public static boolean hasHat(String name) {
      if (name.equalsIgnoreCase("")) {
         return true;
      } else {
         for(Map.Entry<File, String> e : getHatNames().entrySet()) {
            if (((String)e.getValue()).equalsIgnoreCase(name)) {
               return true;
            }
         }

         return false;
      }
   }

   public static String getHatStartingWith(String name) {
      for(Map.Entry<File, String> e : getHatNames().entrySet()) {
         if (((String)e.getValue()).toLowerCase().startsWith(name.toLowerCase())) {
            return (String)e.getValue();
         }
      }

      return name;
   }

   public static ArrayList<String> getAllHats() {
      ArrayList<String> hatList = new ArrayList();

      for(Map.Entry<File, String> e : getHatNames().entrySet()) {
         hatList.add(e.getValue());
      }

      return hatList;
   }

   public static ArrayList<String> getHatsWithWeightedContributors() {
      ArrayList<String> hatList = new ArrayList();

      for(Map.Entry<File, String> e : getHatNames().entrySet()) {
         if (!((String)e.getValue()).startsWith("(C)".toLowerCase()) || !(rand.nextFloat() > (float)Hats.config.getInt("useRandomContributorHats") / 100.0F)) {
            hatList.add(e.getValue());
         }
      }

      return hatList;
   }

   public static EnumChatFormatting getHatRarityColour(String hat) {
      if (Hats.config.getSessionInt("hatGenerationSeed") == 0) {
         return EnumChatFormatting.WHITE;
      } else {
         float rarity = getHatRarity(hat);
         if (rarity < 0.14285715F) {
            return EnumChatFormatting.AQUA;
         } else if (rarity < 0.2857143F) {
            return EnumChatFormatting.GOLD;
         } else if (rarity < 0.42857143F) {
            return EnumChatFormatting.YELLOW;
         } else if (rarity < 0.5714286F) {
            return EnumChatFormatting.LIGHT_PURPLE;
         } else if (rarity < 0.71428573F) {
            return EnumChatFormatting.BLUE;
         } else if (rarity < 0.85714287F) {
            return EnumChatFormatting.DARK_GREEN;
         } else {
            return rarity < 1.0F ? EnumChatFormatting.WHITE : EnumChatFormatting.WHITE;
         }
      }
   }

   public static float getHatRarity(String hatName) {
      hatGen.setSeed((long)Hats.config.getSessionInt("hatGenerationSeed"));
      int hash = Math.abs(hatName.toLowerCase().hashCode());
      int rand = hatGen.nextInt(hash);
      return (float)rand / (float)hash;
   }

   public static HatInfo getRandomHatFromList(ArrayList<String> list, boolean withRarity) {
      if (list.size() == 1) {
         return new HatInfo((String)list.get(0), 255, 255, 255, 255);
      } else if (list.size() == 0) {
         return new HatInfo();
      } else if (withRarity) {
         HatInfo hat = null;
         int triesPerPass = 500;
         float randAmp = 1.0F;
         int tries = 0;

         while(hat == null) {
            String hatName = (String)list.get(rand.nextInt(list.size()));
            float rarity = getHatRarity(hatName);
            if (rand.nextFloat() < rarity * randAmp) {
               hat = new HatInfo(hatName, 255, 255, 255, 255);
            }

            ++tries;
            if (tries >= 500) {
               tries = 0;
               randAmp += 0.05F;
            }
         }

         return hat;
      } else {
         return new HatInfo((String)list.get(rand.nextInt(list.size())), 255, 255, 255, 255);
      }
   }

   public static ArrayList<String> getAllHatNamesAsList() {
      ArrayList<String> hatNameList = new ArrayList();

      for(Map.Entry<File, String> e : getHatNames().entrySet()) {
         String name = ((File)e.getKey()).getName().substring(0, ((File)e.getKey()).getName().length() - 4);
         hatNameList.add(name);
      }

      Collections.sort(hatNameList);
      return hatNameList;
   }

   public static String[] getAllHatsAsArray() {
      ArrayList<String> hatNameList = getAllHatNamesAsList();
      String[] hatNameArray = new String[hatNameList.size()];
      hatNameList.toArray(hatNameArray);
      return hatNameArray;
   }

   public static void unlockHat(EntityPlayer player, String hat) {
      if (player != null && hat != null && !hat.isEmpty()) {
         CommonProxy var10000 = Hats.proxy;
         TreeMap<String, Integer> hats = CommonProxy.tickHandlerServer.getPlayerHatsList(player.getCommandSenderName());

         for(Map.Entry<File, String> e : getHatNames().entrySet()) {
            String name = ((File)e.getKey()).getName().substring(0, ((File)e.getKey()).getName().length() - 4);
            if (name.equalsIgnoreCase(hat)) {
               Integer hatCount = (Integer)hats.get(name);
               if (hatCount == null) {
                  hatCount = 1;
                  hats.put(name, hatCount);
               } else {
                  hats.put(name, hatCount + 1);
               }

               StringBuilder sb = new StringBuilder();

               for(Map.Entry<String, Integer> e1 : hats.entrySet()) {
                  String hatName = getNameForHat((String)e1.getKey());
                  sb.append(hatName);
                  if ((Integer)e1.getValue() > 1) {
                     sb.append(">" + e1.getValue());
                  }

                  sb.append(":");
               }

               NBTTagCompound persistentTag = player.getEntityData().getCompoundTag("PlayerPersisted");
               persistentTag.setString("Hats_unlocked", sb.toString().length() > 0 ? sb.toString().substring(0, sb.toString().length() - 1) : sb.toString());
               player.getEntityData().setTag("PlayerPersisted", persistentTag);
               PacketHandler.sendToPlayer(Hats.channels, new PacketString(0, name), player);
               break;
            }
         }

      }
   }

   public static String getNameForHat(String hat) {
      for(Map.Entry<File, String> e2 : getHatNames().entrySet()) {
         if (((String)e2.getValue()).equalsIgnoreCase(hat)) {
            return ((File)e2.getKey()).getName().substring(0, ((File)e2.getKey()).getName().length() - 4);
         }
      }

      return hat;
   }

   @SideOnly(Side.CLIENT)
   public static void reloadAndOpenGui() {
      repopulateHatsList();
      if (Hats.config.getSessionInt("playerHatsMode") == 3) {
         PacketHandler.sendToServer(Hats.channels, new PacketPing(0, false));
      } else if (Hats.config.getSessionInt("playerHatsMode") != 2) {
         Hats.proxy.openHatsGui();
      }

   }

   @SideOnly(Side.CLIENT)
   public static void repopulateHatsList() {
      CommonProxy var10000 = Hats.proxy;
      CommonProxy.tickHandlerClient.availableHats.clear();

      for(Map.Entry<File, String> e : getHatNames().entrySet()) {
         var10000 = Hats.proxy;
         CommonProxy.tickHandlerClient.availableHats.put(((File)e.getKey()).getName().substring(0, ((File)e.getKey()).getName().length() - 4), 1);
      }

   }

   @SideOnly(Side.CLIENT)
   public static void populateHatsList(String s) {
      CommonProxy var10000 = Hats.proxy;
      CommonProxy.tickHandlerClient.availableHats.clear();
      String[] split = s.split(":");

      for(String hatNameWithCount : split) {
         String[] hatNameAndCount = hatNameWithCount.split(">");
         if (!hatNameAndCount[0].trim().isEmpty()) {
            try {
               var10000 = Hats.proxy;
               CommonProxy.tickHandlerClient.availableHats.put(hatNameAndCount[0].trim(), hatNameAndCount.length == 1 ? 1 : Integer.parseInt(hatNameAndCount[1]));
            } catch (Exception var8) {
               var10000 = Hats.proxy;
               CommonProxy.tickHandlerClient.availableHats.put(hatNameAndCount[0].trim(), 1);
            }
         }
      }

      for(Map.Entry<File, String> e : getHatNames().entrySet()) {
         String name = ((File)e.getKey()).getName().substring(0, ((File)e.getKey()).getName().length() - 4);
         if (isPlayersContributorHat(name, Minecraft.getMinecraft().thePlayer.getCommandSenderName())) {
            var10000 = Hats.proxy;
            HashMap var15 = CommonProxy.tickHandlerClient.availableHats;
            CommonProxy var10002 = Hats.proxy;
            int var17;
            if (CommonProxy.tickHandlerClient.availableHats.get(name) == null) {
               var17 = 1;
            } else {
               CommonProxy var18 = Hats.proxy;
               var17 = (Integer)CommonProxy.tickHandlerClient.availableHats.get(name) + 1;
            }

            var15.put(name, var17);
         }
      }

      var10000 = Hats.proxy;
      CommonProxy var10003 = Hats.proxy;
      CommonProxy.tickHandlerClient.serverHats = new HashMap(CommonProxy.tickHandlerClient.availableHats);
   }

   public static boolean isPlayersContributorHat(String hatName, String playerName) {
      return hatName.toLowerCase().startsWith("(c)") && hatName.toLowerCase().contains(playerName.toLowerCase()) || hatName.equalsIgnoreCase("(C) iChun") && playerName.equalsIgnoreCase("ohaiiChun") || hatName.equalsIgnoreCase("(C) Mr. Haz") && playerName.equalsIgnoreCase("damien95") || hatName.equalsIgnoreCase("(C) Fridgeboy") && playerName.equalsIgnoreCase("lacsap32");
   }

   public static boolean canMobHat(EntityLivingBase ent) {
      return !ent.isDead && !ent.isChild() && getRenderHelper(ent.getClass()) != null && getRenderHelper(ent.getClass()).canWearHat(ent);
   }

   public static RenderOnEntityHelper getRenderHelper(Class clz) {
      if (EntityLivingBase.class.isAssignableFrom(clz) && clz != EntityLivingBase.class) {
         RenderOnEntityHelper helper = (RenderOnEntityHelper)CommonProxy.renderHelpers.get(clz);
         return helper == null ? getRenderHelper(clz.getSuperclass()) : helper;
      } else {
         return null;
      }
   }

   public static boolean isMobSpawner(Class clz, Class callingClz) {
      if (!TileEntity.class.isAssignableFrom(clz)) {
         return false;
      } else {
         Boolean bool = (Boolean)mobSpawners.get(clz);
         if (bool == null) {
            try {
               Field[] fields = clz.getDeclaredFields();

               for(Field field : fields) {
                  field.setAccessible(true);
                  if (MobSpawnerBaseLogic.class.isAssignableFrom(field.getType())) {
                     bool = true;
                     mobSpawnerLogic.put(callingClz, field);
                     mobSpawners.put(callingClz, bool);
                     break;
                  }
               }

               if (bool == null) {
                  bool = clz.getSuperclass() == TileEntity.class ? false : isMobSpawner(clz.getSuperclass(), callingClz);
                  mobSpawners.put(callingClz, bool);
               }
            } catch (Throwable var8) {
               bool = false;
               mobSpawners.put(callingClz, bool);
            }
         }

         return bool;
      }
   }

   public static MobSpawnerBaseLogic getMobSpawnerLogic(Class<? extends TileEntity> clz, TileEntity instance) {
      try {
         Field field = (Field)mobSpawnerLogic.get(clz);
         if (field != null) {
            field.setAccessible(true);
            Object obj = field.get(instance);
            if (obj instanceof MobSpawnerBaseLogic) {
               return (MobSpawnerBaseLogic)obj;
            }
         }
      } catch (Exception var4) {
      }

      return null;
   }

   public static HashMap<File, String> getHatNames() {
      return reloadingHats ? new HashMap() : hatNames;
   }

   public static HashMap<File, String> getActualHatNamesMap() {
      return hatNames;
   }
}
