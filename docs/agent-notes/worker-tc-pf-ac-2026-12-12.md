# Worker notes 2026-12-12: #483 Tinkers, #479 Prehistoric Fauna, #519 Alex's Caves

- #483: `SpriteSources.register(String, Codec)` (1.20.1) -> `ClientCompat.registerSpriteSource` (mc-calls.tsv; AT for the now-private 1.21.1 MapCodec overload). Other TC soft links (ForgeTextureMetadata class etc.) were not found in the TC/Mantle class files, not on the start-up path as far as the log shows.
- #479 and #519 share a crash: both mods register `String` values in the 1.20.1 `DECORATED_POT_PATTERNS` registry (DeferredRegister<String>); 1.21.1 holds `DecoratedPotPattern(assetId)`, `Sheets.<clinit>` throws ClassCastException. Fix: `ForgeApi1201.drRegister` / `legacyCodecValue` convert the String.
- #519 extras: `AbstractMinecartMixin` shadows `getHurtTime` (moved to VehicleEntity): `Mixin1201.retargetInheritedShadowMethods`; `SpriteResourceLoaderMixin` targets a class that is an interface in 1.21.1: dropped (`CLASSES_THAT_BECAME_INTERFACES`). Alex's Caves jars in the main checkout `test-mods-issues/519` (with citadel-2.7.1-1.21.1).
- Not done: the single headless run with all three mods; Citadel-native behaviour of Alex's Caves beyond start-up unknown.
