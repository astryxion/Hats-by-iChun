package hats.common.thread;

import hats.common.Hats;
import hats.common.core.HatHandler;
import ichun.common.core.techne.TC2Info;
import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLConnection;

public class ThreadHatsReader extends Thread {
   public final File hatsFolder;
   public final boolean shouldDownload;
   public final boolean loadGuiOnEnd;

   public ThreadHatsReader(File hatsFolder, boolean shouldDownload, boolean loadGuiOnEnd) {
      this.hatsFolder = hatsFolder;
      this.shouldDownload = shouldDownload;
      this.loadGuiOnEnd = loadGuiOnEnd;
      this.setName("Hats Download/Read Hats Thread");
      this.setDaemon(true);
   }

   public void run() {
      if (this.shouldDownload) {
         int hatExtracted = this.extractBundledHats();
         if (hatExtracted != 0) {
            Hats.console("Extracted " + hatExtracted + " bundled hats from mod jar");
         }
      }

      int hatCount = 0;
      HatHandler.reloadingHats = true;
      Hats.proxy.clearAllHats();
      File fav = new File(this.hatsFolder, "/Favourites");
      if (!fav.exists()) {
         fav.mkdirs();
      }

      File[] favs = fav.listFiles();

      for(File file : favs) {
         if (!file.isDirectory() && (file.getName().endsWith(".tcn") || file.getName().endsWith(".tc2"))) {
            File hat = new File(this.hatsFolder, file.getName());
            if (!hat.exists()) {
               InputStream inStream = null;
               OutputStream outStream = null;

               try {
                  inStream = new FileInputStream(file);
                  outStream = new FileOutputStream(hat);
                  byte[] buffer = new byte[1024];

                  int length;
                  while((length = inStream.read(buffer)) > 0) {
                     outStream.write(buffer, 0, length);
                  }
               } catch (Exception var18) {
               }

               try {
                  if (inStream != null) {
                     inStream.close();
                  }
               } catch (IOException var17) {
               }

               try {
                  if (outStream != null) {
                     outStream.close();
                  }
               } catch (IOException var16) {
               }
            }
         }
      }

      int convertCount = this.convertFolderToTC2(this.hatsFolder);
      if (convertCount != 0) {
         Hats.console("Converted " + convertCount + (convertCount == 1 ? " hat" : " hats") + " from Techne 1 format to Techne 2 format.");
      }

      File[] files = this.hatsFolder.listFiles();

      for(File file : files) {
         if (!file.isDirectory() && HatHandler.readHatFromFile(file)) {
            ++hatCount;
         }
      }

      int contribHats = 0;

      for(File file : files) {
         if (file.isDirectory() && !file.getName().equalsIgnoreCase("Disabled")) {
            if (file.getName().equalsIgnoreCase("Contributors")) {
               contribHats += HatHandler.loadCategory(file);
               hatCount += contribHats;
            } else {
               hatCount += HatHandler.loadCategory(file);
            }
         }
      }

      Hats.console((this.loadGuiOnEnd ? "Reloaded " : "Loaded ") + Integer.toString(hatCount) + (hatCount == 1 ? " hat" : " hats. " + contribHats + " are contributor hats."));
      if (this.loadGuiOnEnd) {
         HatHandler.reloadAndOpenGui();
      }

      HatHandler.reloadingHats = false;
   }

   private int convertFolderToTC2(File folder) {
      int converted = 0;
      File[] files = folder.listFiles();

      for(File file : files) {
         if (file.isDirectory()) {
            converted += this.convertFolderToTC2(file);
         } else if (file.getName().endsWith(".tcn")) {
            TC2Info info = TC2Info.readTechneFile(file);
            if (info != null) {
               info.saveAsFile(new File(file.getParentFile(), file.getName().substring(0, file.getName().length() - 1) + "2"), true);
               file.delete();
               ++converted;
            }
         }
      }

      return converted;
   }

   private int extractBundledHats() {
      int extracted = 0;
      InputStream manifestStream = Hats.class.getClassLoader().getResourceAsStream("assets/hats/bundled/manifest.txt");
      if (manifestStream == null) {
         return 0;
      } else {
         BufferedReader reader = null;

         try {
            reader = new BufferedReader(new InputStreamReader(manifestStream, "UTF-8"));

            String line;
            while((line = reader.readLine()) != null) {
               line = line.trim();
               if (!line.isEmpty()) {
                  File dest = new File(this.hatsFolder, line);
                  if (!dest.exists()) {
                     InputStream in = Hats.class.getClassLoader().getResourceAsStream("assets/hats/bundled/" + line);
                     if (in != null) {
                        if (!dest.getParentFile().exists()) {
                           dest.getParentFile().mkdirs();
                        }

                        OutputStream out = null;

                        try {
                           out = new FileOutputStream(dest);
                           byte[] buffer = new byte[4096];

                           int len;
                           while((len = in.read(buffer)) > 0) {
                              out.write(buffer, 0, len);
                           }

                           ++extracted;
                        } finally {
                           try {
                              in.close();
                           } catch (IOException var19) {
                           }

                           if (out != null) {
                              try {
                                 out.close();
                              } catch (IOException var18) {
                              }
                           }
                        }
                     }
                  }
               }
            }
         } catch (Exception e) {
            e.printStackTrace();
         } finally {
            if (reader != null) {
               try {
                  reader.close();
               } catch (IOException var17) {
               }
            }
         }

         return extracted;
      }
   }

   public boolean downloadResource(URL par1URL, File par2File, long size) throws IOException {
      if (par2File.exists()) {
         if (par2File.length() == size || HatHandler.isHatReadable(par2File)) {
            return false;
         }
      } else if (!par2File.getParentFile().exists()) {
         par2File.getParentFile().mkdirs();
      }

      byte[] var5 = new byte[4096];
      URLConnection con = par1URL.openConnection();
      con.setConnectTimeout(15000);
      con.setReadTimeout(15000);
      DataInputStream var6 = new DataInputStream(con.getInputStream());
      DataOutputStream var7 = new DataOutputStream(new FileOutputStream(par2File));
      boolean var8 = false;

      int var9;
      while((var9 = var6.read(var5)) >= 0) {
         var7.write(var5, 0, var9);
      }

      var6.close();
      var7.close();
      return true;
   }
}
