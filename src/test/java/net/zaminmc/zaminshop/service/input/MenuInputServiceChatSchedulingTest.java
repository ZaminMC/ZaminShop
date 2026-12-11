package net.zaminmc.zaminshop.service.input;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.gui.menu.CustomMenuSession;
import net.zaminmc.zaminshop.gui.menu.MenuSession;
import net.zaminmc.zaminshop.gui.menu.ShopMenuSession;
import net.zaminmc.zaminshop.service.player.PlayerData;
import java.lang.reflect.Method;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MenuInputServiceChatSchedulingTest {
   @Test
   void validChatInputQueuesCompletionThroughScheduler() throws Exception {
      TestContext context = new TestContext();
      context.trackChatSession();

      assertTrue(context.service.handleChatMessage(context.player, "grass"));

      assertEquals(1, context.queuedCompletions.size());
      assertEquals(1, context.service.getActiveSessionCount());
   }

   @Test
   void cancelWordQueuesCompletionThroughScheduler() throws Exception {
      TestContext context = new TestContext();
      context.trackChatSession();

      assertTrue(context.service.handleChatMessage(context.player, "cancel"));

      assertEquals(1, context.queuedCompletions.size());
      assertEquals(1, context.service.getActiveSessionCount());
   }

   @Test
   void blankChatInputQueuesSubmitThroughScheduler() throws Exception {
      TestContext context = new TestContext();
      context.trackChatSession();

      assertTrue(context.service.handleChatMessage(context.player, "   "));

      assertEquals(1, context.queuedCompletions.size());
      assertEquals(1, context.service.getActiveSessionCount());
   }

   @Test
   void invalidAmountInputQueuesSubmitThroughScheduler() throws Exception {
      TestContext context = new TestContext();
      context.trackChatSession();

      assertTrue(context.service.handleChatMessage(context.player, "abc"));

      assertEquals(1, context.queuedCompletions.size());
      assertEquals(1, context.service.getActiveSessionCount());
   }

   @Test
   void playerQuitBeforeQueuedCompletionMakesCompletionNoOp() throws Exception {
      TestContext context = new TestContext();
      context.trackChatSession();

      assertTrue(context.service.handleChatMessage(context.player, "grass"));
      context.service.clearPlayer(context.player);

      assertEquals(0, context.service.getActiveSessionCount());
      context.queuedCompletions.get(0).run();
      assertEquals(0, context.service.getActiveSessionCount());
   }

   @Test
   void reloadBeforeQueuedCompletionMakesCompletionNoOp() throws Exception {
      TestContext context = new TestContext();
      context.trackChatSession();

      assertTrue(context.service.handleChatMessage(context.player, "grass"));
      context.service.clearAll();

      assertEquals(0, context.service.getActiveSessionCount());
      context.queuedCompletions.get(0).run();
      assertEquals(0, context.service.getActiveSessionCount());
   }

   @Test
   void clearAllClosesPendingSignInputInventory() throws Exception {
      TestContext context = new TestContext();
      context.trackSignSession();

      context.service.clearAll();

      verify(context.player).closeInventory();
      assertEquals(0, context.service.getActiveSessionCount());
   }

   @Test
   void amountExpressionParserAcceptsSimpleMath() {
      TestContext context = new TestContext();

      assertEquals(Long.valueOf(33L), context.service.parseAmountExpression("10+23"));
      assertEquals(Long.valueOf(100L), context.service.parseAmountExpression("20*5"));
      assertEquals(Long.valueOf(12L), context.service.parseAmountExpression("(2+4)*2"));
   }

   @Test
   void amountExpressionParserRejectsInvalidOrFractionalMath() {
      TestContext context = new TestContext();

      assertNull(context.service.parseAmountExpression("abc"));
      assertNull(context.service.parseAmountExpression("10/3"));
      assertNull(context.service.parseAmountExpression("10/0"));
   }

   @Test
   void selectedAmountStateStoresLatestValidMenuAmount() {
      TestContext context = new TestContext();

      context.service.setSelectedAmount(context.player, context.shop(), context.item(), net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.BUY, 37);

      assertEquals(Integer.valueOf(37), context.service.getSelectedAmount(context.player, context.shop(), context.item(), net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.BUY));
   }

   @Test
   void chatWithoutActiveInputIsNotCaptured() {
      TestContext context = new TestContext();

      assertFalse(context.service.handleChatMessage(context.player, "grass"));
      assertEquals(0, context.queuedCompletions.size());
   }

   @Test
   void commandStyleSearchSourceWithoutInventoryRemainsValid() throws Exception {
      TestContext context = new TestContext();
      PlayerData playerData = new PlayerData(context.playerId, "Zamin", null);
      CustomMenuSession sourceSession = new CustomMenuSession(context.player, playerData, "search", null);
      InputSession session = new InputSession(context.player, playerData, sourceSession, InputPurpose.SEARCH, InputMode.CHAT, null, "", null, 0);

      assertTrue(context.isSourceContextStillValid(session));
   }

   @Test
   void detachedShopSourceRemainsValidWithStoredShopContext() throws Exception {
      TestContext context = new TestContext();
      PlayerData playerData = new PlayerData(context.playerId, "Zamin", null);
      Shop shop = mock(Shop.class);
      ShopMenuSession sourceSession = new ShopMenuSession(context.player, playerData, MenuSession.MenuType.SHOP, shop, null, 1);
      sourceSession.setInventory(null);
      sourceSession.setPlayer(null);
      sourceSession.setPlayerData(null);
      sourceSession.setShop(null);
      InputSession session = new InputSession(context.player, playerData, sourceSession, InputPurpose.SEARCH, InputMode.CHAT, shop, "", null, 0);

      assertTrue(context.isSourceContextStillValid(session));
   }

   private static final class TestContext {
      private final UUID playerId = UUID.randomUUID();
      private final ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      private final Player player = mock(Player.class);
      private final MenuInputService service;
      private final List<Runnable> queuedCompletions = new ArrayList<Runnable>();
      private final Shop shop = mock(Shop.class);
      private final net.zaminmc.zaminshop.feature.shop.item.ShopItem item = mock(net.zaminmc.zaminshop.feature.shop.item.ShopItem.class);

      private TestContext() {
         Server server = mock(Server.class);
         PluginManager pluginManager = mock(PluginManager.class);
         when(this.plugin.getServer()).thenReturn(server);
         when(server.getPluginManager()).thenReturn(pluginManager);
         when(pluginManager.getPlugin("floodgate")).thenReturn(null);
         when(this.player.getUniqueId()).thenReturn(this.playerId);
         when(this.player.getName()).thenReturn("Zamin");
         when(this.player.isOnline()).thenReturn(true);
         when(this.shop.getId()).thenReturn("test-shop");
         when(this.item.getId()).thenReturn("test-item");
         when(this.item.getPage()).thenReturn(1);
         when(this.item.getSlot()).thenReturn(12);
         org.bukkit.inventory.ItemStack stack = mock(org.bukkit.inventory.ItemStack.class);
         when(stack.getType()).thenReturn(org.bukkit.Material.STONE);
         when(stack.getDurability()).thenReturn((short)0);
         when(this.item.getItem()).thenReturn(stack);
         when(this.item.getPlaceholder()).thenReturn(stack);

         this.service = new MenuInputService(this.plugin);
         this.service.setChatInputCompletionRunner((ignoredPlayer, completion) -> this.queuedCompletions.add(completion));
      }

      private Shop shop() {
         return this.shop;
      }

      private net.zaminmc.zaminshop.feature.shop.item.ShopItem item() {
         return this.item;
      }

      private void trackChatSession() throws Exception {
         PlayerData playerData = new PlayerData(this.playerId, "Zamin", null);
         MenuSession sourceSession = new MenuSession(this.player, playerData, MenuSession.MenuType.MAIN, null);
         InputSession session = new InputSession(this.player, playerData, sourceSession, InputPurpose.SEARCH, InputMode.CHAT, null, "", null, 0);
         session.setResolvedMode(InputMode.CHAT);
         activeSessions(this.service).put(this.playerId, session);
      }

      private void trackSignSession() throws Exception {
         PlayerData playerData = new PlayerData(this.playerId, "Zamin", null);
         MenuSession sourceSession = new MenuSession(this.player, playerData, MenuSession.MenuType.MAIN, null);
         InputSession session = new InputSession(this.player, playerData, sourceSession, InputPurpose.SEARCH, InputMode.SIGN, null, "", null, 0);
         session.setResolvedMode(InputMode.SIGN);
         activeSessions(this.service).put(this.playerId, session);
      }

      private boolean isSourceContextStillValid(InputSession session) throws Exception {
         Method method = MenuInputService.class.getDeclaredMethod("isSourceContextStillValid", InputSession.class);
         method.setAccessible(true);
         Object result = method.invoke(this.service, session);
         assertNotNull(result);
         return (Boolean)result;
      }

      @SuppressWarnings("unchecked")
      private static Map<UUID, InputSession> activeSessions(MenuInputService service) throws Exception {
         Field field = MenuInputService.class.getDeclaredField("activeSessions");
         field.setAccessible(true);
         return (Map<UUID, InputSession>)field.get(service);
      }
   }
}
