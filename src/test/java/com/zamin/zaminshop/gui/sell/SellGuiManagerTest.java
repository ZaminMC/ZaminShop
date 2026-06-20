package com.zamin.zaminshop.gui.sell;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.junit.jupiter.api.Test;

class SellGuiManagerTest {
   @Test
   void sessionLookupAcceptsLegacyInventoryWrapperWithMatchingHolder() throws Exception {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      SellGuiManager manager = new SellGuiManager(plugin);
      Player player = mock(Player.class);
      UUID playerId = UUID.randomUUID();
      UUID sessionId = UUID.randomUUID();
      SellGuiHolder holder = new SellGuiHolder(playerId, sessionId);
      Inventory sessionInventory = mock(Inventory.class);
      Inventory eventInventory = mock(Inventory.class);
      SellGuiSession session = new SellGuiSession(playerId, sessionId, sessionInventory, Collections.<Integer>emptySet(), null, null);

      holder.setInventory(sessionInventory);
      when(player.getUniqueId()).thenReturn(playerId);
      when(eventInventory.getHolder()).thenReturn(holder);

      Field sessionsField = SellGuiManager.class.getDeclaredField("sessions");
      sessionsField.setAccessible(true);
      @SuppressWarnings("unchecked")
      Map<UUID, SellGuiSession> sessions = (Map<UUID, SellGuiSession>)sessionsField.get(manager);
      sessions.put(playerId, session);

      Method method = SellGuiManager.class.getDeclaredMethod("getSession", Player.class, Inventory.class);
      method.setAccessible(true);

      Object resolved = method.invoke(manager, player, eventInventory);
      assertSame(session, resolved);
   }

   @Test
   void sessionLookupRejectsDifferentSessionId() throws Exception {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      SellGuiManager manager = new SellGuiManager(plugin);
      Player player = mock(Player.class);
      UUID playerId = UUID.randomUUID();
      UUID sessionId = UUID.randomUUID();
      SellGuiHolder holder = new SellGuiHolder(playerId, UUID.randomUUID());
      Inventory sessionInventory = mock(Inventory.class);
      Inventory eventInventory = mock(Inventory.class);
      SellGuiSession session = new SellGuiSession(playerId, sessionId, sessionInventory, Collections.<Integer>emptySet(), null, null);

      holder.setInventory(sessionInventory);
      when(player.getUniqueId()).thenReturn(playerId);
      when(eventInventory.getHolder()).thenReturn(holder);

      Field sessionsField = SellGuiManager.class.getDeclaredField("sessions");
      sessionsField.setAccessible(true);
      @SuppressWarnings("unchecked")
      Map<UUID, SellGuiSession> sessions = (Map<UUID, SellGuiSession>)sessionsField.get(manager);
      sessions.put(playerId, session);

      Method method = SellGuiManager.class.getDeclaredMethod("getSession", Player.class, Inventory.class);
      method.setAccessible(true);

      Object resolved = method.invoke(manager, player, eventInventory);
      assertNull(resolved);
   }
}
