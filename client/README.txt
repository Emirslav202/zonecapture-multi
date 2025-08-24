ZoneHUD styles quick patch
--------------------------
- Replaced accidental recursive calls like `draw(g, text, ...)` with `HudOverlay.drawText(...)`.
- Removed Java 17 pattern matching `instanceof CompoundTag tag` where the field type is already CompoundTag.
- Safe null checks for z.name, z.params.
Drop `src/` into your client module and recompile.