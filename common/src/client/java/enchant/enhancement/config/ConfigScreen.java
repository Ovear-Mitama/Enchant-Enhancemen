package enchant.enhancement.config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

public class ConfigScreen extends Screen {
    private static final int TOP_BAR_HEIGHT = 22;
    private static final int SEARCH_HEIGHT = 13;
    private static final int FOOTER_HEIGHT = 35;
    private static final int ROW_HEIGHT = 26;
    private static final int CONTROL_WIDTH = 100;
    private static final int CONTROL_HEIGHT = 20;

    private static final String[] TAB_KEYS = {
        "config.enchant_enhancement.tab.general",
        "config.enchant_enhancement.tab.enchantments"
    };

    private enum Tab { GENERAL, CUSTOM }

    private final Screen parent;
    private EnchantmentListWidget listWidget;
    private EditBox searchField;
    private final Map<ResourceLocation, Integer> enchantmentLevels;
    private final List<EditBox> activeFields = new ArrayList<>();
    private String searchQuery = "";
    private int tabsLeft = 6;
    private double selectedVisual = 0;
    private long lastFrameMs = 0;

    private Tab currentTab = Tab.GENERAL;
    private boolean isReadOnly = false;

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
    private double uiDurabilityBaseDivisor;
    private double uiDurabilityToughnessFactor;

    private int resetButtonState = 0;
    private long resetButtonTime = 0;
    private int restoreDefaultsButtonState = 0;
    private long restoreDefaultsButtonTime = 0;

    private final Map<String, List<ResourceLocation>> enchantmentGroups = new LinkedHashMap<>();
    private final Map<String, Boolean> groupExpandedStates = new LinkedHashMap<>();

    public ConfigScreen(Screen parent) {
        super(Component.translatable("config.enchant_enhancement.title"));
        this.parent = parent;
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
        this.uiDurabilityBaseDivisor = EnchantmentConfig.getDurabilityBaseDivisor();
        this.uiDurabilityToughnessFactor = EnchantmentConfig.getDurabilityToughnessFactor();
    }

    public static Function<Screen, Screen> getFactory() {
        return ConfigScreen::new;
    }

    @Override
    protected void init() {
        super.init();
        this.activeFields.clear();
        this.lastFrameMs = 0;

        initializeGroups();

        int footerY = this.height - FOOTER_HEIGHT;
        int topY = TOP_BAR_HEIGHT + 4;
        int listHeight = footerY - topY;

        this.listWidget = new EnchantmentListWidget(this.minecraft, this.width, listHeight, topY);
        this.addWidget(this.listWidget);

        int searchWidth = Math.min(120, Math.max(80, this.width / 7));
        this.searchField = new EditBox(this.font, 6, 8, searchWidth, SEARCH_HEIGHT,
            Component.translatable("config.enchant_enhancement.search.placeholder"));
        this.searchField.setBordered(false);
        this.searchField.setMaxLength(50);
        this.searchField.setTextColor(0xFFFFFF);
        this.searchField.setHint(searchHint());
        this.searchField.setResponder(text -> {
            this.searchQuery = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
            this.updateListContent();
        });
        this.searchField.setValue(this.searchQuery);
        this.addWidget(this.searchField);
        this.tabsLeft = 6 + searchWidth + 4;

        updateListContent();

        int buttonWidth = 80;
        int buttonY = footerY + 5;
        this.addRenderableWidget(new StyledButton(this.width - buttonWidth - 10, buttonY, buttonWidth, CONTROL_HEIGHT,
            Component.translatable("config.enchant_enhancement.button.save_exit")
                .withStyle(style -> style.withColor(0xFFB5F0C6)),
            this::saveChanges));
        this.addRenderableWidget(new StyledButton(this.width - buttonWidth * 2 - 20, buttonY, buttonWidth, CONTROL_HEIGHT,
            Component.translatable("gui.cancel")
                .withStyle(style -> style.withColor(0xFFFC887E)),
            this::onClose));
    }

    private Component searchHint() {
        String key = currentTab == Tab.GENERAL
            ? "config.enchant_enhancement.search.placeholder_settings"
            : "config.enchant_enhancement.search.placeholder_enchantments";
        return Component.translatable(key).withStyle(style -> style.withColor(0xFF808080));
    }

    private void switchTab(Tab tab) {
        if (this.currentTab == tab) return;
        this.currentTab = tab;
        this.searchQuery = "";
        if (this.searchField != null) {
            this.searchField.setFocused(false);
            this.searchField.setHint(searchHint());
            this.searchField.setValue("");
        }
        this.setFocused(null);
        updateListContent();
        if (this.listWidget != null) {
            this.listWidget.setScrollAmount(0);
            this.listWidget.resetSmoothScroll();
        }
    }

    private Component getToggleText(boolean enabled) {
        String key = enabled ? "config.enchant_enhancement.toggle.on" : "config.enchant_enhancement.toggle.off";
        return Component.translatable(key)
            .withStyle(style -> style.withColor(enabled ? 0xFFB5F0C6 : 0xFFFC887E));
    }

    private void initializeGroups() {
        Map<String, Boolean> savedExpandedStates = new HashMap<>(groupExpandedStates);

        enchantmentGroups.clear();
        groupExpandedStates.clear();

        String[] groupNames = {"protection", "armor", "weapons", "bows", "tridents", "general"};
        for (String groupName : groupNames) {
            enchantmentGroups.put(groupName, new ArrayList<>());
            groupExpandedStates.put(groupName, savedExpandedStates.getOrDefault(groupName, false));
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
            } else if (id.contains("unbreaking") || id.contains("fortune") || id.contains("efficiency") ||
                       id.contains("mending") || id.contains("binding") || id.contains("vanishing")) {
                enchantmentGroups.get("general").add(enchantmentId);
            } else {
                enchantmentGroups.get("general").add(enchantmentId);
            }
        }
    }

    private void updateListContent() {
        if (listWidget == null) return;

        clearEntryFields();
        listWidget.clearEntriesPublic();

        boolean isConfigSynced = EnchantmentConfig.isConfigSynced();
        boolean isMultiplayer = Minecraft.getInstance().getCurrentServer() != null;
        this.isReadOnly = isConfigSynced || isMultiplayer;

        String query = searchQuery == null ? "" : searchQuery.trim();

        if (currentTab == Tab.GENERAL) {
            addGeneralEntry(query, "config.enchant_enhancement.setting.loot_high_enchantments", null,
                () -> uiLootHighEnchantments, value -> {
                    uiLootHighEnchantments = value;
                    if (!isReadOnly) EnchantmentConfig.setLootHighEnchantments(value);
                    return getToggleText(value);
                });

            addGeneralEntry(query, "config.enchant_enhancement.setting.creature_high_enchantment_armor",
                "config.enchant_enhancement.tooltip.creature_high_enchantment_armor",
                () -> uiCreatureHighEnchantmentArmor, value -> {
                    uiCreatureHighEnchantmentArmor = value;
                    if (!isReadOnly) EnchantmentConfig.setCreatureHighEnchantmentArmor(value);
                    return getToggleText(value);
                });

            addGeneralEntry(query, "config.enchant_enhancement.setting.merge_high_enchantments",
                "config.enchant_enhancement.tooltip.merge_high_enchantments",
                () -> uiMergeHighEnchantments, value -> {
                    uiMergeHighEnchantments = value;
                    if (!isReadOnly) EnchantmentConfig.setMergeHighEnchantments(value);
                    return getToggleText(value);
                });

            addGeneralEntry(query, "config.enchant_enhancement.setting.armor_protection_compatibility",
                "config.enchant_enhancement.tooltip.armor_protection_compatibility",
                () -> uiArmorProtectionCompatibility, value -> {
                    uiArmorProtectionCompatibility = value;
                    if (!isReadOnly) EnchantmentConfig.setArmorProtectionCompatibility(value);
                    return getToggleText(value);
                });

            addGeneralEntry(query, "config.enchant_enhancement.setting.weapon_enchantment_compatibility",
                "config.enchant_enhancement.tooltip.weapon_enchantment_compatibility",
                () -> uiWeaponEnchantmentCompatibility, value -> {
                    uiWeaponEnchantmentCompatibility = value;
                    if (!isReadOnly) EnchantmentConfig.setWeaponEnchantmentCompatibility(value);
                    return getToggleText(value);
                });

            addGeneralEntry(query, "config.enchant_enhancement.setting.trident_enchantment_expansion",
                "config.enchant_enhancement.tooltip.trident_enchantment_expansion",
                () -> uiTridentEnchantmentExpansion, value -> {
                    uiTridentEnchantmentExpansion = value;
                    if (!isReadOnly) EnchantmentConfig.setTridentEnchantmentExpansion(value);
                    return getToggleText(value);
                });

            addGeneralEntry(query, "config.enchant_enhancement.setting.axe_enchantment_expansion",
                "config.enchant_enhancement.tooltip.axe_enchantment_expansion",
                () -> uiAxeEnchantmentExpansion, value -> {
                    uiAxeEnchantmentExpansion = value;
                    if (!isReadOnly) EnchantmentConfig.setAxeEnchantmentExpansion(value);
                    return getToggleText(value);
                });

            addGeneralEntry(query, "config.enchant_enhancement.setting.bow_enchantment_expansion",
                "config.enchant_enhancement.tooltip.bow_enchantment_expansion",
                () -> uiBowLootingEnchantment, value -> {
                    uiBowLootingEnchantment = value;
                    if (!isReadOnly) EnchantmentConfig.setBowLootingEnchantment(value);
                    return getToggleText(value);
                });

            addGeneralEntry(query, "config.enchant_enhancement.setting.infinity_without_arrow",
                "config.enchant_enhancement.tooltip.infinity_without_arrow",
                () -> uiInfinityWithoutArrow, value -> {
                    uiInfinityWithoutArrow = value;
                    if (!isReadOnly) EnchantmentConfig.setInfinityWithoutArrow(value);
                    return getToggleText(value);
                });

            addNumericEntry(query, "config.enchant_enhancement.setting.durability_base_divisor",
                "config.enchant_enhancement.tooltip.durability_base_divisor",
                uiDurabilityBaseDivisor, value -> {
                    uiDurabilityBaseDivisor = value;
                    if (!isReadOnly) EnchantmentConfig.setDurabilityBaseDivisor(value);
                });

            addNumericEntry(query, "config.enchant_enhancement.setting.durability_toughness_factor",
                "config.enchant_enhancement.tooltip.durability_toughness_factor",
                uiDurabilityToughnessFactor, value -> {
                    uiDurabilityToughnessFactor = value;
                    if (!isReadOnly) EnchantmentConfig.setDurabilityToughnessFactor(value);
                });

            Component resetLabel = Component.translatable("config.enchant_enhancement.button.reset");
            if (matches(query, resetLabel)) {
                listWidget.addListEntry(new ResetButtonEntry());
            }
            clampListScroll();
            return;
        }

        if (enchantmentGroups.isEmpty()) {
            initializeGroups();
        }

        if (query.isEmpty()) {
            for (Map.Entry<String, List<ResourceLocation>> groupEntry : enchantmentGroups.entrySet()) {
                String groupName = groupEntry.getKey();
                List<ResourceLocation> ids = groupEntry.getValue();
                if (ids.isEmpty()) continue;

                listWidget.addListEntry(new GroupEntry(groupName));
                if (groupExpandedStates.getOrDefault(groupName, false)) {
                    for (ResourceLocation enchantmentId : ids) {
                        Integer level = enchantmentLevels.get(enchantmentId);
                        if (level != null) {
                            listWidget.addListEntry(new EnchantmentEntry(enchantmentId, level, true));
                        }
                    }
                }
            }
        } else {
            for (Map.Entry<ResourceLocation, Integer> entry : enchantmentLevels.entrySet()) {
                if (getEnchantmentDisplayName(entry.getKey()).toLowerCase(Locale.ROOT).contains(query)) {
                    listWidget.addListEntry(new EnchantmentEntry(entry.getKey(), entry.getValue(), false));
                }
            }
        }

        listWidget.addListEntry(new RestoreDefaultsEntry());
        clampListScroll();
    }

    private void clampListScroll() {
        int maxScroll = listWidget.getMaxScroll();
        if (listWidget.getScrollAmount() > maxScroll) {
            listWidget.setScrollAmount(maxScroll);
        }
        listWidget.resetSmoothScroll();
    }

    private void addGeneralEntry(String query, String labelKey, String tooltipKey,
                                 java.util.function.BooleanSupplier getter,
                                 Function<Boolean, Component> onToggle) {
        Component label = Component.translatable(labelKey);
        if (!matches(query, label)) return;

        Component tooltip = tooltipKey == null ? null : Component.translatable(tooltipKey);
        listWidget.addListEntry(new GeneralSettingEntry(label, getter.getAsBoolean(), onToggle, tooltip));
    }

    private void addNumericEntry(String query, String labelKey, String tooltipKey,
                                 double initialValue, java.util.function.DoubleConsumer onChange) {
        Component label = Component.translatable(labelKey);
        if (!matches(query, label)) return;

        Component tooltip = tooltipKey == null ? null : Component.translatable(tooltipKey);
        listWidget.addListEntry(new NumericSettingEntry(label, initialValue, onChange, tooltip));
    }

    private boolean matches(String query, Component label) {
        return query.isEmpty() || label.getString().toLowerCase(Locale.ROOT).contains(query);
    }

    private void handleResetButton() {
        if (resetButtonState == 0) {
            resetButtonState = 1;
            updateListContent();
        } else if (resetButtonState == 1) {
            resetButtonState = 2;
            resetButtonTime = System.currentTimeMillis();

            uiMergeHighEnchantments = true;
            uiLootHighEnchantments = true;
            uiCreatureHighEnchantmentArmor = false;
            uiArmorProtectionCompatibility = true;
            uiWeaponEnchantmentCompatibility = true;
            uiAxeEnchantmentExpansion = false;
            uiBowLootingEnchantment = true;
            uiTridentEnchantmentExpansion = true;
            uiInfinityWithoutArrow = true;
            uiDurabilityBaseDivisor = 4.0;
            uiDurabilityToughnessFactor = 0.2;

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
            updateListContent();
        }
    }

    private void handleRestoreDefaultsButton() {
        if (restoreDefaultsButtonState == 0) {
            restoreDefaultsButtonState = 1;
            updateListContent();
        } else if (restoreDefaultsButtonState == 1) {
            restoreDefaultsButtonState = 2;
            restoreDefaultsButtonTime = System.currentTimeMillis();

            if (!isReadOnly) {
                EnchantmentConfig.resetToDefaults();
                enchantmentLevels.clear();
                enchantmentLevels.putAll(EnchantmentConfig.getAllLevels());
            } else {
                enchantmentLevels.clear();
                enchantmentLevels.putAll(EnchantmentConfig.getDefaultLevels());
            }

            this.uiMergeHighEnchantments = true;
            this.uiLootHighEnchantments = true;
            this.uiCreatureHighEnchantmentArmor = false;
            this.uiArmorProtectionCompatibility = true;
            this.uiWeaponEnchantmentCompatibility = true;
            this.uiAxeEnchantmentExpansion = true;
            this.uiBowLootingEnchantment = true;
            this.uiTridentEnchantmentExpansion = true;
            this.uiInfinityWithoutArrow = true;
            this.uiDurabilityBaseDivisor = 4.0;
            this.uiDurabilityToughnessFactor = 0.2;

            groupExpandedStates.clear();
            initializeGroups();
            updateListContent();
        }
    }

    private void saveChanges() {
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
            generalConfig.put("durabilityBaseDivisor", uiDurabilityBaseDivisor);
            generalConfig.put("durabilityToughnessFactor", uiDurabilityToughnessFactor);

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
        onClose();
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (resetButtonState == 2 && System.currentTimeMillis() - resetButtonTime > 3000) {
            resetButtonState = 0;
        }
        if (restoreDefaultsButtonState == 2 && System.currentTimeMillis() - restoreDefaultsButtonTime > 3000) {
            restoreDefaultsButtonState = 0;
        }
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context);
        renderTopBar(context, mouseX, mouseY, delta);

        if (listWidget != null) {
            listWidget.render(context, mouseX, mouseY, delta);
            listWidget.updateSmoothScroll(delta);
        }
        if (searchField != null) {
            searchField.render(context, mouseX, mouseY, delta);
        }

        int footerY = this.height - FOOTER_HEIGHT;
        context.fill(0, footerY - 1, this.width, footerY, 0xFF555555);

        super.render(context, mouseX, mouseY, delta);

        if (listWidget != null) {
            Component tooltip = listWidget.getTooltipAt(mouseX, mouseY);
            if (tooltip != null) {
                drawTooltip(context, tooltip, mouseX, mouseY);
            }
        }
    }

    private void renderTopBar(GuiGraphics context, int mouseX, int mouseY, float delta) {
        int tabsRight = this.width - 6;

        long now = System.currentTimeMillis();
        float dt = lastFrameMs == 0 ? 0.016f
            : Mth.clamp((now - lastFrameMs) / 1000f, 0.001f, 0.1f);
        lastFrameMs = now;
        float smooth = 1f - (float) Math.exp(-18f * dt);

        int selected = currentTab.ordinal();
        selectedVisual = Mth.lerp(smooth, selectedVisual, selected);
        if (Math.abs(selectedVisual - selected) < 0.01) selectedVisual = selected;

        context.enableScissor(tabsLeft, 0, tabsRight, TOP_BAR_HEIGHT);
        int cursorX = 0;
        int hoveredTab = -1;
        for (int i = 0; i < TAB_KEYS.length; i++) {
            int tabWidth = getTabWidth(i);
            int tabX = tabsLeft + cursorX;
            if (mouseX >= tabX && mouseX < tabX + tabWidth && mouseY >= 0 && mouseY < TOP_BAR_HEIGHT) {
                hoveredTab = i;
            }
            context.fill(tabX, 0, tabX + tabWidth, TOP_BAR_HEIGHT,
                i == hoveredTab ? 0x20000000 : 0x10000000);
            cursorX += tabWidth;
        }

        int selIndex = Mth.clamp((int) Math.floor(selectedVisual), 0, TAB_KEYS.length - 1);
        float selFrac = (float) (selectedVisual - selIndex);
        int nextIndex = Math.min(selIndex + 1, TAB_KEYS.length - 1);
        float highlightX = tabsLeft + Mth.lerp(selFrac, (float) tabStart(selIndex), (float) tabStart(nextIndex));
        float highlightW = Mth.lerp(selFrac, (float) getTabWidth(selIndex), (float) getTabWidth(nextIndex));
        context.fill((int) highlightX, 0, (int) (highlightX + highlightW), TOP_BAR_HEIGHT, 0x30000000);
        context.fill((int) highlightX, TOP_BAR_HEIGHT - 2,
            (int) (highlightX + highlightW), TOP_BAR_HEIGHT, 0xFFB5F0C6);

        cursorX = 0;
        for (int i = 0; i < TAB_KEYS.length; i++) {
            int tabWidth = getTabWidth(i);
            int tabX = tabsLeft + cursorX;
            String tabText = Component.translatable(TAB_KEYS[i]).getString();
            int textColor = i == selected ? 0xFFFFFFFF : (i == hoveredTab ? 0xFFD8D8D8 : 0xFFA0A0A0);
            context.drawCenteredString(this.font, tabText, tabX + tabWidth / 2, 7, textColor);
            cursorX += tabWidth;
        }
        context.disableScissor();

        context.fill(0, TOP_BAR_HEIGHT, this.width, TOP_BAR_HEIGHT + 1, 0xFF555555);
    }

    private int getTabWidth(int index) {
        String text = Component.translatable(TAB_KEYS[index]).getString();
        return Math.max(62, this.font.width(text) + 16);
    }

    private int tabStart(int index) {
        int x = 0;
        for (int i = 0; i < index; i++) {
            x += getTabWidth(i);
        }
        return x;
    }

    private boolean handleTabClick(double mouseX, double mouseY, int button) {
        if (button != 0 || mouseY < 0 || mouseY >= TOP_BAR_HEIGHT
            || mouseX < tabsLeft || mouseX >= this.width - 6) {
            return false;
        }

        int localX = (int) mouseX - tabsLeft;
        int cursor = 0;
        for (int i = 0; i < TAB_KEYS.length; i++) {
            int width = getTabWidth(i);
            if (localX >= cursor && localX < cursor + width) {
                if (currentTab.ordinal() != i) {
                    playClickSound();
                    switchTab(Tab.values()[i]);
                }
                return true;
            }
            cursor += width;
        }
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics context) {
        this.renderDirtBackground(context);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (searchField != null && !searchField.isMouseOver(mouseX, mouseY)) {
            searchField.setFocused(false);
            if (getFocused() == searchField) {
                setFocused(null);
            }
        }
        if (handleTabClick(mouseX, mouseY, button)) {
            return true;
        }
        if (listWidget != null && listWidget.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (handled) {
            for (EditBox field : activeFields) {
                field.setFocused(false);
            }
        }
        return handled;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (listWidget != null && listWidget.mouseDragged(mouseX, mouseY, button, deltaX, deltaY)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (listWidget != null && listWidget.mouseReleased(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (listWidget != null && listWidget.mouseScrolled(mouseX, mouseY, amount)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, amount);
    }

    private void registerField(EditBox field) {
        activeFields.add(field);
        this.addWidget(field);
    }

    private void clearEntryFields() {
        for (EditBox field : activeFields) {
            if (getFocused() == field) {
                setFocused(null);
            }
            this.removeWidget(field);
        }
        activeFields.clear();
    }

    private void focusField(EditBox field) {
        if (searchField != null) {
            searchField.setFocused(false);
        }
        for (EditBox other : activeFields) {
            if (other != field) {
                other.setFocused(false);
            }
        }
        field.setFocused(true);
        setFocused(field);
    }

    public void playClickSound() {
        Minecraft client = Minecraft.getInstance();
        if (client != null) {
            client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    private void drawTooltip(GuiGraphics context, Component text, int mouseX, int mouseY) {
        List<String> lines = wrapTooltip(text.getString(), 200);
        int boxWidth = 0;
        for (String line : lines) {
            boxWidth = Math.max(boxWidth, this.font.width(line));
        }
        boxWidth += 6;
        int boxHeight = lines.size() * this.font.lineHeight + 6;

        int x = mouseX + 10;
        int y = mouseY + 12;
        if (x + boxWidth > this.width) x = mouseX - 10 - boxWidth;
        if (y + boxHeight > this.height) y = mouseY - 12 - boxHeight;
        x = Mth.clamp(x, 0, Math.max(0, this.width - boxWidth));
        y = Mth.clamp(y, 0, Math.max(0, this.height - boxHeight));

        context.fill(x, y, x + boxWidth, y + boxHeight, 0xF0101014);
        for (int i = 0; i < lines.size(); i++) {
            context.drawString(this.font, lines.get(i), x + 3, y + 3 + i * this.font.lineHeight, 0xFFE6E6E6);
        }
    }

    private List<String> wrapTooltip(String text, int maxWidth) {
        List<String> result = new ArrayList<>();
        for (String paragraph : text.split("\n", -1)) {
            List<String> lines = new ArrayList<>();
            StringBuilder line = new StringBuilder();
            int lastSpace = -1;
            for (int index = 0; index < paragraph.length(); index++) {
                char c = paragraph.charAt(index);
                if (this.font.width(line + String.valueOf(c)) > maxWidth && line.length() > 0) {
                    if (lastSpace > 0) {
                        String rest = line.substring(lastSpace + 1);
                        lines.add(line.substring(0, lastSpace));
                        line.setLength(0);
                        line.append(rest);
                    } else {
                        lines.add(line.toString());
                        line.setLength(0);
                    }
                    lastSpace = -1;
                }
                if (c == ' ') lastSpace = line.length();
                line.append(c);
            }
            if (line.length() > 0) lines.add(line.toString());
            if (lines.isEmpty()) lines.add("");
            result.addAll(lines);
        }
        return result.isEmpty() ? List.of("") : result;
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

    private static void drawBorder(GuiGraphics context, int x, int y, int width, int height, int color) {
        context.fill(x, y, x + width, y + 1, color);
        context.fill(x, y + height - 1, x + width, y + height, color);
        context.fill(x, y, x + 1, y + height, color);
        context.fill(x + width - 1, y, x + width, y + height, color);
    }

    private class StyledButton extends AbstractWidget {
        private final Runnable onPress;

        private StyledButton(int x, int y, int width, int height, Component message, Runnable onPress) {
            super(x, y, width, height, message);
            this.onPress = onPress;
        }

        @Override
        public void playDownSound(SoundManager soundManager) {
            ConfigScreen.this.playClickSound();
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (this.active && this.visible && button == 0 && this.isMouseOver(mouseX, mouseY)) {
                this.playDownSound(Minecraft.getInstance().getSoundManager());
                this.onPress.run();
                return true;
            }
            return false;
        }

        @Override
        protected void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
            context.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x20000000);
            int borderColor = this.isHovered ? 0xFFFFFFFF : 0xFFA0A0A0;
            drawBorder(context, getX(), getY(), getWidth(), getHeight(), borderColor);
            context.drawCenteredString(ConfigScreen.this.font, getMessage(),
                getX() + getWidth() / 2, getY() + (getHeight() - 8) / 2, 0xFFFFFFFF);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    private abstract class OptionEntry extends EnchantmentListWidget.EntryBridge {
        private float hoverAnim = 0f;
        private Component tooltip;
        private int lastX, lastY, lastW, lastH;

        protected void setTooltip(Component tooltip) {
            this.tooltip = tooltip;
        }

        public Component getTooltipAt(double mouseX, double mouseY) {
            if (this.tooltip == null) return null;
            if (mouseX < lastX || mouseX > lastX + lastW || mouseY < lastY || mouseY > lastY + lastH) {
                return null;
            }
            return this.tooltip;
        }

        protected int controlX(int x, int entryWidth) {
            return x + entryWidth - CONTROL_WIDTH - 10;
        }

        protected int controlY(int y) {
            return y + 2;
        }

        protected void renderFieldFrame(GuiGraphics context, int x, int y, boolean focused) {
            context.fill(x, y, x + CONTROL_WIDTH, y + CONTROL_HEIGHT, 0x20000000);
            drawBorder(context, x, y, CONTROL_WIDTH, CONTROL_HEIGHT,
                focused ? 0xFFFFFFFF : 0xFFA0A0A0);
        }

        protected void renderLabel(GuiGraphics context, Component label, int x, int y) {
            if (label != null) {
                context.drawString(ConfigScreen.this.font, label, x, y + 8, 0xFFFFFFFF);
            }
        }

        @Override
        public void render(GuiGraphics context, int index, int y, int x, int entryWidth, int entryHeight,
                           int mouseX, int mouseY, boolean hovered, float delta) {
            lastX = x;
            lastY = y;
            lastW = entryWidth;
            lastH = entryHeight;

            boolean isHovered = mouseX >= x && mouseX <= x + entryWidth
                && mouseY >= y && mouseY < y + entryHeight;
            hoverAnim = Mth.lerp(0.1f, hoverAnim, isHovered ? 1f : 0f);
            if (hoverAnim > 0.01f) {
                int alpha = (int) (26 * hoverAnim);
                context.fill(x - 10, y, x + entryWidth + 10, y + entryHeight + 2,
                    (alpha << 24) | 0xFFFFFF);
            }

            renderContent(context, index, y, x, entryWidth, entryHeight, mouseX, mouseY, isHovered, delta);
        }

        protected abstract void renderContent(GuiGraphics context, int index, int y, int x, int entryWidth,
                                              int entryHeight, int mouseX, int mouseY, boolean hovered, float delta);
    }

    public class EnchantmentEntry extends OptionEntry {
        private final ResourceLocation enchantmentId;
        private final EditBox levelField;
        private final boolean indented;

        public EnchantmentEntry(ResourceLocation enchantmentId, int initialLevel, boolean indented) {
            this.enchantmentId = enchantmentId;
            this.indented = indented;

            this.levelField = new EditBox(ConfigScreen.this.font, 0, 0, CONTROL_WIDTH - 8, 12, Component.empty());
            this.levelField.setMaxLength(3);
            this.levelField.setTextColor(0xFFFFFF);
            this.levelField.setTextColorUneditable(0xFFFFFF);
            this.levelField.setBordered(false);
            this.levelField.setValue(String.valueOf(initialLevel));
            this.levelField.setResponder(text -> {
                try {
                    int newLevel = Integer.parseInt(text);
                    if (newLevel >= 1 && newLevel <= 255) {
                        ConfigScreen.this.enchantmentLevels.put(enchantmentId, newLevel);
                        this.levelField.setTextColor(0xFFFFFF);
                    } else {
                        this.levelField.setTextColor(0xFF6666);
                    }
                } catch (NumberFormatException e) {
                    this.levelField.setTextColor(0xFF6666);
                }
            });
            ConfigScreen.this.registerField(this.levelField);
        }

        @Override
        protected void renderContent(GuiGraphics context, int index, int y, int x, int entryWidth, int entryHeight,
                                     int mouseX, int mouseY, boolean hovered, float delta) {
            context.drawString(ConfigScreen.this.font, getEnchantmentDisplayName(enchantmentId),
                x + (indented ? 18 : 0), y + 8, indented ? 0xFFB0B0B0 : 0xFFFFFFFF);

            int bx = controlX(x, entryWidth);
            int by = controlY(y);
            renderFieldFrame(context, bx, by,
                this.levelField.isFocused() || this.levelField.isMouseOver(mouseX, mouseY));

            this.levelField.setX(bx + 4);
            this.levelField.setY(by + 6);
            this.levelField.render(context, mouseX, mouseY, delta);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (this.levelField.mouseClicked(mouseX, mouseY, button)) {
                ConfigScreen.this.focusField(this.levelField);
                return true;
            }
            return false;
        }

        public EditBox getField() {
            return this.levelField;
        }

        public boolean isFieldHovered(double mouseX, double mouseY) {
            return this.levelField.isMouseOver(mouseX, mouseY);
        }
    }

    public class GeneralSettingEntry extends OptionEntry {
        private final Component label;
        private boolean value;
        private final Function<Boolean, Component> onToggle;
        private StyledButton toggleButton;

        public GeneralSettingEntry(Component label, boolean initialValue,
                                   Function<Boolean, Component> onToggle, Component tooltip) {
            this.label = label;
            this.value = initialValue;
            this.onToggle = onToggle;
            setTooltip(tooltip);
            this.toggleButton = new StyledButton(0, 0, CONTROL_WIDTH, CONTROL_HEIGHT,
                onToggle.apply(initialValue), () -> {
                    this.value = !this.value;
                    this.toggleButton.setMessage(onToggle.apply(this.value));
                });
        }

        @Override
        protected void renderContent(GuiGraphics context, int index, int y, int x, int entryWidth, int entryHeight,
                                     int mouseX, int mouseY, boolean hovered, float delta) {
            renderLabel(context, label, x, y);
            this.toggleButton.setX(controlX(x, entryWidth));
            this.toggleButton.setY(controlY(y));
            this.toggleButton.render(context, mouseX, mouseY, delta);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            return this.toggleButton.mouseClicked(mouseX, mouseY, button);
        }
    }

    public class NumericSettingEntry extends OptionEntry {
        private final Component label;
        private final EditBox valueField;
        private final java.util.function.DoubleConsumer onChange;

        public NumericSettingEntry(Component label, double initialValue,
                                   java.util.function.DoubleConsumer onChange, Component tooltip) {
            this.label = label;
            this.onChange = onChange;
            setTooltip(tooltip);
            this.valueField = new EditBox(ConfigScreen.this.font, 0, 0, CONTROL_WIDTH - 8, 12, Component.empty());
            this.valueField.setMaxLength(10);
            this.valueField.setTextColor(0xFFFFFF);
            this.valueField.setTextColorUneditable(0xFFFFFF);
            this.valueField.setBordered(false);
            this.valueField.setValue(formatNumber(initialValue));
            this.valueField.setResponder(text -> {
                Double parsed = parseNumber(text);
                if (parsed != null) {
                    this.valueField.setTextColor(0xFFFFFF);
                    this.onChange.accept(parsed);
                } else {
                    this.valueField.setTextColor(0xFF6666);
                }
            });
            ConfigScreen.this.registerField(this.valueField);
        }

        private String formatNumber(double value) {
            if (value == Math.rint(value)) {
                return String.valueOf((long) value);
            }
            return String.valueOf(value);
        }

        private Double parseNumber(String text) {
            if (text == null) return null;
            String trimmed = text.trim();
            if (trimmed.isEmpty()) return null;
            try {
                double parsed = Double.parseDouble(trimmed);
                if (Double.isNaN(parsed) || Double.isInfinite(parsed) || parsed < 0.0) {
                    return null;
                }
                return parsed;
            } catch (NumberFormatException e) {
                return null;
            }
        }

        @Override
        protected void renderContent(GuiGraphics context, int index, int y, int x, int entryWidth, int entryHeight,
                                     int mouseX, int mouseY, boolean hovered, float delta) {
            renderLabel(context, label, x, y);
            int bx = controlX(x, entryWidth);
            int by = controlY(y);
            renderFieldFrame(context, bx, by,
                this.valueField.isFocused() || this.valueField.isMouseOver(mouseX, mouseY));
            this.valueField.setX(bx + 4);
            this.valueField.setY(by + 6);
            this.valueField.render(context, mouseX, mouseY, delta);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (this.valueField.mouseClicked(mouseX, mouseY, button)) {
                ConfigScreen.this.focusField(this.valueField);
                return true;
            }
            return false;
        }
    }

    public class GroupEntry extends OptionEntry {
        private final String groupName;

        public GroupEntry(String groupName) {
            this.groupName = groupName;
        }

        @Override
        protected void renderContent(GuiGraphics context, int index, int y, int x, int entryWidth, int entryHeight,
                                     int mouseX, int mouseY, boolean hovered, float delta) {
            context.drawString(ConfigScreen.this.font,
                Component.translatable("config.enchant_enhancement.group." + groupName),
                x, y + 8, 0xFFFFFFFF);

            boolean expanded = groupExpandedStates.getOrDefault(groupName, false);
            String symbol = expanded ? "-" : "+";
            int symbolX = x + entryWidth - 10 - ConfigScreen.this.font.width(symbol);
            context.drawString(ConfigScreen.this.font, symbol, symbolX, y + 9, 0xFFFFFFFF);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            boolean current = groupExpandedStates.getOrDefault(groupName, false);
            groupExpandedStates.put(groupName, !current);
            playClickSound();
            updateListContent();
            return true;
        }
    }

    public class ResetButtonEntry extends OptionEntry {
        private final StyledButton resetButton;

        public ResetButtonEntry() {
            this.resetButton = new StyledButton(0, 0, CONTROL_WIDTH, CONTROL_HEIGHT,
                resetButtonText(), ConfigScreen.this::handleResetButton);
        }

        private Component resetButtonText() {
            if (resetButtonState == 1) {
                return Component.translatable("config.enchant_enhancement.button.reset_confirm")
                    .withStyle(style -> style.withColor(0xFFFC887E));
            }
            if (resetButtonState == 2) {
                return Component.translatable("config.enchant_enhancement.button.reset_done")
                    .withStyle(style -> style.withColor(0xFFB5F0C6));
            }
            return Component.translatable("config.enchant_enhancement.button.reset")
                .withStyle(style -> style.withColor(0xFFFC887E));
        }

        @Override
        protected void renderContent(GuiGraphics context, int index, int y, int x, int entryWidth, int entryHeight,
                                     int mouseX, int mouseY, boolean hovered, float delta) {
            renderLabel(context, Component.translatable("config.enchant_enhancement.button.reset"), x, y);
            this.resetButton.setMessage(resetButtonText());
            this.resetButton.setX(controlX(x, entryWidth));
            this.resetButton.setY(controlY(y));
            this.resetButton.render(context, mouseX, mouseY, delta);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            return this.resetButton.mouseClicked(mouseX, mouseY, button);
        }
    }

    public class RestoreDefaultsEntry extends OptionEntry {
        private final StyledButton restoreButton;

        public RestoreDefaultsEntry() {
            this.restoreButton = new StyledButton(0, 0, CONTROL_WIDTH, CONTROL_HEIGHT,
                restoreButtonText(), ConfigScreen.this::handleRestoreDefaultsButton);
        }

        private Component restoreButtonText() {
            if (restoreDefaultsButtonState == 1) {
                return Component.translatable("config.enchant_enhancement.button.restore_confirm")
                    .withStyle(style -> style.withColor(0xFFFC887E));
            }
            if (restoreDefaultsButtonState == 2) {
                return Component.translatable("config.enchant_enhancement.button.restore_done")
                    .withStyle(style -> style.withColor(0xFFB5F0C6));
            }
            return Component.translatable("config.enchant_enhancement.button.restore")
                .withStyle(style -> style.withColor(0xFFFC887E));
        }

        @Override
        protected void renderContent(GuiGraphics context, int index, int y, int x, int entryWidth, int entryHeight,
                                     int mouseX, int mouseY, boolean hovered, float delta) {
            renderLabel(context, Component.translatable("config.enchant_enhancement.button.restore"), x, y);
            this.restoreButton.setMessage(restoreButtonText());
            this.restoreButton.setX(controlX(x, entryWidth));
            this.restoreButton.setY(controlY(y));
            this.restoreButton.render(context, mouseX, mouseY, delta);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            return this.restoreButton.mouseClicked(mouseX, mouseY, button);
        }
    }

    public class EnchantmentListWidget extends AbstractSelectionList<EnchantmentListWidget.EntryBridge> {
        public abstract static class EntryBridge extends AbstractSelectionList.Entry<EntryBridge> {
        }

        private double targetScroll = 0;
        private boolean smoothScrolling = false;
        private boolean scrollbarDragging = false;

        public EnchantmentListWidget(Minecraft minecraft, int width, int height, int top) {
            super(minecraft, width, height, top, top + height, ROW_HEIGHT);
        }

        public void addListEntry(EntryBridge entry) {
            this.addEntry(entry);
        }

        public void clearEntriesPublic() {
            this.clearEntries();
        }

        public void resetSmoothScroll() {
            this.targetScroll = this.getScrollAmount();
            this.smoothScrolling = false;
        }

        @Override
        public void updateNarration(NarrationElementOutput output) {
        }

        @Override
        public int getRowWidth() {
            return this.width - 20;
        }

        @Override
        public int getRowLeft() {
            return this.x0 + 10;
        }

        @Override
        protected int getScrollbarPosition() {
            return this.x1 - 6;
        }

        @Override
        protected void renderSelection(GuiGraphics context, int top, int height, int borderColor, int fillColor, int unused) {
        }

        @Override
        public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
            context.enableScissor(this.x0, this.y0, this.x1, this.y1);
            this.renderList(context, mouseX, mouseY, delta);
            context.disableScissor();

            int viewHeight = this.height;
            int contentHeight = this.getMaxScroll() + viewHeight;
            if (contentHeight > viewHeight) {
                int barX = this.getScrollbarPosition();
                int barHeight = Math.max(32, (int) ((float) (viewHeight * viewHeight) / contentHeight));
                barHeight = Math.min(barHeight, viewHeight);
                int barTop = this.y0 + (int) (this.getScrollAmount() * (viewHeight - barHeight)
                    / Math.max(1, this.getMaxScroll()));

                context.fill(barX, this.y0, barX + 6, this.y0 + viewHeight, 0x80000000);
                context.fill(barX, barTop, barX + 6, barTop + barHeight, 0xA0FFFFFF);
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button == 0 && this.getMaxScroll() > 0) {
                int barX = this.getScrollbarPosition();
                if (mouseX >= barX && mouseX <= barX + 6
                    && mouseY >= this.y0 && mouseY <= this.y0 + this.height) {
                    this.scrollbarDragging = true;
                    return true;
                }
            }

            EditBox hit = null;
            for (EntryBridge entry : this.children()) {
                if (entry instanceof EnchantmentEntry enchantment && enchantment.isFieldHovered(mouseX, mouseY)) {
                    hit = enchantment.getField();
                }
            }
            for (EditBox field : ConfigScreen.this.activeFields) {
                field.setFocused(field == hit);
            }
            if (hit != null) {
                ConfigScreen.this.setFocused(hit);
            }

            return super.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
            if (this.scrollbarDragging) {
                int viewHeight = this.height;
                int contentHeight = this.getMaxScroll() + viewHeight;
                if (contentHeight > viewHeight) {
                    int barHeight = Math.max(32, (int) ((float) (viewHeight * viewHeight) / contentHeight));
                    barHeight = Math.min(barHeight, viewHeight);
                    double scale = Math.max(1.0, this.getMaxScroll() / (double) Math.max(1, viewHeight - barHeight));
                    this.setScrollAmount(this.getScrollAmount() + deltaY * scale);
                }
                return true;
            }
            return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        }

        @Override
        public boolean mouseReleased(double mouseX, double mouseY, int button) {
            this.scrollbarDragging = false;
            return super.mouseReleased(mouseX, mouseY, button);
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
            this.targetScroll = Mth.clamp(this.getScrollAmount() - amount * 80.0, 0, this.getMaxScroll());
            this.smoothScrolling = true;
            return true;
        }

        public void updateSmoothScroll(float delta) {
            if (this.smoothScrolling) {
                double current = this.getScrollAmount();
                if (Math.abs(current - this.targetScroll) < 0.5) {
                    this.setScrollAmount(this.targetScroll);
                    this.smoothScrolling = false;
                } else {
                    this.setScrollAmount(Mth.lerp(0.5f * delta, current, this.targetScroll));
                }
            } else {
                this.targetScroll = this.getScrollAmount();
            }
        }

        public Component getTooltipAt(double mouseX, double mouseY) {
            if (mouseX < this.x0 || mouseX > this.x1
                || mouseY < this.y0 || mouseY > this.y0 + this.height) {
                return null;
            }
            for (EntryBridge entry : this.children()) {
                if (entry instanceof OptionEntry option) {
                    Component tooltip = option.getTooltipAt(mouseX, mouseY);
                    if (tooltip != null) {
                        return tooltip;
                    }
                }
            }
            return null;
        }
    }
}
