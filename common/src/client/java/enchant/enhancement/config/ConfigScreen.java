package enchant.enhancement.config;

import mitama.configlib.client.gui.NumericEntry;
import mitama.configlib.client.gui.OptionEntry;
import mitama.configlib.client.gui.ResetButtonEntry;
import mitama.configlib.client.gui.StyledButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

public class ConfigScreen extends mitama.configlib.client.gui.ConfigScreen {
    private static final String[] TAB_KEYS = {
        "config.enchant_enhancement.tab.general",
        "config.enchant_enhancement.tab.enchantments"
    };

    private final Map<ResourceLocation, Integer> enchantmentLevels;

    private boolean isReadOnly;

    // 只读模式下仅保存到文件的 UI 状态
    private boolean uiMergeHighEnchantments;
    private boolean uiLootHighEnchantments;
    private boolean uiCreatureHighEnchantmentArmor;
    private boolean uiArmorProtectionCompatibility;
    private boolean uiWeaponEnchantmentCompatibility;
    private boolean uiAxeEnchantmentExpansion;
    private boolean uiBowLootingEnchantment;
    private boolean uiTridentEnchantmentExpansion;
    private boolean uiInfinityWithoutArrow;
    private float uiDurabilityBaseDivisor;
    private float uiDurabilityToughnessFactor;

    private final Map<String, List<ResourceLocation>> enchantmentGroups = new LinkedHashMap<>();

    public ConfigScreen(Screen parent) {
        super(parent, Component.translatable("config.enchant_enhancement.title"));
        this.enchantmentLevels = EnchantmentConfig.getAllLevels();

        this.uiMergeHighEnchantments = EnchantmentConfig.isMergeHighEnchantments();
        this.uiLootHighEnchantments = EnchantmentConfig.isLootHighEnchantments();
        this.uiCreatureHighEnchantmentArmor = EnchantmentConfig.isCreatureHighEnchantmentArmor();
        this.uiArmorProtectionCompatibility = EnchantmentConfig.isArmorProtectionCompatibility();
        this.uiWeaponEnchantmentCompatibility = EnchantmentConfig.isWeaponEnchantmentCompatibility();
        this.uiAxeEnchantmentExpansion = EnchantmentConfig.isAxeEnchantmentExpansion();
        this.uiBowLootingEnchantment = EnchantmentConfig.isBowLootingEnchantment();
        this.uiTridentEnchantmentExpansion = EnchantmentConfig.isTridentEnchantmentExpansion();
        this.uiInfinityWithoutArrow = EnchantmentConfig.isInfinityWithoutArrow();
        this.uiDurabilityBaseDivisor = (float) EnchantmentConfig.getDurabilityBaseDivisor();
        this.uiDurabilityToughnessFactor = (float) EnchantmentConfig.getDurabilityToughnessFactor();
    }

    public static Function<Screen, Screen> getFactory() {
        return ConfigScreen::new;
    }

    @Override
    protected void init() {
        boolean synced = EnchantmentConfig.isConfigSynced();
        boolean multiplayer = Minecraft.getInstance().getCurrentServer() != null;
        this.isReadOnly = synced || multiplayer;
        initializeGroups();
        super.init();
    }

    @Override
    protected String[] tabKeys() {
        return TAB_KEYS;
    }

    @Override
    protected void buildTab(int index) {
        if (index == 0) {
            buildGeneralTab();
        } else {
            buildEnchantmentTab();
        }
    }

    @Override
    protected Component saveButtonText() {
        return Component.translatable("config.enchant_enhancement.button.save_exit");
    }

    @Override
    protected Component searchHint() {
        String key = selectedTab == 0
            ? "config.enchant_enhancement.search.placeholder_settings"
            : "config.enchant_enhancement.search.placeholder_enchantments";
        return Component.translatable(key);
    }

    @Override
    protected Component unsavedChangesTitle() {
        return Component.translatable("config.enchant_enhancement.unsaved_title");
    }

    @Override
    protected Component unsavedChangesMessage() {
        return Component.translatable("config.enchant_enhancement.unsaved");
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
        if (minecraft != null && minecraft.level == null) {
            super.renderBackground(guiGraphics, mouseX, mouseY, delta);
        } else {
            guiGraphics.fillGradient(0, 0, width, height, 0x22000000, 0x22000000);
        }
    }

    private void buildGeneralTab() {
        addSetting("config.enchant_enhancement.setting.loot_high_enchantments", null,
            uiLootHighEnchantments, value -> {
                uiLootHighEnchantments = value;
                if (!isReadOnly) EnchantmentConfig.setLootHighEnchantments(value);
            });

        addSetting("config.enchant_enhancement.setting.creature_high_enchantment_armor",
            "config.enchant_enhancement.tooltip.creature_high_enchantment_armor",
            uiCreatureHighEnchantmentArmor, value -> {
                uiCreatureHighEnchantmentArmor = value;
                if (!isReadOnly) EnchantmentConfig.setCreatureHighEnchantmentArmor(value);
            });

        addSetting("config.enchant_enhancement.setting.merge_high_enchantments",
            "config.enchant_enhancement.tooltip.merge_high_enchantments",
            uiMergeHighEnchantments, value -> {
                uiMergeHighEnchantments = value;
                if (!isReadOnly) EnchantmentConfig.setMergeHighEnchantments(value);
            });

        addSetting("config.enchant_enhancement.setting.armor_protection_compatibility",
            "config.enchant_enhancement.tooltip.armor_protection_compatibility",
            uiArmorProtectionCompatibility, value -> {
                uiArmorProtectionCompatibility = value;
                if (!isReadOnly) EnchantmentConfig.setArmorProtectionCompatibility(value);
            });

        addSetting("config.enchant_enhancement.setting.weapon_enchantment_compatibility",
            "config.enchant_enhancement.tooltip.weapon_enchantment_compatibility",
            uiWeaponEnchantmentCompatibility, value -> {
                uiWeaponEnchantmentCompatibility = value;
                if (!isReadOnly) EnchantmentConfig.setWeaponEnchantmentCompatibility(value);
            });

        addSetting("config.enchant_enhancement.setting.trident_enchantment_expansion",
            "config.enchant_enhancement.tooltip.trident_enchantment_expansion",
            uiTridentEnchantmentExpansion, value -> {
                uiTridentEnchantmentExpansion = value;
                if (!isReadOnly) EnchantmentConfig.setTridentEnchantmentExpansion(value);
            });

        addSetting("config.enchant_enhancement.setting.axe_enchantment_expansion",
            "config.enchant_enhancement.tooltip.axe_enchantment_expansion",
            uiAxeEnchantmentExpansion, value -> {
                uiAxeEnchantmentExpansion = value;
                if (!isReadOnly) EnchantmentConfig.setAxeEnchantmentExpansion(value);
            });

        addSetting("config.enchant_enhancement.setting.bow_enchantment_expansion",
            "config.enchant_enhancement.tooltip.bow_enchantment_expansion",
            uiBowLootingEnchantment, value -> {
                uiBowLootingEnchantment = value;
                if (!isReadOnly) EnchantmentConfig.setBowLootingEnchantment(value);
            });

        addSetting("config.enchant_enhancement.setting.infinity_without_arrow",
            "config.enchant_enhancement.tooltip.infinity_without_arrow",
            uiInfinityWithoutArrow, value -> {
                uiInfinityWithoutArrow = value;
                if (!isReadOnly) EnchantmentConfig.setInfinityWithoutArrow(value);
            });

        addOption(new NumericEntry("config.enchant_enhancement.setting.durability_base_divisor",
            uiDurabilityBaseDivisor, value -> {
                uiDurabilityBaseDivisor = value;
                if (!isReadOnly) EnchantmentConfig.setDurabilityBaseDivisor(value);
                markChanged();
            }, Component.translatable("config.enchant_enhancement.tooltip.durability_base_divisor")));

        addOption(new NumericEntry("config.enchant_enhancement.setting.durability_toughness_factor",
            uiDurabilityToughnessFactor, value -> {
                uiDurabilityToughnessFactor = value;
                if (!isReadOnly) EnchantmentConfig.setDurabilityToughnessFactor(value);
                markChanged();
            }, Component.translatable("config.enchant_enhancement.tooltip.durability_toughness_factor")));

        addOption(new ResetButtonEntry("config.enchant_enhancement.button.reset",
            Component.translatable("config.enchant_enhancement.button.reset"),
            Component.translatable("config.enchant_enhancement.button.reset_confirm"),
            Component.translatable("config.enchant_enhancement.button.reset_done"),
            this::handleResetButton));
    }

    private void addSetting(String labelKey, String tooltipKey, boolean value, Consumer<Boolean> onChange) {
        Component tooltip = tooltipKey == null ? null : Component.translatable(tooltipKey);
        addOption(new ToggleEntry(labelKey, value, onChange, tooltip));
    }

    private void buildEnchantmentTab() {
        for (Map.Entry<String, List<ResourceLocation>> groupEntry : enchantmentGroups.entrySet()) {
            String groupName = groupEntry.getKey();
            List<ResourceLocation> ids = groupEntry.getValue();
            if (ids.isEmpty()) continue;

            addOption(new ExpandableHeaderEntry("config.enchant_enhancement.group." + groupName,
                groupName, expanded -> refreshOptions()));

            if (isExpanded(groupName)) {
                for (ResourceLocation enchantmentId : ids) {
                    Integer level = enchantmentLevels.get(enchantmentId);
                    if (level != null) {
                        addOption(new EnchantmentLevelEntry(enchantmentId, level));
                    }
                }
            }
        }

        addOption(new ResetButtonEntry("config.enchant_enhancement.button.restore",
            Component.translatable("config.enchant_enhancement.button.restore"),
            Component.translatable("config.enchant_enhancement.button.restore_confirm"),
            Component.translatable("config.enchant_enhancement.button.restore_done"),
            this::handleRestoreDefaults));
    }

    private void initializeGroups() {
        enchantmentGroups.clear();
        String[] groupNames = {"protection", "armor", "weapons", "bows", "tridents", "general"};
        for (String groupName : groupNames) {
            enchantmentGroups.put(groupName, new ArrayList<>());
        }

        for (ResourceLocation enchantmentId : enchantmentLevels.keySet()) {
            String id = enchantmentId.toString();

            if (id.contains("protection")) {
                enchantmentGroups.get("protection").add(enchantmentId);
            } else if (id.contains("falling") || id.contains("feather") || id.contains("aqua") ||
                       id.contains("respiration") || id.contains("depth") || id.contains("frost") ||
                       id.contains("thorns") || id.contains("soul") || id.contains("swift")) {
                enchantmentGroups.get("armor").add(enchantmentId);
            } else if (id.contains("sharpness") || id.contains("smite") || id.contains("bane") ||
                       id.contains("sweeping") || id.contains("fire_aspect") || id.contains("density") ||
                       id.contains("breach") || id.contains("wind")) {
                enchantmentGroups.get("weapons").add(enchantmentId);
            } else if (id.contains("power") || id.contains("flame") || id.contains("punch") ||
                       id.contains("infinity") || id.contains("piercing") || id.contains("multishot") ||
                       id.contains("quick_charge")) {
                enchantmentGroups.get("bows").add(enchantmentId);
            } else if (id.contains("riptide") || id.contains("loyalty") || id.contains("channeling") ||
                       id.contains("impaling")) {
                enchantmentGroups.get("tridents").add(enchantmentId);
            } else {
                enchantmentGroups.get("general").add(enchantmentId);
            }
        }
    }

    private void handleResetButton() {
        uiMergeHighEnchantments = true;
        uiLootHighEnchantments = true;
        uiCreatureHighEnchantmentArmor = false;
        uiArmorProtectionCompatibility = true;
        uiWeaponEnchantmentCompatibility = true;
        uiAxeEnchantmentExpansion = false;
        uiBowLootingEnchantment = true;
        uiTridentEnchantmentExpansion = true;
        uiInfinityWithoutArrow = true;
        uiDurabilityBaseDivisor = 4.0F;
        uiDurabilityToughnessFactor = 0.2F;

        if (!isReadOnly) {
            EnchantmentConfig.setMergeHighEnchantments(true);
            EnchantmentConfig.setLootHighEnchantments(true);
            EnchantmentConfig.setCreatureHighEnchantmentArmor(false);
            EnchantmentConfig.setArmorProtectionCompatibility(true);
            EnchantmentConfig.setWeaponEnchantmentCompatibility(true);
            EnchantmentConfig.setAxeEnchantmentExpansion(false);
            EnchantmentConfig.setBowLootingEnchantment(true);
            EnchantmentConfig.setTridentEnchantmentExpansion(true);
            EnchantmentConfig.setInfinityWithoutArrow(true);
            EnchantmentConfig.setDurabilityBaseDivisor(4.0);
            EnchantmentConfig.setDurabilityToughnessFactor(0.2);

            EnchantmentConfig.resetToDefaults();
            enchantmentLevels.clear();
            enchantmentLevels.putAll(EnchantmentConfig.getAllLevels());
            EnchantmentConfig.save();
        } else {
            enchantmentLevels.clear();
            enchantmentLevels.putAll(EnchantmentConfig.getDefaultLevels());
        }

        initializeGroups();
        refreshOptions();
        markChanged();
    }

    private void handleRestoreDefaults() {
        if (!isReadOnly) {
            EnchantmentConfig.resetToDefaults();
            enchantmentLevels.clear();
            enchantmentLevels.putAll(EnchantmentConfig.getAllLevels());
        } else {
            enchantmentLevels.clear();
            enchantmentLevels.putAll(EnchantmentConfig.getDefaultLevels());
        }

        expandStates.clear();
        initializeGroups();
        refreshOptions();
        markChanged();
    }

    @Override
    protected void saveConfig() {
        if (isReadOnly) {
            Map<String, Object> generalConfig = new HashMap<>();
            generalConfig.put("mergeHighEnchantments", uiMergeHighEnchantments);
            generalConfig.put("lootHighEnchantments", uiLootHighEnchantments);
            generalConfig.put("creatureHighEnchantmentArmor", uiCreatureHighEnchantmentArmor);
            generalConfig.put("armorProtectionCompatibility", uiArmorProtectionCompatibility);
            generalConfig.put("weaponEnchantmentCompatibility", uiWeaponEnchantmentCompatibility);
            generalConfig.put("axeEnchantmentExpansion", uiAxeEnchantmentExpansion);
            generalConfig.put("bowLootingEnchantment", uiBowLootingEnchantment);
            generalConfig.put("tridentEnchantmentExpansion", uiTridentEnchantmentExpansion);
            generalConfig.put("infinityWithoutArrow", uiInfinityWithoutArrow);
            generalConfig.put("durabilityBaseDivisor", (double) uiDurabilityBaseDivisor);
            generalConfig.put("durabilityToughnessFactor", (double) uiDurabilityToughnessFactor);

            Map<String, Integer> enchantConfig = new HashMap<>();
            for (Map.Entry<ResourceLocation, Integer> entry : enchantmentLevels.entrySet()) {
                enchantConfig.put(entry.getKey().toString(), entry.getValue());
            }

            EnchantmentConfig.saveConfigToFile(generalConfig, enchantConfig);
        } else {
            for (Map.Entry<ResourceLocation, Integer> entry : enchantmentLevels.entrySet()) {
                try {
                    EnchantmentConfig.setMaxLevel(entry.getKey(), entry.getValue());
                } catch (Exception ignored) {
                }
            }
            EnchantmentConfig.save();
        }
    }

    @Override
    protected void reloadConfig() {
        uiMergeHighEnchantments = EnchantmentConfig.isMergeHighEnchantments();
        uiLootHighEnchantments = EnchantmentConfig.isLootHighEnchantments();
        uiCreatureHighEnchantmentArmor = EnchantmentConfig.isCreatureHighEnchantmentArmor();
        uiArmorProtectionCompatibility = EnchantmentConfig.isArmorProtectionCompatibility();
        uiWeaponEnchantmentCompatibility = EnchantmentConfig.isWeaponEnchantmentCompatibility();
        uiAxeEnchantmentExpansion = EnchantmentConfig.isAxeEnchantmentExpansion();
        uiBowLootingEnchantment = EnchantmentConfig.isBowLootingEnchantment();
        uiTridentEnchantmentExpansion = EnchantmentConfig.isTridentEnchantmentExpansion();
        uiInfinityWithoutArrow = EnchantmentConfig.isInfinityWithoutArrow();
        uiDurabilityBaseDivisor = (float) EnchantmentConfig.getDurabilityBaseDivisor();
        uiDurabilityToughnessFactor = (float) EnchantmentConfig.getDurabilityToughnessFactor();

        enchantmentLevels.clear();
        enchantmentLevels.putAll(EnchantmentConfig.getAllLevels());
        refreshOptions();
    }

    private static String getEnchantmentDisplayName(ResourceLocation enchantmentId) {
        String translationKey = "enchantment." + enchantmentId.getNamespace() + "." + enchantmentId.getPath();
        Component translated = Component.translatable(translationKey);

        if (!translated.getString().equals(translationKey)) {
            return translated.getString();
        }

        String[] words = enchantmentId.getPath().split("_");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (!word.isEmpty()) {
                result.append(Character.toUpperCase(word.charAt(0)))
                    .append(word.substring(1))
                    .append(" ");
            }
        }
        return result.toString().trim();
    }

    private class ToggleEntry extends OptionEntry {
        private final StyledButton button;
        private boolean state;

        ToggleEntry(String labelKey, boolean initial, Consumer<Boolean> onChange, Component tooltip) {
            setLabel(labelKey);
            this.state = initial;
            StyledButton[] ref = new StyledButton[1];
            ref[0] = new StyledButton(0, 0, CONTROL_WIDTH, CONTROL_HEIGHT, toggleText(initial), () -> {
                this.state = !this.state;
                ref[0].setMessage(toggleText(this.state));
                onChange.accept(this.state);
                markChanged();
            });
            this.button = ref[0];
            if (tooltip != null) {
                setHoverTooltip(tooltip);
            }
        }

        private Component toggleText(boolean enabled) {
            String key = enabled
                ? "config.enchant_enhancement.toggle.on"
                : "config.enchant_enhancement.toggle.off";
            return Component.translatable(key).withColor(enabled ? 0xFFB5F0C6 : 0xFFFC887E);
        }

        @Override
        public void renderContent(GuiGraphics guiGraphics, int index, int y, int x, int entryWidth,
                                  int entryHeight, int mouseX, int mouseY, boolean hovered, float delta) {
            renderLabel(guiGraphics, x, y);
            renderButton(guiGraphics, this.button, x, y, entryWidth, mouseX, mouseY, delta);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return Collections.singletonList(this.button);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return Collections.singletonList(this.button);
        }
    }

    private class EnchantmentLevelEntry extends OptionEntry {
        private final EditBox field;

        EnchantmentLevelEntry(ResourceLocation enchantmentId, int initialLevel) {
            setLabel(Component.literal(getEnchantmentDisplayName(enchantmentId)));
            this.field = new EditBox(Minecraft.getInstance().font, 0, 0, CONTROL_WIDTH, CONTROL_HEIGHT, Component.empty());
            this.field.setBordered(false);
            this.field.setMaxLength(3);
            this.field.setValue(String.valueOf(initialLevel));
            this.field.setTextColor(0xFFFFFF);
            this.field.setResponder(text -> {
                try {
                    int level = Integer.parseInt(text);
                    if (level >= 1 && level <= 255) {
                        enchantmentLevels.put(enchantmentId, level);
                        this.field.setTextColor(0xFFFFFF);
                        markChanged();
                    } else {
                        this.field.setTextColor(0xFFFF6666);
                    }
                } catch (NumberFormatException ignored) {
                    this.field.setTextColor(0xFFFF6666);
                }
            });
        }

        @Override
        public void renderContent(GuiGraphics guiGraphics, int index, int y, int x, int entryWidth,
                                  int entryHeight, int mouseX, int mouseY, boolean hovered, float delta) {
            guiGraphics.drawString(Minecraft.getInstance().font, label(), x + 18, y + 8, 0xFFB0B0B0);
            layoutTextField(guiGraphics, this.field, x, y, entryWidth, mouseX, mouseY, delta);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return Collections.singletonList(this.field);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return Collections.singletonList(this.field);
        }
    }
}
