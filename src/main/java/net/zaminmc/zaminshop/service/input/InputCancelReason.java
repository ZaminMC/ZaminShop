package net.zaminmc.zaminshop.service.input;

enum InputCancelReason {
   REPLACED,
   CANCELLED,
   TIMEOUT,
   FALLBACK,
   PLAYER_LEFT,
   PLAYER_STATE_CHANGED,
   PLUGIN_RELOAD,
   PLUGIN_DISABLE,
   BACKEND_FAILURE
}
