package efficient.enchanting.client;

import com.mojang.blaze3d.platform.InputConstants;
import efficient.enchanting.client.compat.ClientCompat;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModOrigin;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;

/** Prove the distributed bundle selects one nested implementation and uses its real runtime code. */
public final class EeUniversalGameTest implements FabricClientGameTest {
    private static final String BUNDLE = "efficient-enchanting-universal";
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }

    @Override public void runTest(ClientGameTestContext context) {
        var loader = FabricLoader.getInstance();
        String hash;
        try {
            var bytes = Files.readAllBytes(loader.getModContainer(BUNDLE).orElseThrow().getOrigin().getPaths().getFirst());
            hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception e) { throw new AssertionError("Cannot identify the distributed artifact", e); }
        var active = loader.getModContainer(EfficientEnchantingClient.MOD_ID).orElseThrow();
        String game = loader.getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString();
        String version = active.getMetadata().getVersion().getFriendlyString();
        check(active.getOrigin().getKind() == ModOrigin.Kind.NESTED && active.getOrigin().getParentModId().equals(BUNDLE),
                "Test loaded development classes instead of the nested implementation");
        check(game.equals(ClientCompat.family()) || game.startsWith(ClientCompat.family() + "."), "Wrong client adapter for " + game);
        check(version.endsWith("+mc" + ClientCompat.family()), "Wrong implementation selected: " + version);
        String origin = EfficientEnchantingClient.class.getProtectionDomain().getCodeSource().getLocation().toString().replace('\\', '/');
        check(!origin.contains("/classes/java/"), "Development classpath leaked into the bundle test: " + origin);
        check(loader.getEntrypointContainers("client", ClientModInitializer.class).stream()
                .filter(entry -> entry.getProvider().getMetadata().getId().equals(EfficientEnchantingClient.MOD_ID)).count() == 1,
                "Multiple initializers loaded");
        context.runOnClient(mc -> {
            check(Arrays.stream(mc.options.keyMappings).filter(key -> key.getName().startsWith("key.efficient-enchanting.")).count() == 1,
                    "Unexpected or duplicate key bindings");
            check(EfficientEnchantingClient.MARK_ITEM_KEY.getDefaultKey().getValue() == InputConstants.KEY_LCONTROL, "Default is not this game's Left Control");
        });
        EfficientEnchantingClient.LOGGER.info("[EE UNIVERSAL TEST] PASS: {} selected nested {}. SHA256={}", game, version, hash);
    }
}
