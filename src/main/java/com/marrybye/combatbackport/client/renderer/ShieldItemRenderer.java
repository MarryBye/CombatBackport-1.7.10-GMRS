package com.marrybye.combatbackport.client.renderer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.marrybye.combatbackport.Config;
import com.marrybye.combatbackport.api.ICombatPlayer;
import com.marrybye.combatbackport.client.ClientShieldTracker;
import com.marrybye.combatbackport.client.model.ModelShield;
import com.marrybye.combatbackport.combat.ItemUseAccess;
import com.marrybye.combatbackport.combat.item.ItemShield;
import com.marrybye.combatbackport.compat.BackhandCompat;
import com.marrybye.combatbackport.compat.TwoHandedCompat;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ShieldItemRenderer implements IItemRenderer {

    private static final ResourceLocation SHIELD_BASE_TEXTURE = new ResourceLocation(
        "combatbackport",
        "textures/entity/shield_base.png");
    private static final ResourceLocation SHIELD_NOPATTERN_TEXTURE = new ResourceLocation(
        "combatbackport",
        "textures/entity/shield_base_nopattern.png");
    private static final String PATTERN_TEXTURE_ROOT = "textures/entity/shield_patterns/";

    // Legacy 1.8 banner pattern ids used by Et Futurum banners to 26.4 shield pattern assets.
    private static final Map<String, String> LEGACY_PATTERN_IDS = new HashMap<>();
    private static final Set<String> KNOWN_PATTERNS = new HashSet<>();
    // Texture tint colors from 26.4 CommonColors.TEXTURE_TINT_COLORS indexed by dye metadata 0..15. Et Futurum's
    // TileEntityBanner stores Base/Pattern Color via EnumColor.getDamage (0 = white ... 15 = black), which is the same
    // order as the 26.4 tint table, so direct indexing is intentional.
    private static final int[] DYE_TEXTURE_COLORS = new int[] { -393218, -425955, -3715395, -12930086, -75715, -8337633,
        -816214, -12103854, -6447721, -15295332, -7785800, -12827478, -8170446, -10585066, -5231066, -14869215 };

    static {
        registerPattern("b", "base");
        registerPattern("bo", "border");
        registerPattern("bri", "bricks");
        registerPattern("mc", "circle");
        registerPattern("cre", "creeper");
        registerPattern("cr", "cross");
        registerPattern("cbo", "curly_border");
        registerPattern("ld", "diagonal_left");
        registerPattern("rud", "diagonal_right");
        registerPattern("lud", "diagonal_up_left");
        registerPattern("rd", "diagonal_up_right");
        registerPattern("flo", "flower");
        registerPattern("gra", "gradient");
        registerPattern("gru", "gradient_up");
        registerPattern("hh", "half_horizontal");
        registerPattern("hhb", "half_horizontal_bottom");
        registerPattern("vh", "half_vertical");
        registerPattern("vhr", "half_vertical_right");
        registerPattern("moj", "mojang");
        registerPattern("mr", "rhombus");
        registerPattern("sku", "skull");
        registerPattern("ss", "small_stripes");
        registerPattern("bl", "square_bottom_left");
        registerPattern("br", "square_bottom_right");
        registerPattern("tl", "square_top_left");
        registerPattern("tr", "square_top_right");
        registerPattern("sc", "straight_cross");
        registerPattern("bs", "stripe_bottom");
        registerPattern("cs", "stripe_center");
        registerPattern("dls", "stripe_downleft");
        registerPattern("drs", "stripe_downright");
        registerPattern("ls", "stripe_left");
        registerPattern("ms", "stripe_middle");
        registerPattern("rs", "stripe_right");
        registerPattern("ts", "stripe_top");
        registerPattern("bt", "triangle_bottom");
        registerPattern("tt", "triangle_top");
        registerPattern("bts", "triangles_bottom");
        registerPattern("tts", "triangles_top");
        // Patterns added after 1.8 use the modern names directly.
        String[] modern = new String[] { "base", "border", "bricks", "circle", "creeper", "cross", "curly_border",
            "diagonal_left", "diagonal_right", "diagonal_up_left", "diagonal_up_right", "flow", "flower", "globe",
            "gradient", "gradient_up", "guster", "half_horizontal", "half_horizontal_bottom", "half_vertical",
            "half_vertical_right", "mojang", "piglin", "rhombus", "skull", "small_stripes", "square_bottom_left",
            "square_bottom_right", "square_top_left", "square_top_right", "straight_cross", "stripe_bottom",
            "stripe_center", "stripe_downleft", "stripe_downright", "stripe_left", "stripe_middle", "stripe_right",
            "stripe_top", "triangles_bottom", "triangles_top", "triangle_bottom", "triangle_top" };
        for (String name : modern) {
            KNOWN_PATTERNS.add(name);
        }
    }

    private static void registerPattern(String legacyId, String assetName) {
        LEGACY_PATTERN_IDS.put(legacyId, assetName);
        KNOWN_PATTERNS.add(assetName);
    }

    private static final class BannerLayer {

        private final ResourceLocation texture;
        private final int colorIndex;

        private BannerLayer(ResourceLocation texture, int colorIndex) {
            this.texture = texture;
            this.colorIndex = colorIndex;
        }
    }

    private static final class AnimState {

        private float progress;
        private long lastTime;
    }

    private final ModelShield model = new ModelShield();
    private final Map<Integer, AnimState> tuckProgressByKey = new HashMap<>();
    private final Map<Integer, AnimState> blockProgressByKey = new HashMap<>();

    private static final java.nio.FloatBuffer COLOR_BUFFER = net.minecraft.client.renderer.GLAllocation
        .createDirectFloatBuffer(16);

    private static java.nio.FloatBuffer colorBuffer(float r, float g, float b, float a) {
        COLOR_BUFFER.clear();
        COLOR_BUFFER.put(r)
            .put(g)
            .put(b)
            .put(a);
        COLOR_BUFFER.flip();
        return COLOR_BUFFER;
    }

    private static void enableShieldGuiLighting() {
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_LIGHT0);
        GL11.glDisable(GL11.GL_LIGHT1);
        GL11.glEnable(GL11.GL_COLOR_MATERIAL);
        GL11.glColorMaterial(GL11.GL_FRONT_AND_BACK, GL11.GL_AMBIENT_AND_DIFFUSE);

        // Directional front-light (from camera/viewer) matching Minecraft's "gui_light": "front"
        GL11.glLight(GL11.GL_LIGHT0, GL11.GL_POSITION, colorBuffer(-0.2F, -0.3F, 1.0F, 0.0F));
        GL11.glLight(GL11.GL_LIGHT0, GL11.GL_DIFFUSE, colorBuffer(0.35F, 0.35F, 0.35F, 1.0F));
        GL11.glLight(GL11.GL_LIGHT0, GL11.GL_AMBIENT, colorBuffer(0.0F, 0.0F, 0.0F, 1.0F));
        GL11.glLight(GL11.GL_LIGHT0, GL11.GL_SPECULAR, colorBuffer(0.0F, 0.0F, 0.0F, 1.0F));

        GL11.glShadeModel(GL11.GL_FLAT);
        // High ambient light (0.8) ensures vivid textures and prevents dark shadows
        GL11.glLightModel(GL11.GL_LIGHT_MODEL_AMBIENT, colorBuffer(0.8F, 0.8F, 0.8F, 1.0F));
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON
            || type == ItemRenderType.ENTITY
            || type == ItemRenderType.INVENTORY;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        if (type == ItemRenderType.ENTITY) {
            return helper == ItemRendererHelper.ENTITY_ROTATION || helper == ItemRendererHelper.ENTITY_BOBBING;
        }
        if (type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
            return helper == ItemRendererHelper.EQUIPPED_BLOCK;
        }
        return false;
    }

    private static boolean hasBannerData(ItemStack item) {
        if (item == null || !item.hasTagCompound()) {
            return false;
        }
        NBTTagCompound tag = item.getTagCompound();
        return tag.hasKey("BlockEntityTag", 10) || tag.hasKey("Patterns", 9);
    }

    private static NBTTagCompound getBannerTag(ItemStack item) {
        NBTTagCompound tag = item.getTagCompound();
        if (tag == null) {
            return null;
        }
        if (tag.hasKey("BlockEntityTag", 10)) {
            return tag.getCompoundTag("BlockEntityTag");
        }
        if (tag.hasKey("Patterns", 9)) {
            return tag;
        }
        return null;
    }

    private static ResourceLocation resolvePatternTexture(String pattern) {
        if (pattern == null) {
            return null;
        }
        String key = pattern.toLowerCase();
        if (key.startsWith("minecraft:")) {
            key = key.substring("minecraft:".length());
        }
        String asset = LEGACY_PATTERN_IDS.get(key);
        if (asset == null && KNOWN_PATTERNS.contains(key)) {
            asset = key;
        }
        if (asset == null) {
            return null;
        }
        return new ResourceLocation("combatbackport", PATTERN_TEXTURE_ROOT + asset + ".png");
    }

    private static List<BannerLayer> getBannerLayers(ItemStack item) {
        List<BannerLayer> layers = new ArrayList<>();
        NBTTagCompound blockTag = getBannerTag(item);
        if (blockTag == null) {
            return layers;
        }
        NBTTagList patterns = blockTag.getTagList("Patterns", 10);
        for (int i = 0; i < patterns.tagCount() && i < 16; i++) {
            NBTTagCompound patternTag = patterns.getCompoundTagAt(i);
            ResourceLocation texture = resolvePatternTexture(patternTag.getString("Pattern"));
            if (texture == null) {
                continue;
            }
            int color = patternTag.getInteger("Color") & 15;
            // The legacy "b" base pattern represents a base color layer inside the pattern list.
            layers.add(new BannerLayer(texture, color));
        }
        return layers;
    }

    private static int getBaseColorIndex(ItemStack item) {
        NBTTagCompound blockTag = getBannerTag(item);
        if (blockTag == null) {
            return 0;
        }
        if (blockTag.hasKey("Base")) {
            return blockTag.getInteger("Base") & 15;
        }
        return 0;
    }

    private static void setDyeColor(int colorIndex) {
        int color = DYE_TEXTURE_COLORS[Math.max(0, Math.min(15, colorIndex))];
        float red = (float) ((color >> 16) & 255) / 255.0F;
        float green = (float) ((color >> 8) & 255) / 255.0F;
        float blue = (float) (color & 255) / 255.0F;
        GL11.glColor4f(red, green, blue, 1.0F);
    }

    private void renderShieldModel(ItemStack item) {
        Minecraft mc = Minecraft.getMinecraft();
        boolean decorated = hasBannerData(item);
        mc.getTextureManager()
            .bindTexture(decorated ? SHIELD_BASE_TEXTURE : SHIELD_NOPATTERN_TEXTURE);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.model.render();

        if (!decorated) {
            return;
        }

        NBTTagCompound blockTag = getBannerTag(item);
        if (blockTag != null) {
            ResourceLocation baseTexture = new ResourceLocation("combatbackport", PATTERN_TEXTURE_ROOT + "base.png");
            mc.getTextureManager()
                .bindTexture(baseTexture);
            setDyeColor(getBaseColorIndex(item));
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(-1.0F, -1.0F);
            this.model.renderPlate();
            GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
        }
        List<BannerLayer> layers = getBannerLayers(item);
        if (!layers.isEmpty()) {
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(-2.0F, -2.0F);
            for (BannerLayer layer : layers) {
                mc.getTextureManager()
                    .bindTexture(layer.texture);
                setDyeColor(layer.colorIndex);
                this.model.renderPlate();
            }
            GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private float advanceProgress(Map<Integer, AnimState> map, int key, boolean targetOn, float durationSeconds) {
        long now = Minecraft.getSystemTime();
        AnimState state = map.get(key);
        long elapsedMillis = 0L;
        if (state == null) {
            state = new AnimState();
            state.progress = 0.0F;
            state.lastTime = now;
        } else {
            elapsedMillis = now - state.lastTime;
            state.lastTime = now;
            if (elapsedMillis < 0L) {
                elapsedMillis = 0L;
            }
            if (elapsedMillis > 250L) {
                elapsedMillis = 120L;
            }
        }
        float current = state.progress;
        float target = targetOn ? 1.0F : 0.0F;
        float step = (elapsedMillis / 1000.0F) / durationSeconds;
        if (current < target) {
            current = Math.min(target, current + step);
        } else if (current > target) {
            current = Math.max(target, current - step);
        }
        if (current <= 0.0001F && !targetOn) {
            map.remove(key);
            return 0.0F;
        }
        state.progress = current;
        map.put(key, state);
        if (map.size() > 2048) {
            map.clear();
            map.put(key, state);
        }
        return current;
    }

    private static boolean isRemotePlayer(EntityPlayer player) {
        return player instanceof EntityOtherPlayerMP;
    }

    private static boolean isActivelyBlocking(EntityPlayer player, ItemStack item, boolean isOffhand) {
        if (player == null || !Config.enableShield) {
            return false;
        }
        if (player instanceof ICombatPlayer && ((ICombatPlayer) player).getShieldCooldown() > 0) {
            return false;
        }
        if (isRemotePlayer(player)) {
            int hand = ClientShieldTracker.getHand(player.getEntityId());
            return (hand == 2 && isOffhand) || (hand == 1 && !isOffhand);
        }
        if (!player.isUsingItem()) {
            return false;
        }
        ItemStack inUse = ItemUseAccess.getInUse(player);
        if (inUse == null || !(inUse.getItem() instanceof ItemShield)) {
            return false;
        }
        if (inUse == item) {
            return true;
        }
        ItemStack handStack = isOffhand ? BackhandCompat.getOffhandItem(player) : player.getHeldItem();
        if (handStack == inUse) {
            return true;
        }
        return handStack == item && handStack != null && ItemStack.areItemStacksEqual(handStack, inUse);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        if (type == ItemRenderType.INVENTORY) {
            GL11.glPushAttrib(
                GL11.GL_ENABLE_BIT | GL11.GL_LIGHTING_BIT
                    | GL11.GL_COLOR_BUFFER_BIT
                    | GL11.GL_DEPTH_BUFFER_BIT
                    | GL11.GL_CURRENT_BIT);
            GL11.glPushMatrix();
            try {
                GL11.glEnable(GL11.GL_ALPHA_TEST);
                GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
                GL11.glEnable(GL11.GL_BLEND);
                OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

                GL11.glEnable(GL11.GL_DEPTH_TEST);
                GL11.glDisable(GL11.GL_CULL_FACE);
                GL11.glEnable(GL12.GL_RESCALE_NORMAL);

                // Front GUI lighting so the shield is properly bright and not obscured by dark shadows
                enableShieldGuiLighting();
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

                // Centered in 16x16 inventory slot
                GL11.glTranslatef(7.5F, 7.5F, 50.0F);
                GL11.glScalef(10.8F, 10.8F, 10.8F);

                // Mojang authentic GUI display rotation for 2D GUI coordinates:
                GL11.glRotatef(-15.0F, 1.0F, 0.0F, 0.0F);
                GL11.glRotatef(-25.0F, 0.0F, 1.0F, 0.0F);
                GL11.glRotatef(5.0F, 0.0F, 0.0F, 1.0F);
                GL11.glScalef(1.0F, 1.0F, -1.0F);

                this.renderShieldModel(item);
            } finally {
                GL11.glPopMatrix();
                GL11.glPopAttrib();
                RenderHelper.enableGUIStandardItemLighting();
            }
            return;
        }

        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_LIGHTING_BIT
                | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

            if (type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
                // Undo Forge EQUIPPED_BLOCK translation (-0.5, -0.5, -0.5) to reach exact hand pivot
                GL11.glTranslatef(0.5F, 0.5F, 0.5F);

                // Undo ItemRenderer's glRotatef(45.0F, 0.0F, 1.0F, 0.0F) immediately to restore camera-aligned axes
                GL11.glRotatef(-45.0F, 0.0F, 1.0F, 0.0F);

                EntityLivingBase entity = data.length > 1 && data[1] instanceof EntityLivingBase
                    ? (EntityLivingBase) data[1]
                    : Minecraft.getMinecraft().thePlayer;
                EntityPlayer player = entity instanceof EntityPlayer ? (EntityPlayer) entity : null;
                boolean isOffhand = player != null && TwoHandedCompat.isOffhand(player, item);
                boolean isBlocking = isActivelyBlocking(player, item, isOffhand);
                int key = (player != null ? player.getEntityId() : 0) * 16 + (isOffhand ? 8 : 0) + 2;
                float block = advanceProgress(this.blockProgressByKey, key, isBlocking, 0.15F);

                float tuck = 0.0F;
                if (isOffhand && player != null) {
                    ItemStack mainHand = TwoHandedCompat.getMainHandItem(player);
                    boolean shouldTuck = TwoHandedCompat.shouldTuckAwayShield(player, mainHand);
                    int tuckKey = player.getEntityId() * 2 + 1;
                    tuck = advanceProgress(this.tuckProgressByKey, tuckKey, shouldTuck, 0.2F);
                    if (tuck >= 0.999F) {
                        return;
                    }
                }

                float tx = lerp(-0.12F, -1.20F, block);
                float ty = lerp(-0.55F, -0.22F, block) - 2.5F * tuck;
                float tz = lerp(0.12F, 0.25F, block);
                GL11.glTranslatef(tx, ty, tz);
                GL11.glRotatef(lerp(2.0F, 0.0F, block), 1.0F, 0.0F, 0.0F);
                GL11.glRotatef(lerp(4.0F, 0.0F, block), 0.0F, 1.0F, 0.0F);
                GL11.glRotatef(lerp(184.0F, 177.0F, block), 0.0F, 0.0F, 1.0F);
                float scale = lerp(2.4F, 2.5F, block);
                GL11.glScalef(scale, scale, scale);

                this.renderShieldModel(item);

            } else if (type == ItemRenderType.EQUIPPED) {
                // Undo Forge EQUIPPED_BLOCK translation (-0.5, -0.5, -0.5) to reach 2D item anchor
                GL11.glTranslatef(0.5F, 0.5F, 0.5F);

                // Undo RenderBiped flat 2D item rotations in exact reverse order
                GL11.glRotatef(-20.0F, 0.0F, 0.0F, 1.0F);
                GL11.glRotatef(90.0F, 1.0F, 0.0F, 0.0F);
                GL11.glRotatef(-60.0F, 0.0F, 0.0F, 1.0F);

                // Undo RenderBiped 0.375F scale factor
                GL11.glScalef(1.0F / 0.375F, 1.0F / 0.375F, 1.0F / 0.375F);

                // Undo RenderBiped flat 2D item translation to return to exact bipedRightArm forearm pivot
                GL11.glTranslatef(-0.25F, -0.1875F, 0.1875F);

                EntityLivingBase entity = data.length > 1 && data[1] instanceof EntityLivingBase
                    ? (EntityLivingBase) data[1]
                    : null;
                EntityPlayer player = entity instanceof EntityPlayer ? (EntityPlayer) entity : null;
                boolean isOffhand = player != null && TwoHandedCompat.isOffhand(player, item);
                if (player != null && isOffhand) {
                    ItemStack main = TwoHandedCompat.getMainHandItem(player);
                    boolean shouldTuck = TwoHandedCompat.shouldTuckAwayShield(player, main);
                    int tuckKey = player.getEntityId() * 2 + 1;
                    float tuck = advanceProgress(this.tuckProgressByKey, tuckKey, shouldTuck, 0.2F);
                    if (tuck >= 0.999F) {
                        return;
                    }
                }
                boolean isBlocking = isActivelyBlocking(player, item, isOffhand);
                int key = (player != null ? player.getEntityId() : 0) * 16 + (isOffhand ? 8 : 0) + 1;
                float block = advanceProgress(this.blockProgressByKey, key, isBlocking, 0.15F);
                float mirror = isOffhand ? -1.0F : 1.0F;

                GL11.glTranslatef(lerp(-0.02F, 0.1F, block) * mirror, -0.05F, lerp(0.0F, -0.15F, block));
                GL11.glRotatef(lerp(0.0F, 55.0F, block), 1.0F, 0.0F, 0.0F);
                GL11.glRotatef(lerp(90.0F, 20.0F, block) * mirror, 0.0F, 1.0F, 0.0F);
                GL11.glRotatef(lerp(0.0F, -20.0F, block) * mirror, 0.0F, 0.0F, 1.0F);

                this.renderShieldModel(item);

            } else if (type == ItemRenderType.ENTITY) {
                GL11.glTranslatef(0.0F, 0.35F, 0.0F);
                GL11.glRotatef(180.0F, 0.0F, 0.0F, 1.0F);
                GL11.glScalef(0.8F, 0.8F, 0.8F);
                this.renderShieldModel(item);
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
