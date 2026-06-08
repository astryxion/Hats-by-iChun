package hats.client.gui;

import hats.client.core.HatInfoClient;
import hats.client.render.HatRendererHelper;
import hats.common.Hats;
import hats.common.core.CommonProxy;
import hats.common.core.HatHandler;
import hats.common.entity.EntityHat;
import hats.common.packet.PacketPing;
import hats.common.packet.PacketString;
import hats.common.packet.PacketTradeOffers;
import ichun.client.gui.GuiSlider;
import ichun.client.gui.ISlider;
import ichun.client.render.RendererHelper;
import ichun.common.core.network.PacketHandler;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

public class GuiTradeWindow extends GuiScreen implements ISlider {
   public static final ResourceLocation texIcons = new ResourceLocation("hats", "textures/gui/icons.png");
   public static final ResourceLocation texTradeWindow = new ResourceLocation("hats", "textures/gui/tradewindow.png");
   private final int ID_TOGGLE_HATINV = 1;
   private final int ID_SLIDER_INV = 2;
   private final int ID_MAKE_READY = 3;
   private final int ID_MAKE_TRADE = 4;
   protected int xSize = 256;
   protected int ySize = 230;
   public float mouseX;
   public float mouseY;
   protected int guiLeft;
   protected int guiTop;
   public ArrayList<ItemStack> items;
   public TreeMap<String, Integer> hats;
   public ArrayList<ItemStack> ourItemsForTrade;
   public TreeMap<String, Integer> ourHatsForTrade;
   public ArrayList<ItemStack> theirItemsForTrade;
   public TreeMap<String, Integer> theirHatsForTrade;
   public ItemStack grabbedStack;
   public int hatSlots = 3;
   public int invSlots = 12;
   public double sliderProg = (double)0.0F;
   public RenderItem itemRenderer = new RenderItem();
   public boolean selfCanScroll = false;
   public boolean theirCanScroll = false;
   public boolean selfIsScrolling = false;
   public boolean theirIsScrolling = false;
   public float selfScrollProg;
   public float theirScrollProg;
   public boolean selfReady;
   public boolean theirReady;
   public String lastClicked = "";
   public int clickTimeout;
   public Minecraft mc;
   public boolean showInv;
   public long rotationalClock;
   public String trader;
   public GuiTextField searchBar;
   public GuiTextField chatBar;
   public ArrayList<String> chatMessages;
   public float chatScroll;
   public boolean chatScrolling;
   public boolean updateOffers;
   public boolean pointOfNoReturn;
   public boolean clickedMakeTrade;

   public GuiTradeWindow(String trader1) {
      this.trader = trader1;
      this.mc = Minecraft.getMinecraft();
      this.showInv = false;
      this.items = new ArrayList();
      CommonProxy var10003 = Hats.proxy;
      this.hats = new TreeMap(CommonProxy.tickHandlerClient.availableHats);
      this.invSlots = 0;

      for(ItemStack is : this.mc.thePlayer.inventory.mainInventory) {
         if (is != null) {
            this.items.add(is.copy());
            ++this.invSlots;
         }
      }

      if (this.invSlots < 12) {
         this.invSlots = 12;
      }

      CommonProxy var10000 = Hats.proxy;
      EntityHat hatEnt = (EntityHat)CommonProxy.tickHandlerClient.hats.get(this.mc.thePlayer.getCommandSenderName());
      this.hatSlots = 0;
      Iterator<Map.Entry<String, Integer>> ite = this.hats.entrySet().iterator();

      while(ite.hasNext()) {
         Map.Entry<String, Integer> e = (Map.Entry)ite.next();
         if (HatHandler.isPlayersContributorHat((String)e.getKey(), this.mc.thePlayer.getCommandSenderName()) || hatEnt != null && ((String)e.getKey()).equalsIgnoreCase(hatEnt.info.hatName)) {
            e.setValue((Integer)e.getValue() - 1);
            if ((Integer)e.getValue() <= 0) {
               ite.remove();
            } else {
               ++this.hatSlots;
            }
         } else {
            ++this.hatSlots;
         }
      }

      if (this.hatSlots < 3) {
         this.hatSlots = 3;
      }

      this.ourItemsForTrade = new ArrayList();
      this.ourHatsForTrade = new TreeMap();
      this.theirItemsForTrade = new ArrayList();
      this.theirHatsForTrade = new TreeMap();
      this.chatMessages = new ArrayList();
   }

   public void initGui() {
      Keyboard.enableRepeatEvents(true);
      this.rotationalClock = Minecraft.getSystemTime();
      this.guiLeft = (this.width - this.xSize) / 2;
      this.guiTop = (this.height - this.ySize) / 2;
      this.buttonList.clear();
      this.buttonList.add(new GuiButton(1, this.guiLeft + 6, this.guiTop + 6, 108, 20, this.showInv ? StatCollector.translateToLocal("hats.trade.yourInventory") : StatCollector.translateToLocal("hats.trade.yourHats")));
      this.buttonList.add(new GuiSlider(2, this.guiLeft + 6, this.guiTop + 65, 108, "", "", (double)0.0F, (double)1.0F, this.sliderProg, false, false, this));
      this.buttonList.add(new GuiButton(3, this.guiLeft + 128, this.guiTop + 77, 120, 20, ""));
      this.buttonList.add(new GuiButton(4, this.guiLeft + 148, this.guiTop + this.ySize - 32, 80, 20, StatCollector.translateToLocal("hats.trade.makeTrade")));
      this.searchBar = new GuiTextField(this.mc.fontRenderer, this.guiLeft + 21, this.guiTop + 90, 93, this.mc.fontRenderer.FONT_HEIGHT);
      this.searchBar.setMaxStringLength(15);
      this.searchBar.setEnableBackgroundDrawing(false);
      this.searchBar.setTextColor(16777215);
      this.chatBar = new GuiTextField(this.mc.fontRenderer, this.guiLeft + 6, this.guiTop + this.ySize - 15, 103, this.mc.fontRenderer.FONT_HEIGHT);
      this.chatBar.setMaxStringLength(80);
      this.chatBar.setEnableBackgroundDrawing(false);
      this.chatBar.setTextColor(16777215);
   }

   public void onGuiClosed() {
      Keyboard.enableRepeatEvents(false);
      PacketHandler.sendToServer(Hats.channels, new PacketPing(2, false));
   }

   public void updateScreen() {
      if (this.updateOffers) {
         this.updateOffers = false;
         PacketHandler.sendToServer(Hats.channels, new PacketTradeOffers(this.ourHatsForTrade, this.ourItemsForTrade));
      }

      if (this.clickTimeout > 0) {
         --this.clickTimeout;
         if (this.clickTimeout == 0) {
            this.lastClicked = "";
         }
      }

      this.searchBar.updateCursorCounter();
   }

   public boolean handleClickStack(ItemStack is, ArrayList<ItemStack> refList, int btn) {
      int tradeSize = this.ourItemsForTrade.size();
      boolean flag = false;
      boolean scroll = true;
      if (this.grabbedStack == null) {
         if (is != null) {
            if (btn == 0) {
               this.grabbedStack = is;
               if (GuiScreen.isShiftKeyDown()) {
                  ArrayList<ItemStack> transferList = refList == this.items ? this.ourItemsForTrade : this.items;
                  this.handleClickStack(is, transferList, btn);
                  scroll = false;
               }

               refList.remove(is);
               this.updateOffers = true;
            } else if (btn == 1) {
               ItemStack is1 = is.splitStack(is.stackSize / 2);
               if (is1.stackSize == 0) {
                  this.grabbedStack = is;
                  refList.remove(is);
               } else {
                  this.grabbedStack = is1;
               }

               if (is.stackSize <= 0) {
                  refList.remove(is);
               }

               this.updateOffers = true;
            }
         }
      } else {
         boolean added = false;

         for(ItemStack is1 : refList) {
            if (is1.isItemEqual(is) && ItemStack.areItemStackTagsEqual(is, is1) && is1.stackSize < is1.getMaxStackSize() && is.stackSize > 0) {
               if (btn == 0) {
                  while(is1.stackSize < is1.getMaxStackSize() && is.stackSize > 0) {
                     ++is1.stackSize;
                     --is.stackSize;
                  }
               } else if (btn == 1) {
                  ++is1.stackSize;
                  --is.stackSize;
                  added = true;
               }
            }
         }

         if (is.stackSize <= 0) {
            this.grabbedStack = null;
         } else if (btn == 0) {
            refList.add(is);
            this.grabbedStack = null;
         } else if (btn == 1 && !added) {
            refList.add(is.splitStack(1));
            if (is.stackSize <= 0) {
               this.grabbedStack = null;
            }
         }

         this.updateOffers = true;
         flag = true;
      }

      this.selfCanScroll = this.ourHatsForTrade.size() > 3 || this.ourItemsForTrade.size() > 6;
      if (!this.selfCanScroll) {
         this.selfScrollProg = 0.0F;
      } else if (scroll && tradeSize != this.ourItemsForTrade.size() && (this.ourItemsForTrade.size() % 6 == 1 && tradeSize % 6 == 0 || this.ourItemsForTrade.size() % 6 == 0 && tradeSize % 6 == 1)) {
         float currentBoxes = (float)Math.ceil((double)((float)Math.max(this.ourHatsForTrade.size(), 3) / 3.0F)) * 2.0F + (float)Math.ceil((double)((float)Math.max(tradeSize, 6) / 6.0F)) - 3.0F;
         if (currentBoxes > 0.0F) {
            this.selfScrollProg = MathHelper.clamp_float(this.selfScrollProg * (this.ourItemsForTrade.size() > tradeSize ? currentBoxes / (currentBoxes + 1.0F) : currentBoxes / (currentBoxes - 1.0F)), 0.0F, 1.0F);
         }
      }

      if (this.items.size() <= 12 && this.showInv) {
         for(int ii = 0; ii < this.buttonList.size(); ++ii) {
            GuiButton btn1 = (GuiButton)this.buttonList.get(ii);
            if (btn1 instanceof GuiSlider) {
               ((GuiSlider)btn1).sliderValue = (double)0.0F;
               ((GuiSlider)btn1).updateSlider();
            }
         }
      }

      return flag;
   }

   protected void mouseClicked(int x, int y, int btn) {
      super.mouseClicked(x, y, btn);
      if (!this.selfReady) {
         boolean isInInv = x >= this.guiLeft + 6 && x < this.guiLeft + 6 + 108 && y >= this.guiTop + 29 && y < this.guiTop + 29 + 36;
         if (isInInv && !this.handleClickStack(this.grabbedStack, this.items, btn)) {
            int mouseProg = x - (this.guiLeft + 6);
            ArrayList<ItemStack> itemsList = new ArrayList(this.items);
            TreeMap<String, Integer> hatsList = new TreeMap(this.hats);
            Iterator<Map.Entry<String, Integer>> ite = hatsList.entrySet().iterator();

            while(ite.hasNext()) {
               Map.Entry<String, Integer> e = (Map.Entry)ite.next();

               for(Map.Entry<String, Integer> e1 : this.ourHatsForTrade.entrySet()) {
                  if (((String)e.getKey()).equalsIgnoreCase((String)e1.getKey())) {
                     e.setValue((Integer)e.getValue() - (Integer)e1.getValue());
                     if ((Integer)e.getValue() <= 0) {
                        ite.remove();
                        break;
                     }
                  }
               }
            }

            String query = this.searchBar.getText();
            if (this.showInv) {
               for(int i = itemsList.size() - 1; i >= 0; --i) {
                  ItemStack is = (ItemStack)itemsList.get(i);
                  if (!is.getDisplayName().toLowerCase().startsWith(query.toLowerCase())) {
                     boolean remove = true;
                     String[] split = is.getDisplayName().split(" ");

                     for(String s1 : split) {
                        if (s1.toLowerCase().startsWith(query.toLowerCase())) {
                           remove = false;
                        }
                     }

                     if (remove) {
                        itemsList.remove(i);
                     }
                  }
               }
            } else {
               ite = hatsList.entrySet().iterator();

               while(ite.hasNext()) {
                  Map.Entry<String, Integer> e = (Map.Entry)ite.next();
                  if (!((String)e.getKey()).toLowerCase().startsWith(query.toLowerCase())) {
                     String[] split = ((String)e.getKey()).split(" ");
                     boolean remove = true;

                     for(String s1 : split) {
                        if (s1.toLowerCase().startsWith(query.toLowerCase())) {
                           remove = false;
                        }
                     }

                     if (remove) {
                        ite.remove();
                     }
                  }
               }
            }

            this.invSlots = itemsList.size();
            this.hatSlots = hatsList.size();
            if (this.invSlots < 12) {
               this.invSlots = 12;
            }

            if (this.hatSlots < 3) {
               this.hatSlots = 3;
            }

            int size = this.showInv ? 18 : 36;
            int columnWidth = 108;
            int slotsToDraw = this.showInv ? (int)Math.ceil((double)((float)this.invSlots / 2.0F)) : this.hatSlots;
            int overallLength = slotsToDraw * size;
            int startX = this.guiLeft + 6 + (int)((double)(overallLength - columnWidth) * this.sliderProg);
            if (this.showInv) {
               for(int i = 0; i < itemsList.size(); ++i) {
                  if (this.guiLeft + 6 + size * (int)Math.floor((double)((float)i / 2.0F)) + size >= startX && this.guiLeft + 6 + size * (int)Math.floor((double)((float)i / 2.0F)) <= startX + mouseProg && this.guiLeft + 6 + size * (int)Math.floor((double)((float)i / 2.0F)) + size > startX + mouseProg && (y < this.guiTop + 29 + size && i % 2 == 0 || y >= this.guiTop + 29 + size && i % 2 == 1)) {
                     this.handleClickStack((ItemStack)itemsList.get(i), this.items, btn);
                     break;
                  }
               }
            } else if (btn == 0) {
               int i = 0;

               for(Map.Entry<String, Integer> e : hatsList.entrySet()) {
                  if (this.guiLeft + 6 + size * i + size < startX) {
                     ++i;
                  } else {
                     if (this.guiLeft + 6 + size * i <= startX + mouseProg && this.guiLeft + 6 + size * i + size > startX + mouseProg) {
                        String hatName = (String)e.getKey();
                        if (hatName.equalsIgnoreCase(this.lastClicked)) {
                           boolean newHat = this.ourHatsForTrade.get(hatName) == null;
                           this.ourHatsForTrade.put(hatName, newHat ? 1 : (Integer)this.ourHatsForTrade.get(hatName) + 1);
                           this.selfCanScroll = this.ourHatsForTrade.size() > 3 || this.ourItemsForTrade.size() > 6;
                           if (!this.selfCanScroll) {
                              this.selfScrollProg = 0.0F;
                           } else if (this.ourHatsForTrade.size() % 3 == 1) {
                              float oldBoxes = (float)Math.floor((double)((float)Math.max(this.ourHatsForTrade.size(), 3) / 3.0F)) * 2.0F + (float)Math.ceil((double)((float)Math.max(this.ourItemsForTrade.size(), 6) / 6.0F)) - 3.0F;
                              if (oldBoxes > 0.0F) {
                                 this.selfScrollProg = this.selfScrollProg * oldBoxes / (oldBoxes + 2.0F);
                              }
                           }

                           if ((Integer)e.getValue() == 1) {
                              for(int ii = 0; ii < this.buttonList.size(); ++ii) {
                                 GuiButton btn1 = (GuiButton)this.buttonList.get(ii);
                                 if (btn1 instanceof GuiSlider) {
                                    ((GuiSlider)btn1).sliderValue = (double)MathHelper.clamp_float((float)((GuiSlider)btn1).sliderValue * (float)(this.hatSlots - 3) / (float)(this.hatSlots - 4), 0.0F, 1.0F);
                                    ((GuiSlider)btn1).updateSlider();
                                 }
                              }
                           }

                           this.lastClicked = "";
                           this.updateOffers = true;
                           break;
                        }

                        this.lastClicked = hatName;
                        break;
                     }

                     ++i;
                  }
               }
            }
         }

         boolean isInSelf = x >= this.guiLeft + 125 && x < this.guiLeft + 125 + 108 && y >= this.guiTop + 17 && y < this.guiTop + 17 + 54;
         if (isInSelf && !this.handleClickStack(this.grabbedStack, this.ourItemsForTrade, btn)) {
            int mouseProg = y - (this.guiTop + 17);
            int size = 36;
            int columnWidth = 54;

            int slotsToDraw;
            for(slotsToDraw = this.ourHatsForTrade.size(); slotsToDraw % 3 != 0 || slotsToDraw < 3; ++slotsToDraw) {
            }

            int hatLevels = (int)Math.ceil((double)((float)slotsToDraw / 3.0F));
            int boxes = hatLevels * 2 + (int)Math.ceil((double)((float)Math.max(this.ourItemsForTrade.size(), 6) / 6.0F));
            int overallLength = boxes * 18;
            int startY = this.guiTop + 17 + (int)((float)(overallLength - columnWidth) * this.selfScrollProg);
            boolean clicked = false;
            if (btn == 0) {
               int i = 0;
               Iterator<Map.Entry<String, Integer>> ite = this.ourHatsForTrade.entrySet().iterator();

               while(ite.hasNext()) {
                  Map.Entry<String, Integer> e = (Map.Entry)ite.next();
                  if (this.guiTop + 17 + size * (int)Math.floor((double)((float)i / 3.0F)) + size >= startY) {
                     if (this.guiTop + 17 + size * (int)Math.floor((double)((float)i / 3.0F)) <= startY + mouseProg && this.guiTop + 17 + size * (int)Math.floor((double)((float)i / 3.0F)) + size > startY + mouseProg && (x < this.guiLeft + 125 + size && i % 3 == 0 || x < this.guiLeft + 125 + size + size && i % 3 == 1 || x >= this.guiLeft + 125 + size + size && i % 3 == 2)) {
                        String hatName = (String)e.getKey();
                        if (hatName.equalsIgnoreCase(this.lastClicked)) {
                           e.setValue((Integer)e.getValue() - 1);
                           if ((Integer)e.getValue() <= 0) {
                              ite.remove();
                           }

                           this.selfCanScroll = this.ourHatsForTrade.size() > 3 || this.ourItemsForTrade.size() > 6;
                           if (!this.selfCanScroll) {
                              this.selfScrollProg = 0.0F;
                           } else if (this.ourHatsForTrade.size() % 3 == 0) {
                              float oldBoxes = (float)Math.floor((double)((float)Math.max(this.ourHatsForTrade.size(), 3) / 3.0F)) * 2.0F + (float)Math.ceil((double)((float)Math.max(this.ourItemsForTrade.size(), 6) / 6.0F)) - 3.0F;
                              if (oldBoxes > 0.0F) {
                                 this.selfScrollProg = MathHelper.clamp_float(this.selfScrollProg * (oldBoxes + 2.0F) / oldBoxes, 0.0F, 1.0F);
                              }
                           }

                           if (!this.showInv) {
                              TreeMap<String, Integer> hatsList = new TreeMap(this.hats);
                              Iterator<Map.Entry<String, Integer>> ite1 = hatsList.entrySet().iterator();

                              while(ite1.hasNext()) {
                                 Map.Entry<String, Integer> e2 = (Map.Entry)ite1.next();

                                 for(Map.Entry<String, Integer> e1 : this.ourHatsForTrade.entrySet()) {
                                    if (((String)e2.getKey()).equalsIgnoreCase((String)e1.getKey())) {
                                       e2.setValue((Integer)e2.getValue() - (Integer)e1.getValue());
                                       if ((Integer)e2.getValue() <= 0) {
                                          ite1.remove();
                                          break;
                                       }
                                    }
                                 }
                              }

                              if ((Integer)hatsList.get(hatName) == 1) {
                                 for(int ii = 0; ii < this.buttonList.size(); ++ii) {
                                    GuiButton btn1 = (GuiButton)this.buttonList.get(ii);
                                    if (btn1 instanceof GuiSlider) {
                                       ((GuiSlider)btn1).sliderValue = (double)MathHelper.clamp_float((float)((GuiSlider)btn1).sliderValue * (float)(this.hatSlots - 3) / (float)(this.hatSlots + 1 - 3), 0.0F, 1.0F);
                                       ((GuiSlider)btn1).updateSlider();
                                    }
                                 }
                              }
                           }

                           this.lastClicked = "";
                           this.updateOffers = true;
                        } else {
                           this.lastClicked = hatName;
                        }

                        clicked = true;
                        break;
                     }

                     ++i;
                  } else {
                     ++i;
                  }
               }
            }

            size = 18;
            columnWidth = 108 / size;
            slotsToDraw = 6;
            if (!clicked) {
               for(int i = 0; i < this.ourItemsForTrade.size(); ++i) {
                  if (this.guiTop + 17 + size * (int)Math.floor((double)((float)i / 6.0F)) + size + hatLevels * 36 >= startY && this.guiTop + 17 + size * (int)Math.floor((double)((float)i / 6.0F)) + hatLevels * 36 <= startY + mouseProg && this.guiTop + 17 + size * (int)Math.floor((double)((float)i / 6.0F)) + size + hatLevels * 36 > startY + mouseProg && x < this.guiLeft + 125 + size + i % 6 * size) {
                     this.handleClickStack((ItemStack)this.ourItemsForTrade.get(i), this.ourItemsForTrade, btn);
                     break;
                  }
               }
            }
         }
      }

      if (this.grabbedStack == null) {
         boolean isOnOurScroll = x >= this.guiLeft + 237 && x < this.guiLeft + 237 + 12 && y >= this.guiTop + 18 && y < this.guiTop + 18 + 37 + 15;
         if (isOnOurScroll && btn == 0 && this.selfCanScroll) {
            this.selfIsScrolling = true;
         }

         boolean isOnTheirScroll = x >= this.guiLeft + 237 && x < this.guiLeft + 237 + 12 && y >= this.guiTop + 117 && y < this.guiTop + 117 + 37 + 15;
         if (isOnTheirScroll && btn == 0 && this.theirCanScroll) {
            this.theirIsScrolling = true;
         }

         boolean isOnChatScroll = x >= this.guiLeft + 107 && x < this.guiLeft + 107 + 4 && y >= this.guiTop + 195 - 82 && y < this.guiTop + 195 + 15;
         if (isOnChatScroll) {
            this.chatScrolling = true;
         }

         boolean isOnSearchBar = x >= this.guiLeft + 21 && x < this.guiLeft + 21 + 93 && y >= this.guiTop + 90 && y < this.guiTop + 90 + this.mc.fontRenderer.FONT_HEIGHT;
         this.searchBar.setFocused(isOnSearchBar);
         boolean isOnChatBar = x >= this.guiLeft + 6 && x < this.guiLeft + 6 + 106 && y >= this.guiTop + this.ySize - 15 && y < this.guiTop + this.ySize - 15 + this.mc.fontRenderer.FONT_HEIGHT;
         this.chatBar.setFocused(isOnChatBar);
      }

   }

   protected void keyTyped(char c, int i) {
      this.searchBar.textboxKeyTyped(c, i);
      this.chatBar.textboxKeyTyped(c, i);
      if (this.searchBar.isFocused()) {
         for(int ii = 0; ii < this.buttonList.size(); ++ii) {
            GuiButton btn1 = (GuiButton)this.buttonList.get(ii);
            if (btn1 instanceof GuiSlider) {
               ((GuiSlider)btn1).sliderValue = (double)0.0F;
               ((GuiSlider)btn1).updateSlider();
            }
         }
      }

      if (this.chatBar.isFocused() && i == 28 && !this.chatBar.getText().isEmpty()) {
         PacketHandler.sendToServer(Hats.channels, new PacketString(2, this.mc.thePlayer.getCommandSenderName() + ": " + this.chatBar.getText()));
         this.chatMessages.add(this.mc.thePlayer.getCommandSenderName() + ": " + this.chatBar.getText());
         this.chatBar.setText("");
      }

      if (i == 1) {
         if (this.searchBar.isFocused()) {
            this.searchBar.setText("");
            this.searchBar.setFocused(false);
         } else {
            this.mc.displayGuiScreen((GuiScreen)null);
            this.mc.setIngameFocus();
         }
      }

   }

   public void drawForeground(int x, int y, float par3) {
      if (this.grabbedStack != null) {
         this.drawItemStack(this.grabbedStack, x - 8, y - 8);
      } else {
         boolean isInInv = x >= this.guiLeft + 6 && x < this.guiLeft + 6 + 108 && y >= this.guiTop + 29 && y < this.guiTop + 29 + 36;
         boolean isInSelf = x >= this.guiLeft + 125 && x < this.guiLeft + 125 + 108 && y >= this.guiTop + 17 && y < this.guiTop + 17 + 54;
         boolean isInThem = x >= this.guiLeft + 125 && x < this.guiLeft + 125 + 108 && y >= this.guiTop + 116 && y < this.guiTop + 116 + 54;
         if (isInInv) {
            int mouseProg = x - (this.guiLeft + 6);
            ArrayList<ItemStack> itemsList = new ArrayList(this.items);
            TreeMap<String, Integer> hatsList = new TreeMap(this.hats);
            Iterator<Map.Entry<String, Integer>> ite = hatsList.entrySet().iterator();

            while(ite.hasNext()) {
               Map.Entry<String, Integer> e = (Map.Entry)ite.next();

               for(Map.Entry<String, Integer> e1 : this.ourHatsForTrade.entrySet()) {
                  if (((String)e.getKey()).equalsIgnoreCase((String)e1.getKey())) {
                     e.setValue((Integer)e.getValue() - (Integer)e1.getValue());
                     if ((Integer)e.getValue() <= 0) {
                        ite.remove();
                        break;
                     }
                  }
               }
            }

            String query = this.searchBar.getText();
            if (this.showInv) {
               for(int i = itemsList.size() - 1; i >= 0; --i) {
                  ItemStack is = (ItemStack)itemsList.get(i);
                  if (!is.getDisplayName().toLowerCase().startsWith(query.toLowerCase())) {
                     boolean remove = true;
                     String[] split = is.getDisplayName().split(" ");

                     for(String s1 : split) {
                        if (s1.toLowerCase().startsWith(query.toLowerCase())) {
                           remove = false;
                        }
                     }

                     if (remove) {
                        itemsList.remove(i);
                     }
                  }
               }
            } else {
               ite = hatsList.entrySet().iterator();

               while(ite.hasNext()) {
                  Map.Entry<String, Integer> e = (Map.Entry)ite.next();
                  if (!((String)e.getKey()).toLowerCase().startsWith(query.toLowerCase())) {
                     String[] split = ((String)e.getKey()).split(" ");
                     boolean remove = true;

                     for(String s1 : split) {
                        if (s1.toLowerCase().startsWith(query.toLowerCase())) {
                           remove = false;
                        }
                     }

                     if (remove) {
                        ite.remove();
                     }
                  }
               }
            }

            this.invSlots = itemsList.size();
            this.hatSlots = hatsList.size();
            if (this.invSlots < 12) {
               this.invSlots = 12;
            }

            if (this.hatSlots < 3) {
               this.hatSlots = 3;
            }

            int size = this.showInv ? 18 : 36;
            int columnWidth = 108;
            int slotsToDraw = this.showInv ? (int)Math.ceil((double)((float)this.invSlots / 2.0F)) : this.hatSlots;
            int overallLength = slotsToDraw * size;
            int startX = this.guiLeft + 6 + (int)((double)(overallLength - columnWidth) * this.sliderProg);
            if (!this.showInv) {
               int i = 0;

               for(Map.Entry<String, Integer> e : hatsList.entrySet()) {
                  if (this.guiLeft + 6 + size * i + size < startX) {
                     ++i;
                  } else {
                     if (this.guiLeft + 6 + size * i <= startX + mouseProg && this.guiLeft + 6 + size * i + size > startX + mouseProg) {
                        this.drawTooltip(Arrays.asList((String)e.getKey()), x, y);
                        break;
                     }

                     ++i;
                  }
               }
            } else {
               for(int i = 0; i < itemsList.size(); ++i) {
                  if (this.guiLeft + 6 + size * (int)Math.floor((double)((float)i / 2.0F)) + size >= startX && this.guiLeft + 6 + size * (int)Math.floor((double)((float)i / 2.0F)) <= startX + mouseProg && this.guiLeft + 6 + size * (int)Math.floor((double)((float)i / 2.0F)) + size > startX + mouseProg && (y < this.guiTop + 29 + size && i % 2 == 0 || y >= this.guiTop + 29 + size && i % 2 == 1)) {
                     this.drawTooltip(((ItemStack)itemsList.get(i)).getTooltip(this.mc.thePlayer, this.mc.gameSettings.advancedItemTooltips), x, y);
                     break;
                  }
               }
            }
         }

         if (isInSelf) {
            int mouseProg = y - (this.guiTop + 17);
            int size = 36;
            int columnWidth = 54;

            int slotsToDraw;
            for(slotsToDraw = this.ourHatsForTrade.size(); slotsToDraw % 3 != 0 || slotsToDraw < 3; ++slotsToDraw) {
            }

            int hatLevels = (int)Math.ceil((double)((float)slotsToDraw / 3.0F));
            int boxes = hatLevels * 2 + (int)Math.ceil((double)((float)Math.max(this.ourItemsForTrade.size(), 6) / 6.0F));
            int overallLength = boxes * 18;
            int startY = this.guiTop + 17 + (int)((float)(overallLength - columnWidth) * this.selfScrollProg);
            boolean clicked = false;
            int ii = 0;

            for(Map.Entry<String, Integer> e : this.ourHatsForTrade.entrySet()) {
               if (this.guiTop + 17 + size * (int)Math.floor((double)((float)ii / 3.0F)) + size < startY) {
                  ++ii;
               } else {
                  if (this.guiTop + 17 + size * (int)Math.floor((double)((float)ii / 3.0F)) <= startY + mouseProg && this.guiTop + 17 + size * (int)Math.floor((double)((float)ii / 3.0F)) + size > startY + mouseProg && (x < this.guiLeft + 125 + size && ii % 3 == 0 || x < this.guiLeft + 125 + size + size && ii % 3 == 1 || x >= this.guiLeft + 125 + size + size && ii % 3 == 2)) {
                     String hatName = (String)e.getKey();
                     this.drawTooltip(Arrays.asList(hatName), x, y);
                     clicked = true;
                     break;
                  }

                  ++ii;
               }
            }

            size = 18;
            columnWidth = 108 / size;
            slotsToDraw = 6;
            if (!clicked) {
               for(int i = 0; i < this.ourItemsForTrade.size(); ++i) {
                  if (this.guiTop + 17 + size * (int)Math.floor((double)((float)i / 6.0F)) + size + hatLevels * 36 >= startY && this.guiTop + 17 + size * (int)Math.floor((double)((float)i / 6.0F)) + hatLevels * 36 <= startY + mouseProg && this.guiTop + 17 + size * (int)Math.floor((double)((float)i / 6.0F)) + size + hatLevels * 36 > startY + mouseProg && x < this.guiLeft + 125 + size + i % 6 * size) {
                     this.drawTooltip(((ItemStack)this.ourItemsForTrade.get(i)).getTooltip(this.mc.thePlayer, this.mc.gameSettings.advancedItemTooltips), x, y);
                     break;
                  }
               }
            }
         }

         if (isInThem) {
            int mouseProg = y - (this.guiTop + 116);
            int size = 36;
            int columnWidth = 54;

            int slotsToDraw;
            for(slotsToDraw = this.theirHatsForTrade.size(); slotsToDraw % 3 != 0 || slotsToDraw < 3; ++slotsToDraw) {
            }

            int hatLevels = (int)Math.ceil((double)((float)slotsToDraw / 3.0F));
            int boxes = hatLevels * 2 + (int)Math.ceil((double)((float)Math.max(this.ourItemsForTrade.size(), 6) / 6.0F));
            int overallLength = boxes * 18;
            int startY = this.guiTop + 116 + (int)((float)(overallLength - columnWidth) * this.theirScrollProg);
            boolean clicked = false;
            int ii = 0;

            for(Map.Entry<String, Integer> e : this.theirHatsForTrade.entrySet()) {
               if (this.guiTop + 116 + size * (int)Math.floor((double)((float)ii / 3.0F)) + size >= startY) {
                  if (this.guiTop + 116 + size * (int)Math.floor((double)((float)ii / 3.0F)) <= startY + mouseProg && this.guiTop + 116 + size * (int)Math.floor((double)((float)ii / 3.0F)) + size > startY + mouseProg && (x < this.guiLeft + 125 + size && ii % 3 == 0 || x < this.guiLeft + 125 + size + size && ii % 3 == 1 || x >= this.guiLeft + 125 + size + size && ii % 3 == 2)) {
                     String hatName = (String)e.getKey();
                     this.drawTooltip(Arrays.asList(hatName), x, y);
                     clicked = true;
                     break;
                  }

                  ++ii;
               } else {
                  ++ii;
               }
            }

            size = 18;
            columnWidth = 108 / size;
            slotsToDraw = 6;
            if (!clicked) {
               for(int i = 0; i < this.theirItemsForTrade.size(); ++i) {
                  if (this.guiTop + 116 + size * (int)Math.floor((double)((float)i / 6.0F)) + size + hatLevels * 36 >= startY && this.guiTop + 116 + size * (int)Math.floor((double)((float)i / 6.0F)) + hatLevels * 36 <= startY + mouseProg && this.guiTop + 116 + size * (int)Math.floor((double)((float)i / 6.0F)) + size + hatLevels * 36 > startY + mouseProg && x < this.guiLeft + 125 + size + i % 6 * size) {
                     this.drawTooltip(((ItemStack)this.theirItemsForTrade.get(i)).getTooltip(this.mc.thePlayer, this.mc.gameSettings.advancedItemTooltips), x, y);
                     break;
                  }
               }
            }
         }
      }

   }

   public void drawScreen(int par1, int par2, float par3) {
      if (this.mc == null) {
         this.mc = Minecraft.getMinecraft();
         this.fontRendererObj = this.mc.fontRenderer;
      }

      this.drawDefaultBackground();
      boolean flag = Mouse.isButtonDown(0);
      if (!flag) {
         this.selfIsScrolling = false;
         this.theirIsScrolling = false;
         this.chatScrolling = false;
      } else if (this.selfIsScrolling) {
         this.selfScrollProg = MathHelper.clamp_float((float)(par2 - (this.guiTop + 18 + 7)) / 37.0F, 0.0F, 1.0F);
      } else if (this.theirIsScrolling) {
         this.theirScrollProg = MathHelper.clamp_float((float)(par2 - (this.guiTop + 117 + 7)) / 37.0F, 0.0F, 1.0F);
      } else if (this.chatScrolling) {
         this.chatScroll = MathHelper.clamp_float((float)(this.guiTop + 195 + 7 - par2) / 82.0F, 0.0F, 1.0F);
      }

      this.mouseX = (float)par1;
      this.mouseY = (float)par2;
      GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
      int k = this.guiLeft;
      int l = this.guiTop;
      ArrayList<ItemStack> itemsList = new ArrayList(this.items);
      TreeMap<String, Integer> hatsList = new TreeMap(this.hats);
      Iterator<Map.Entry<String, Integer>> ite = hatsList.entrySet().iterator();

      while(ite.hasNext()) {
         Map.Entry<String, Integer> e = (Map.Entry)ite.next();

         for(Map.Entry<String, Integer> e1 : this.ourHatsForTrade.entrySet()) {
            if (((String)e.getKey()).equalsIgnoreCase((String)e1.getKey())) {
               e.setValue((Integer)e.getValue() - (Integer)e1.getValue());
               if ((Integer)e.getValue() <= 0) {
                  ite.remove();
                  break;
               }
            }
         }
      }

      String query = this.searchBar.getText();
      if (this.showInv) {
         for(int i = itemsList.size() - 1; i >= 0; --i) {
            ItemStack is = (ItemStack)itemsList.get(i);
            if (!is.getDisplayName().toLowerCase().startsWith(query.toLowerCase())) {
               boolean remove = true;
               String[] split = is.getDisplayName().split(" ");

               for(String s1 : split) {
                  if (s1.toLowerCase().startsWith(query.toLowerCase())) {
                     remove = false;
                  }
               }

               if (remove) {
                  itemsList.remove(i);
               }
            }
         }
      } else {
         ite = hatsList.entrySet().iterator();

         while(ite.hasNext()) {
            Map.Entry<String, Integer> e = (Map.Entry)ite.next();
            if (!((String)e.getKey()).toLowerCase().startsWith(query.toLowerCase())) {
               String[] split = ((String)e.getKey()).split(" ");
               boolean remove = true;

               for(String s1 : split) {
                  if (s1.toLowerCase().startsWith(query.toLowerCase())) {
                     remove = false;
                  }
               }

               if (remove) {
                  ite.remove();
               }
            }
         }
      }

      this.invSlots = itemsList.size();
      this.hatSlots = hatsList.size();
      if (this.invSlots < 12) {
         this.invSlots = 12;
      }

      if (this.hatSlots < 3) {
         this.hatSlots = 3;
      }

      this.mc.getTextureManager().bindTexture(texIcons);
      GL11.glPushMatrix();
      RendererHelper.startGlScissor(this.guiLeft + 6, this.guiTop + 29, 108, 36);
      if (this.mc.thePlayer != null) {
         int size = this.showInv ? 18 : 36;
         int columnWidth = 108 / size;
         int slotsToDraw = this.showInv ? (int)Math.ceil((double)((float)this.invSlots / 2.0F)) : this.hatSlots;
         if (slotsToDraw > columnWidth) {
            GL11.glTranslatef(-((float)((double)(size * (slotsToDraw - columnWidth)) * this.sliderProg)), 0.0F, 0.0F);
         }

         int lastInv = 0;

         for(int i = 0; i < slotsToDraw; ++i) {
            if (!((float)(size * i + size) < (float)((double)(size * (slotsToDraw - columnWidth)) * this.sliderProg)) && !((float)(size * i) > (float)((double)(size * slotsToDraw) * this.sliderProg + (double)(columnWidth * size)))) {
               this.drawTexturedModalRect(k + 6 + size * i, l + 29, size == 36 ? 0 : 36, 45, size, size);
               if (this.showInv) {
                  if (lastInv < itemsList.size()) {
                     this.drawItemStack((ItemStack)itemsList.get(lastInv), k + 6 + size * i + 1, l + 29 + 1);
                     ++lastInv;
                  }
               } else if (lastInv < hatsList.size()) {
                  int ii = 0;

                  for(Map.Entry<String, Integer> e : hatsList.entrySet()) {
                     if (ii == lastInv) {
                        GL11.glPushMatrix();
                        GL11.glTranslatef((float)(k + 6 + size * i - 2), (float)(l + 29 + 14), -3.0F + this.zLevel);
                        GL11.glScalef(20.0F, 20.0F, 20.0F);
                        GL11.glTranslatef(1.0F, 0.5F, 1.0F);
                        GL11.glScalef(1.0F, 1.0F, -1.0F);
                        GL11.glRotatef(190.0F, 1.0F, 0.0F, 0.0F);
                        GL11.glRotatef(45.0F + (float)(Minecraft.getSystemTime() - this.rotationalClock) / 6.0F, 0.0F, 1.0F, 0.0F);
                        HatInfoClient info = new HatInfoClient(((String)e.getKey()).toLowerCase());
                        HatRendererHelper.renderHat(info, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, true, true, 1.0F);
                        GL11.glPopMatrix();
                        GL11.glEnable(3042);
                        GL11.glBlendFunc(770, 771);
                        GL11.glDisable(2929);
                        this.drawSolidRect(k + 6 + size * i + size - 10, l + 29 + size - 10, 9, 9, 0, 0.4F);
                        this.fontRendererObj.drawString(HatHandler.getHatRarityColour((String)e.getKey()).toString() + ((Integer)e.getValue() > 99 ? "99" : ((Integer)e.getValue()).toString()), k + 6 + size * i + size - 5 - this.fontRendererObj.getStringWidth((Integer)e.getValue() > 99 ? "99" : ((Integer)e.getValue()).toString()) / 2, l + 29 + size - 9, 16777215, true);
                        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                        GL11.glEnable(2929);
                        GL11.glDisable(3042);
                        break;
                     }

                     ++ii;
                  }

                  ++lastInv;
               }

               this.mc.getTextureManager().bindTexture(texIcons);
               if (size == 18) {
                  this.drawTexturedModalRect(k + 6 + size * i, l + 29 + size, size == 36 ? 0 : 36, 45, size, size);
                  if (this.showInv && lastInv < itemsList.size()) {
                     this.drawItemStack((ItemStack)itemsList.get(lastInv), k + 6 + size * i + 1, l + 29 + size + 1);
                     ++lastInv;
                     this.mc.getTextureManager().bindTexture(texIcons);
                  }
               }
            } else {
               ++lastInv;
               if (this.showInv) {
                  ++lastInv;
               }
            }
         }
      }

      GL11.glPopMatrix();
      RendererHelper.startGlScissor(this.guiLeft + 125, this.guiTop + 17, 108, 54);
      int size = 36;
      int columnWidth = 108 / size;

      int slotsToDraw;
      for(slotsToDraw = this.ourHatsForTrade.size(); slotsToDraw % 3 != 0 || slotsToDraw < 3; ++slotsToDraw) {
      }

      int hatLevels = (int)Math.ceil((double)((float)slotsToDraw / 3.0F));
      GL11.glPushMatrix();
      int boxes = hatLevels * 2 + (int)Math.ceil((double)((float)Math.max(this.ourItemsForTrade.size(), 6) / 6.0F));
      GL11.glTranslatef(0.0F, ((float)(-boxes) * 18.0F + 54.0F) * this.selfScrollProg, 0.0F);

      for(int i = 0; i < slotsToDraw; ++i) {
         this.drawTexturedModalRect(k + 125 + size * (i % columnWidth), l + 17 + size * (int)Math.floor((double)(i / columnWidth)), size == 36 ? 0 : 36, 45, size, size);
         if (i < this.ourHatsForTrade.size()) {
            int ii = 0;

            for(Map.Entry<String, Integer> e : this.ourHatsForTrade.entrySet()) {
               if (ii == i) {
                  GL11.glPushMatrix();
                  GL11.glTranslatef((float)(k + 125 + size * (i % columnWidth) - 2), (float)(l + 17 + size * (int)Math.floor((double)(i / columnWidth)) + 14), -3.0F + this.zLevel);
                  GL11.glScalef(20.0F, 20.0F, 20.0F);
                  GL11.glTranslatef(1.0F, 0.5F, 1.0F);
                  GL11.glScalef(1.0F, 1.0F, -1.0F);
                  GL11.glRotatef(190.0F, 1.0F, 0.0F, 0.0F);
                  GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
                  HatInfoClient info = new HatInfoClient(((String)e.getKey()).toLowerCase());
                  HatRendererHelper.renderHat(info, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, true, true, 1.0F);
                  GL11.glPopMatrix();
                  GL11.glEnable(3042);
                  GL11.glBlendFunc(770, 771);
                  GL11.glDisable(2929);
                  this.drawSolidRect(k + 125 + size * (i % columnWidth) + size - 10, l + 17 + size * (int)Math.floor((double)(i / columnWidth)) + size - 10, 9, 9, 0, 0.4F);
                  this.fontRendererObj.drawString(HatHandler.getHatRarityColour((String)e.getKey()).toString() + ((Integer)e.getValue() > 99 ? "99" : ((Integer)e.getValue()).toString()), k + 125 + size * (i % columnWidth) + size - 5 - this.fontRendererObj.getStringWidth((Integer)e.getValue() > 99 ? "99" : ((Integer)e.getValue()).toString()) / 2, l + 17 + size * (int)Math.floor((double)(i / columnWidth)) + size - 9, 16777215, true);
                  GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                  GL11.glEnable(2929);
                  GL11.glDisable(3042);
                  break;
               }

               ++ii;
            }
         }

         this.mc.getTextureManager().bindTexture(texIcons);
      }

      size = 18;
      columnWidth = 108 / size;

      for(slotsToDraw = this.ourItemsForTrade.size(); slotsToDraw % 6 != 0 || slotsToDraw < 6; ++slotsToDraw) {
      }

      for(int i = 0; i < slotsToDraw; ++i) {
         this.drawTexturedModalRect(k + 125 + size * (i % columnWidth), l + 17 + size * (int)Math.floor((double)(i / columnWidth)) + 36 * hatLevels, size == 36 ? 0 : 36, 45, size, size);
         if (i < this.ourItemsForTrade.size()) {
            this.drawItemStack((ItemStack)this.ourItemsForTrade.get(i), k + 125 + size * (i % columnWidth) + 1, l + 17 + size * (int)Math.floor((double)(i / columnWidth)) + 36 * hatLevels + 1);
            this.mc.getTextureManager().bindTexture(texIcons);
         }
      }

      GL11.glPopMatrix();
      RendererHelper.startGlScissor(this.guiLeft + 125, this.guiTop + 116, 108, 54);
      size = 36;
      columnWidth = 108 / size;

      for(slotsToDraw = this.theirHatsForTrade.size(); slotsToDraw % 3 != 0 || slotsToDraw < 3; ++slotsToDraw) {
      }

      hatLevels = (int)Math.ceil((double)((float)slotsToDraw / 3.0F));
      GL11.glPushMatrix();
      boxes = hatLevels * 2 + (int)Math.ceil((double)((float)Math.max(this.theirItemsForTrade.size(), 6) / 6.0F));
      GL11.glTranslatef(0.0F, ((float)(-boxes) * 18.0F + 54.0F) * this.theirScrollProg, 0.0F);

      for(int i = 0; i < slotsToDraw; ++i) {
         this.drawTexturedModalRect(k + 125 + size * (i % columnWidth), l + 116 + size * (int)Math.floor((double)(i / columnWidth)), size == 36 ? 0 : 36, 45, size, size);
         if (i < this.theirHatsForTrade.size()) {
            int ii = 0;

            for(Map.Entry<String, Integer> e : this.theirHatsForTrade.entrySet()) {
               if (ii == i) {
                  GL11.glPushMatrix();
                  GL11.glTranslatef((float)(k + 125 + size * (i % columnWidth) - 2), (float)(l + 116 + size * (int)Math.floor((double)(i / columnWidth)) + 14), -3.0F + this.zLevel);
                  GL11.glScalef(20.0F, 20.0F, 20.0F);
                  GL11.glTranslatef(1.0F, 0.5F, 1.0F);
                  GL11.glScalef(1.0F, 1.0F, -1.0F);
                  GL11.glRotatef(190.0F, 1.0F, 0.0F, 0.0F);
                  GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
                  HatInfoClient info = new HatInfoClient(((String)e.getKey()).toLowerCase());
                  HatRendererHelper.renderHat(info, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, true, true, 1.0F);
                  GL11.glPopMatrix();
                  GL11.glEnable(3042);
                  GL11.glBlendFunc(770, 771);
                  GL11.glDisable(2929);
                  this.drawSolidRect(k + 125 + size * (i % columnWidth) + size - 10, l + 116 + size * (int)Math.floor((double)(i / columnWidth)) + size - 10, 9, 9, 0, 0.4F);
                  this.fontRendererObj.drawString(HatHandler.getHatRarityColour((String)e.getKey()).toString() + ((Integer)e.getValue() > 99 ? "99" : ((Integer)e.getValue()).toString()), k + 125 + size * (i % columnWidth) + size - 5 - this.fontRendererObj.getStringWidth((Integer)e.getValue() > 99 ? "99" : ((Integer)e.getValue()).toString()) / 2, l + 116 + size * (int)Math.floor((double)(i / columnWidth)) + size - 9, 16777215, true);
                  GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                  GL11.glEnable(2929);
                  GL11.glDisable(3042);
                  break;
               }

               ++ii;
            }
         }

         this.mc.getTextureManager().bindTexture(texIcons);
      }

      size = 18;
      columnWidth = 108 / size;

      for(slotsToDraw = this.theirItemsForTrade.size(); slotsToDraw % 6 != 0 || slotsToDraw < 6; ++slotsToDraw) {
      }

      for(int i = 0; i < slotsToDraw; ++i) {
         this.drawTexturedModalRect(k + 125 + size * (i % columnWidth), l + 116 + size * (int)Math.floor((double)(i / columnWidth)) + 36 * hatLevels, size == 36 ? 0 : 36, 45, size, size);
         if (i < this.theirItemsForTrade.size()) {
            this.drawItemStack((ItemStack)this.theirItemsForTrade.get(i), k + 125 + size * (i % columnWidth) + 1, l + 116 + size * (int)Math.floor((double)(i / columnWidth)) + 36 * hatLevels + 1);
            this.mc.getTextureManager().bindTexture(texIcons);
         }
      }

      GL11.glPopMatrix();
      RendererHelper.endGlScissor();
      this.mc.getTextureManager().bindTexture(texTradeWindow);
      this.drawTexturedModalRect(k, l, 0, 0, this.xSize, this.ySize);
      this.mc.getTextureManager().bindTexture(texIcons);
      GL11.glPushMatrix();
      GL11.glTranslatef(0.0F, 37.0F * this.selfScrollProg, 0.0F);
      this.drawTexturedModalRect(k + 237, l + 18, this.selfCanScroll ? 54 : 66, 45, 12, 15);
      GL11.glPopMatrix();
      GL11.glPushMatrix();
      GL11.glTranslatef(0.0F, 37.0F * this.theirScrollProg, 0.0F);
      this.drawTexturedModalRect(k + 237, l + 117, this.theirCanScroll ? 54 : 66, 45, 12, 15);
      GL11.glPopMatrix();
      super.drawScreen(par1, par2, par3);
      this.fontRendererObj.drawString(StatCollector.translateToLocal("hats.trade.yourOfferings"), this.guiLeft + 125, this.guiTop + 6, 2894892, false);
      this.fontRendererObj.drawString(StatCollector.translateToLocalFormatted("hats.trade.theirOfferings", new Object[]{this.trader}), this.guiLeft + 125, this.guiTop + 105, 2894892, false);
      this.fontRendererObj.drawString(this.selfReady ? StatCollector.translateToLocal("hats.trade.tradeReady") : StatCollector.translateToLocal("hats.trade.tradeNotReady"), this.guiLeft + 187 - this.fontRendererObj.getStringWidth(this.selfReady ? StatCollector.translateToLocal("hats.trade.tradeReady") : StatCollector.translateToLocal("hats.trade.tradeNotReady")) / 2, this.guiTop + 83, this.selfReady ? 8500794 : 7929856, false);
      this.fontRendererObj.drawString(this.theirReady ? StatCollector.translateToLocal("hats.trade.tradeReady") : StatCollector.translateToLocal("hats.trade.tradeNotReady"), this.guiLeft + 187 - this.fontRendererObj.getStringWidth(this.theirReady ? StatCollector.translateToLocal("hats.trade.tradeReady") : StatCollector.translateToLocal("hats.trade.tradeNotReady")) / 2, this.guiTop + 176, this.theirReady ? 5339428 : 7929856, false);
      boolean hasItem = this.ourHatsForTrade.size() != 0 || this.ourItemsForTrade.size() != 0 || this.theirHatsForTrade.size() != 0 || this.theirItemsForTrade.size() != 0;
      GL11.glPushMatrix();
      float scale = 0.5F;
      GL11.glScalef(scale, scale, scale);
      this.fontRendererObj.drawString(hasItem ? (this.selfReady && this.theirReady ? (this.pointOfNoReturn ? (this.clickedMakeTrade ? StatCollector.translateToLocal("hats.trade.waitingForThem") : StatCollector.translateToLocal("hats.trade.waitingForYou")) : StatCollector.translateToLocal("hats.trade.bothReady")) : StatCollector.translateToLocal("hats.trade.waitingForReady")) : StatCollector.translateToLocal("hats.trade.waitingForOffer"), (int)((float)(this.guiLeft + 187) / scale - (float)(this.fontRendererObj.getStringWidth(hasItem ? (this.selfReady && this.theirReady ? (this.pointOfNoReturn ? (this.clickedMakeTrade ? StatCollector.translateToLocal("hats.trade.waitingForThem") : StatCollector.translateToLocal("hats.trade.waitingForYou")) : StatCollector.translateToLocal("hats.trade.bothReady")) : StatCollector.translateToLocal("hats.trade.waitingForReady")) : StatCollector.translateToLocal("hats.trade.waitingForOffer")) / 2)), (int)((float)(this.guiTop + this.ySize - 10) / scale), -16777216, false);
      GL11.glPopMatrix();
      GL11.glEnable(3042);
      GL11.glBlendFunc(770, 771);
      GL11.glTranslatef(0.0F, 0.0F, 75.0F);
      this.zLevel += 100.0F;
      if (this.selfReady) {
         this.drawSolidRect(this.guiLeft + 6, this.guiTop + 29, 108, 36, 0, 0.4F);
         this.drawSolidRect(this.guiLeft + 125, this.guiTop + 17, 108, 54, 0, 0.4F);
      }

      if (this.theirReady) {
         this.drawSolidRect(this.guiLeft + 125, this.guiTop + 116, 108, 54, 0, 0.4F);
      }

      this.zLevel -= 100.0F;
      GL11.glTranslatef(0.0F, 0.0F, -75.0F);
      GL11.glDisable(3042);

      for(int i = 0; i < this.buttonList.size(); ++i) {
         GuiButton btn = (GuiButton)this.buttonList.get(i);
         if (btn.id == 4) {
            btn.enabled = this.selfReady && this.theirReady && !this.clickedMakeTrade;
         }
      }

      this.drawSearchBar();
      this.drawChat();
      this.drawForeground(par1, par2, par3);
   }

   public void drawItemStack(ItemStack itemstack, int par2, int par3) {
      if (itemstack != null) {
         GL11.glTranslatef(0.0F, 0.0F, 50.0F);
         if (itemstack == this.grabbedStack) {
            GL11.glTranslatef(0.0F, 0.0F, 50.0F);
         }

         GL11.glEnable(32826);
         RenderHelper.enableGUIStandardItemLighting();
         this.itemRenderer.renderItemAndEffectIntoGUI(this.mc.fontRenderer, this.mc.getTextureManager(), itemstack, par2, par3);
         this.itemRenderer.renderItemOverlayIntoGUI(this.mc.fontRenderer, this.mc.getTextureManager(), itemstack, par2, par3);
         RenderHelper.disableStandardItemLighting();
         GL11.glDisable(32826);
         if (itemstack == this.grabbedStack) {
            GL11.glTranslatef(0.0F, 0.0F, -50.0F);
         }

         GL11.glTranslatef(0.0F, 0.0F, -50.0F);
         GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
         GL11.glEnable(3042);
      }

   }

   protected void actionPerformed(GuiButton btn) {
      if (this.grabbedStack == null) {
         if (btn.id == 1) {
            this.showInv = !this.showInv;
            btn.displayString = this.showInv ? StatCollector.translateToLocal("hats.trade.yourInventory") : StatCollector.translateToLocal("hats.trade.yourHats");
            this.searchBar.setText("");

            for(int i = 0; i < this.buttonList.size(); ++i) {
               GuiButton btn1 = (GuiButton)this.buttonList.get(i);
               if (btn1 instanceof GuiSlider) {
                  ((GuiSlider)btn1).sliderValue = (double)0.0F;
                  ((GuiSlider)btn1).updateSlider();
               }
            }
         } else if (btn.id == 3) {
            boolean hasItem = this.ourHatsForTrade.size() != 0 || this.ourItemsForTrade.size() != 0 || this.theirHatsForTrade.size() != 0 || this.theirItemsForTrade.size() != 0;
            if (hasItem && !this.pointOfNoReturn) {
               this.selfReady = !this.selfReady;
               PacketHandler.sendToServer(Hats.channels, new PacketPing(3, this.selfReady));
            }
         } else if (btn.id == 4) {
            this.pointOfNoReturn = true;
            this.clickedMakeTrade = true;
            PacketHandler.sendToServer(Hats.channels, new PacketPing(4, false));
         }
      }

   }

   public void onChangeSliderValue(GuiSlider slider) {
      this.sliderProg = slider.getValue();
   }

   public void drawSolidRect(int par0, int par1, int par2, int par3, int par4, float alpha) {
      float f1 = (float)(par4 >> 16 & 255) / 255.0F;
      float f2 = (float)(par4 >> 8 & 255) / 255.0F;
      float f3 = (float)(par4 & 255) / 255.0F;
      Tessellator tessellator = Tessellator.instance;
      GL11.glDisable(3553);
      GL11.glColor4f(f1, f2, f3, alpha);
      tessellator.startDrawingQuads();
      tessellator.addVertex((double)(par0 + 0), (double)(par1 + par3), (double)this.zLevel);
      tessellator.addVertex((double)(par0 + par2), (double)(par1 + par3), (double)this.zLevel);
      tessellator.addVertex((double)(par0 + par2), (double)(par1 + 0), (double)this.zLevel);
      tessellator.addVertex((double)(par0 + 0), (double)(par1 + 0), (double)this.zLevel);
      tessellator.draw();
      GL11.glEnable(3553);
      GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
   }

   public void drawSearchBar() {
      if (this.searchBar.getVisible()) {
         this.searchBar.drawTextBox();
      }

   }

   public void drawChat() {
      if (this.chatBar.getVisible()) {
         this.chatBar.drawTextBox();
      }

      RendererHelper.startGlScissor(this.guiLeft + 6, this.guiTop + 113, 101, 97);
      GL11.glPushMatrix();
      float scale = 0.5F;
      GL11.glScalef(scale, scale, scale);
      int lines = 0;

      for(int i = 0; i < this.chatMessages.size(); ++i) {
         String msg = (String)this.chatMessages.get(i);
         List list = this.fontRendererObj.listFormattedStringToWidth(msg, 196);
         lines += list.size();
      }

      if (lines > 19) {
         GL11.glTranslatef(0.0F, (float)(-(lines - 19)) * 10.0F * (1.0F - this.chatScroll), 0.0F);
      }

      lines = 0;

      for(int i = 0; i < this.chatMessages.size(); ++i) {
         String msg = (String)this.chatMessages.get(i);
         List list = this.fontRendererObj.listFormattedStringToWidth(msg, 196);

         for(int kk = 0; kk < list.size(); ++kk) {
            String[] split = msg.split(" ");
            if (msg.startsWith(StatCollector.translateToLocal("hats.trade.terminatePrefix"))) {
               if (kk == 0) {
                  this.fontRendererObj.drawString(" " + (String)list.get(kk), (int)((float)(this.guiLeft + 8) / scale), (int)((float)(this.guiTop + 115 + lines * 5) / scale), 7929856, false);
               } else {
                  this.fontRendererObj.drawString(" " + (String)list.get(kk), (int)((float)(this.guiLeft + 8) / scale), (int)((float)(this.guiTop + 115 + lines * 5) / scale), 7929856, false);
               }
            } else if (kk == 0) {
               String line = (String)list.get(kk);
               String prefix = "";
               if (line.startsWith(this.mc.thePlayer.getCommandSenderName()) && line.substring(this.mc.thePlayer.getCommandSenderName().length()).startsWith(":")) {
                  prefix = this.mc.thePlayer.getCommandSenderName() + ":";
               }

               if (line.startsWith(this.trader) && line.substring(this.trader.length()).startsWith(":")) {
                  prefix = this.trader + ":";
               }

               this.fontRendererObj.drawString(prefix, (int)((float)(this.guiLeft + 8) / scale), (int)((float)(this.guiTop + 115 + lines * 5) / scale), 0, false);
               this.fontRendererObj.drawString(line.substring(prefix.length()), (int)((float)(this.guiLeft + 8) / scale + (float)this.fontRendererObj.getStringWidth(prefix)), (int)((float)(this.guiTop + 115 + lines * 5) / scale), 14737632, false);
            } else {
               this.fontRendererObj.drawString(" " + (String)list.get(kk), (int)((float)(this.guiLeft + 8) / scale), (int)((float)(this.guiTop + 115 + lines * 5) / scale), 14737632, false);
            }

            ++lines;
         }
      }

      RendererHelper.endGlScissor();
      GL11.glPopMatrix();
      GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
      if (lines > 19) {
         GL11.glPushMatrix();
         GL11.glTranslatef(0.0F, -82.0F * this.chatScroll, 0.0F);
         this.mc.getTextureManager().bindTexture(texIcons);
         this.drawTexturedModalRect(this.guiLeft + 107, this.guiTop + 195, 78, 45, 4, 15);
         GL11.glPopMatrix();
      }

   }

   protected void drawTooltip(List par1List, int par2, int par3) {
      if (!par1List.isEmpty()) {
         GL11.glDisable(32826);
         GL11.glDisable(2929);
         int k = 0;

         for(Object obj : par1List) {
            String s = (String)obj;
            int l = this.fontRendererObj.getStringWidth(s);
            if (l > k) {
               k = l;
            }
         }

         int i1 = par2 + 12;
         int j1 = par3 - 12;
         int k1 = 8;
         if (par1List.size() > 1) {
            k1 += 2 + (par1List.size() - 1) * 10;
         }

         if (i1 + k > this.width) {
            i1 -= 28 + k;
         }

         if (j1 + k1 + 6 > this.height) {
            j1 = this.height - k1 - 6;
         }

         this.zLevel = 300.0F;
         int l1 = -267386864;
         this.drawGradientRect(i1 - 3, j1 - 4, i1 + k + 3, j1 - 3, l1, l1);
         this.drawGradientRect(i1 - 3, j1 + k1 + 3, i1 + k + 3, j1 + k1 + 4, l1, l1);
         this.drawGradientRect(i1 - 3, j1 - 3, i1 + k + 3, j1 + k1 + 3, l1, l1);
         this.drawGradientRect(i1 - 4, j1 - 3, i1 - 3, j1 + k1 + 3, l1, l1);
         this.drawGradientRect(i1 + k + 3, j1 - 3, i1 + k + 4, j1 + k1 + 3, l1, l1);
         int i2 = 1347420415;
         int j2 = (i2 & 16711422) >> 1 | i2 & -16777216;
         this.drawGradientRect(i1 - 3, j1 - 3 + 1, i1 - 3 + 1, j1 + k1 + 3 - 1, i2, j2);
         this.drawGradientRect(i1 + k + 2, j1 - 3 + 1, i1 + k + 3, j1 + k1 + 3 - 1, i2, j2);
         this.drawGradientRect(i1 - 3, j1 - 3, i1 + k + 3, j1 - 3 + 1, i2, i2);
         this.drawGradientRect(i1 - 3, j1 + k1 + 2, i1 + k + 3, j1 + k1 + 3, j2, j2);

         for(int k2 = 0; k2 < par1List.size(); ++k2) {
            String s1 = (String)par1List.get(k2);
            this.fontRendererObj.drawStringWithShadow(s1, i1, j1, -1);
            if (k2 == 0) {
               j1 += 2;
            }

            j1 += 10;
         }

         this.zLevel = 0.0F;
         GL11.glEnable(2929);
         GL11.glEnable(32826);
      }

   }
}
