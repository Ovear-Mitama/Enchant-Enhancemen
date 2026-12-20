package enchant.enhancement.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import enchant.enhancement.platform.EnchantEnhancementPlatform;
import net.minecraft.resources.ResourceLocation;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class EnchantmentConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path configDir() {
        return EnchantEnhancementPlatform.getConfigDir().resolve("enchant_enhancement");
    }

    private static Path configFile() {
        return configDir().resolve("config.json");
    }
    private static final Map<String, Integer> MAX_LEVELS = new HashMap<>();
    private static final Map<String, Integer> DEFAULT_LEVELS = new HashMap<>();
    // 常规配置
    private static boolean mergeHighEnchantments = true;
    private static boolean lootHighEnchantments = true;
    private static boolean creatureHighEnchantmentArmor = false;
    private static boolean armorProtectionCompatibility = true;
    private static boolean weaponEnchantmentCompatibility = true;
    private static boolean axeEnchantmentExpansion = true;
    private static boolean bowLootingEnchantment = true;
    private static boolean tridentEnchantmentExpansion = true;
    private static boolean infinityWithoutArrow = true;
    // 保护类附魔的最大减伤比例（百分比，0-100）
    private static int maxProtectionReduction = 90;
    private static double durabilityBaseDivisor = 4.0;
    private static double durabilityToughnessFactor = 0.2;
    private static boolean loaded = false;
    // 同步相关
    private static boolean isServer = false;
    private static boolean isConfigSynced = false;
    
    public static Integer getMaxLevel(ResourceLocation enchantmentId) {
        loadIfNeeded();
        return MAX_LEVELS.get(enchantmentId.toString());
    }
    
    public static Integer getDefaultLevel(ResourceLocation enchantmentId) {
        loadIfNeeded();
        return DEFAULT_LEVELS.get(enchantmentId.toString());
    }
    
    public static void setMaxLevel(ResourceLocation enchantmentId, int level) {
        loadIfNeeded();
        MAX_LEVELS.put(enchantmentId.toString(), level);
    }
    
    private static void ensureConfigDir() throws IOException {
        if (!Files.exists(configDir())) {
            Files.createDirectories(configDir());
        }
    }
    
    public static void save() {
        try {
            ensureConfigDir();
            Map<String, Object> configMap = new HashMap<>();
            Map<String, Object> generalConfig = new HashMap<>();
            generalConfig.put("mergeHighEnchantments", mergeHighEnchantments);
            generalConfig.put("lootHighEnchantments", lootHighEnchantments);
            generalConfig.put("creatureHighEnchantmentArmor", creatureHighEnchantmentArmor);
            generalConfig.put("armorProtectionCompatibility", armorProtectionCompatibility);
            generalConfig.put("weaponEnchantmentCompatibility", weaponEnchantmentCompatibility);
            generalConfig.put("axeEnchantmentExpansion", axeEnchantmentExpansion);
            generalConfig.put("bowLootingEnchantment", bowLootingEnchantment);
            generalConfig.put("tridentEnchantmentExpansion", tridentEnchantmentExpansion);
            generalConfig.put("infinityWithoutArrow", infinityWithoutArrow);
            generalConfig.put("maxProtectionReduction", maxProtectionReduction);
            generalConfig.put("durabilityBaseDivisor", durabilityBaseDivisor);
            generalConfig.put("durabilityToughnessFactor", durabilityToughnessFactor);
            configMap.put("general", generalConfig);
            configMap.put("enchantments", MAX_LEVELS);
            
            try (BufferedWriter writer = Files.newBufferedWriter(configFile())) {
                GSON.toJson(configMap, writer);
            }
            
            // 如果是服务端（开服的客户端），保存后向所有在线玩家同步配置
            if (isServer) {
                syncConfigToAllPlayers(generalConfig, MAX_LEVELS);
            }
        } catch (IOException e) {
        }
    }
    
    // 直接保存指定的配置到文件（不修改内存中的配置值）
    public static void saveConfigToFile(Map<String, Object> generalConfig, Map<String, Integer> enchantmentsConfig) {
        try {
            ensureConfigDir();
            Map<String, Object> configMap = new HashMap<>();
            configMap.put("general", generalConfig);
            configMap.put("enchantments", enchantmentsConfig);
            
            try (BufferedWriter writer = Files.newBufferedWriter(configFile())) {
                GSON.toJson(configMap, writer);
            }
        } catch (IOException e) {
        }
    }
    
    // 向所有在线玩家同步配置
    private static void syncConfigToAllPlayers(Map<String, Object> generalConfig, Map<String, Integer> enchantmentsConfig) {
        // 通过 ServerPlayerJoinListener 向所有在线玩家推送配置
        enchant.enhancement.event.ServerPlayerJoinListener.syncToAllPlayers(generalConfig, enchantmentsConfig);
    }
    
    public static void load() {
        try {
            ensureConfigDir();
        } catch (IOException e) {
        }
        
        if (Files.exists(configFile())) {
            try (BufferedReader reader = Files.newBufferedReader(configFile())) {
                    // 解析JSON为Map
                    Map<String, Object> configMap = GSON.fromJson(reader, new TypeToken<Map<String, Object>>(){}.getType());
                    if (configMap != null) {
                        // 加载常规配置
                        if (configMap.containsKey("general")) {
                            Object generalObj = configMap.get("general");
                            if (generalObj instanceof Map) {
                                Map<?, ?> generalMap = (Map<?, ?>) generalObj;
                                mergeHighEnchantments = getBoolean(generalMap, "mergeHighEnchantments", true);
                                lootHighEnchantments = getBoolean(generalMap, "lootHighEnchantments", true);
                                creatureHighEnchantmentArmor = getBoolean(generalMap, "creatureHighEnchantmentArmor", false);
                                armorProtectionCompatibility = getBoolean(generalMap, "armorProtectionCompatibility", true);
                                weaponEnchantmentCompatibility = getBoolean(generalMap, "weaponEnchantmentCompatibility", true);
                                axeEnchantmentExpansion = getBoolean(generalMap, "axeEnchantmentExpansion", true);
                                bowLootingEnchantment = getBoolean(generalMap, "bowLootingEnchantment", true);
                                tridentEnchantmentExpansion = getBoolean(generalMap, "tridentEnchantmentExpansion", true);
                                infinityWithoutArrow = getBoolean(generalMap, "infinityWithoutArrow", true);
                                maxProtectionReduction = clampPercent(getInt(generalMap, "maxProtectionReduction", 90));
                                durabilityBaseDivisor = clampBaseDivisor(getDouble(generalMap, "durabilityBaseDivisor", 4.0));
                                durabilityToughnessFactor = clampToughnessFactor(getDouble(generalMap, "durabilityToughnessFactor", 0.2));
                            }
                        }
                        
                        // 加载附魔等级配置
                        if (configMap.containsKey("enchantments")) {
                            Object enchantmentsObj = configMap.get("enchantments");
                            if (enchantmentsObj instanceof Map) {
                                Map<?, ?> enchantmentsMap = (Map<?, ?>) enchantmentsObj;
                                MAX_LEVELS.clear();
                                for (Map.Entry<?, ?> entry : enchantmentsMap.entrySet()) {
                                    if (entry.getKey() instanceof String && entry.getValue() instanceof Number) {
                                        MAX_LEVELS.put((String) entry.getKey(), ((Number) entry.getValue()).intValue());
                                    }
                                }
                            }
                        } else {
                            // 旧格式兼容：直接加载整个Map作为附魔等级
                            MAX_LEVELS.clear();
                            for (Map.Entry<?, ?> entry : configMap.entrySet()) {
                                if (entry.getKey() instanceof String && entry.getValue() instanceof Number) {
                                    MAX_LEVELS.put((String) entry.getKey(), ((Number) entry.getValue()).intValue());
                                }
                            }
                        }
                    } else {
                        initializeDefaults();
                        save();
                    }
                } catch (IOException e) {
                    initializeDefaults();
                    save();
                }
            } else {
                initializeDefaults();
                save();
            }
            
            // 如果附魔等级为空，用默认值初始化
            if (MAX_LEVELS.isEmpty()) {
                initializeDefaults();
                save();
            }
            
            loaded = true;
    }
    
    private static boolean getBoolean(Map<?, ?> map, String key, boolean defaultValue) {
        Object value = map.get(key);
        if (value instanceof Boolean) {
            return (Boolean) value;
        } else if (value instanceof String) {
            return Boolean.parseBoolean((String) value);
        }
        return defaultValue;
    }

    private static int getInt(Map<?, ?> map, String key, int defaultValue) {
        Object value = map.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        } else if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    private static int clampPercent(int value) {
        return Math.max(0, Math.min(100, value));
    }

    private static double getDouble(Map<?, ?> map, String key, double defaultValue) {
        Object value = map.get(key);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        } else if (value instanceof String) {
            try {
                return Double.parseDouble((String) value);
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    private static double clampBaseDivisor(double value) {
        if (Double.isNaN(value) || value < 0.01) {
            return 0.01;
        }
        return value;
    }

    private static double clampToughnessFactor(double value) {
        if (Double.isNaN(value) || value < 0.0) {
            return 0.0;
        }
        return value;
    }

    
    private static void loadIfNeeded() {
        if (!loaded) {
            load();
        }
    }
    
    private static void initializeDefaults() {
        
        // 根据用户要求设置的默认值
        // 格式：附魔ID, 默认等级
        Object[][] enchantmentDefaults = {
            // 设置默认值的附魔
            {"minecraft:efficiency", 5},           // 效率
            {"minecraft:looting", 5},              // 抢夺
            {"minecraft:soul_speed", 3},           // 灵魂疾行
            {"minecraft:quick_charge", 3},         // 快速装填
            {"minecraft:fortune", 5},              // 时运
            {"minecraft:aqua_affinity", 5},        // 水下速掘
            {"minecraft:multishot", 5},            // 多重射击（用户未指定等级，暂定5）
            {"minecraft:loyalty", 3},              // 忠诚
            {"minecraft:knockback", 2},            // 冲击
            {"minecraft:power", 10},               // 力量
            {"minecraft:projectile_protection", 6}, // 弹射物保护
            {"minecraft:sharpness", 10},           // 锋利
            {"minecraft:frost_walker", 3},         // 冰霜行者
            {"minecraft:fire_protection", 6},      // 火焰保护
            {"minecraft:impaling", 8},             // 穿刺
            {"minecraft:luck_of_the_sea", 5},      // 海之眷顾
            {"minecraft:riptide", 3},              // 激流

            {"minecraft:respiration", 5},          // 水下呼吸
            {"minecraft:protection", 6},           // 保护
            {"minecraft:piercing", 4},             // 穿透
            {"minecraft:feather_falling", 5},      // 摔落缓冲
            {"minecraft:swift_sneak", 3},          // 迅捷潜行
            {"minecraft:unbreaking", 5},           // 耐久
            {"minecraft:smite", 5},                // 亡灵杀手
            {"minecraft:lure", 3},                 // 饵钓
            {"minecraft:fire_aspect", 2},          // 火焰附加
            {"minecraft:sweeping_edge", 5},        // 横扫之刃
            {"minecraft:blast_protection", 6},     // 爆炸保护
            {"minecraft:bane_of_arthropods", 5},   // 节肢杀手
            {"minecraft:thorns", 3},               // 荆棘
            {"minecraft:protection", 6},
            {"minecraft:fire_protection", 6},
            {"minecraft:feather_falling", 5},
            {"minecraft:blast_protection", 6},
            {"minecraft:projectile_protection", 6},
            {"minecraft:respiration", 5},
            {"minecraft:aqua_affinity", 5},
            {"minecraft:thorns", 3},
            {"minecraft:soul_speed", 3},
            {"minecraft:swift_sneak", 3},
            {"minecraft:sharpness", 10},
            {"minecraft:smite", 5},
            {"minecraft:bane_of_arthropods", 5},
            {"minecraft:knockback", 2},
            {"minecraft:fire_aspect", 2},
            {"minecraft:looting", 5},
            {"minecraft:sweeping_edge", 5},
            {"minecraft:efficiency", 5},
            {"minecraft:unbreaking", 5},
            {"minecraft:fortune", 5},
            {"minecraft:power", 10},
            {"minecraft:punch", 2},                // 冲击（弓）
            {"minecraft:luck_of_the_sea", 5},
            {"minecraft:lure", 3},
            {"minecraft:loyalty", 3},
            {"minecraft:impaling", 8},
            {"minecraft:riptide", 5},
            {"minecraft:multishot", 5},
            {"minecraft:piercing", 4},

            {"minecraft:density", 5},
            {"minecraft:breach", 5},
            {"minecraft:wind_burst", 3},
        };

        // 精准采集 (silk_touch)
        // 火矢 (flame)
        // 引雷 (channeling)
        // 绑定诅咒 (binding_curse)
        // 深海探索者 (depth_strider)
        // 无限 (infinity)
        // 消失诅咒 (vanishing_curse)
        
        for (Object[] entry : enchantmentDefaults) {
            String idStr = (String) entry[0];
            int maxLevel = (Integer) entry[1];
            MAX_LEVELS.put(idStr, maxLevel);
            // 只在第一次出现时添加到默认值映射，避免重复覆盖
            if (!DEFAULT_LEVELS.containsKey(idStr)) {
                DEFAULT_LEVELS.put(idStr, maxLevel);
            }
        }
    }
    
    public static Map<ResourceLocation, Integer> getAllLevels() {
        loadIfNeeded();
        Map<ResourceLocation, Integer> result = new HashMap<>();
        for (Map.Entry<String, Integer> entry : MAX_LEVELS.entrySet()) {
            ResourceLocation id = ResourceLocation.tryParse(entry.getKey());
            if (id != null) {
                result.put(id, entry.getValue());
            }
        }
        return result;
    }
    
    // 获取默认等级（不触发load）
    public static Map<ResourceLocation, Integer> getDefaultLevels() {
        if (DEFAULT_LEVELS.isEmpty()) {
            initializeDefaults();
        }
        Map<ResourceLocation, Integer> result = new HashMap<>();
        for (Map.Entry<String, Integer> entry : DEFAULT_LEVELS.entrySet()) {
            ResourceLocation id = ResourceLocation.tryParse(entry.getKey());
            if (id != null) {
                result.put(id, entry.getValue());
            }
        }
        return result;
    }
    
    // 常规配置的getter/setter方法
    public static boolean isMergeHighEnchantments() {
        loadIfNeeded();
        return mergeHighEnchantments;
    }
    
    public static void setMergeHighEnchantments(boolean value) {
        loadIfNeeded();
        mergeHighEnchantments = value;
    }
    
    public static boolean isLootHighEnchantments() {
        loadIfNeeded();
        return lootHighEnchantments;
    }
    
    public static void setLootHighEnchantments(boolean value) {
        loadIfNeeded();
        lootHighEnchantments = value;
    }
    


    public static boolean isArmorProtectionCompatibility() {
        loadIfNeeded();
        return armorProtectionCompatibility;
    }

    public static void setArmorProtectionCompatibility(boolean value) {
        loadIfNeeded();
        armorProtectionCompatibility = value;
    }

    public static boolean isWeaponEnchantmentCompatibility() {
        loadIfNeeded();
        return weaponEnchantmentCompatibility;
    }

    public static void setWeaponEnchantmentCompatibility(boolean value) {
        loadIfNeeded();
        weaponEnchantmentCompatibility = value;
    }

    public static boolean isAxeEnchantmentExpansion() {
        loadIfNeeded();
        return axeEnchantmentExpansion;
    }

    public static void setAxeEnchantmentExpansion(boolean value) {
        loadIfNeeded();
        axeEnchantmentExpansion = value;
    }

    public static boolean isBowLootingEnchantment() {
        loadIfNeeded();
        return bowLootingEnchantment;
    }

    public static void setBowLootingEnchantment(boolean value) {
        loadIfNeeded();
        bowLootingEnchantment = value;
    }

    public static boolean isTridentEnchantmentExpansion() {
        loadIfNeeded();
        return tridentEnchantmentExpansion;
    }

    public static void setTridentEnchantmentExpansion(boolean value) {
        loadIfNeeded();
        tridentEnchantmentExpansion = value;
    }



    public static boolean isInfinityWithoutArrow() {
        loadIfNeeded();
        return infinityWithoutArrow;
    }

    public static void setInfinityWithoutArrow(boolean value) {
        loadIfNeeded();
        infinityWithoutArrow = value;
    }

    public static boolean isCreatureHighEnchantmentArmor() {
        loadIfNeeded();
        return creatureHighEnchantmentArmor;
    }

    public static void setCreatureHighEnchantmentArmor(boolean value) {
        loadIfNeeded();
        creatureHighEnchantmentArmor = value;
    }

    /**
     * 保护类附魔的最大减伤比例（百分比，0-100，默认90）。
     * 原版会把所有保护点数固定截断到 20 点（即最多 80% 减伤），
     * 所以把保护等级改高之后没有额外收益；这里不再卡 20 点，
     * 而是用该配置作为新的减伤上限。
     */
    public static int getMaxProtectionReduction() {
        loadIfNeeded();
        return maxProtectionReduction;
    }

    public static void setMaxProtectionReduction(int value) {
        loadIfNeeded();
        maxProtectionReduction = clampPercent(value);
    }

    /** 减伤计算用的比例（0.0-1.0） */
    public static float getMaxProtectionReductionRatio() {
        return getMaxProtectionReduction() / 100.0F;
    }

    public static double getDurabilityBaseDivisor() {
        loadIfNeeded();
        return durabilityBaseDivisor;
    }

    public static void setDurabilityBaseDivisor(double value) {
        loadIfNeeded();
        durabilityBaseDivisor = clampBaseDivisor(value);
    }

    public static double getDurabilityToughnessFactor() {
        loadIfNeeded();
        return durabilityToughnessFactor;
    }

    public static void setDurabilityToughnessFactor(double value) {
        loadIfNeeded();
        durabilityToughnessFactor = clampToughnessFactor(value);
    }
    
    // 同步相关方法
    public static void setIsServer(boolean value) {
        isServer = value;
    }
    
    public static boolean isServer() {
        return isServer;
    }
    
    public static void setConfigSynced(boolean value) {
        isConfigSynced = value;
    }
    
    public static boolean isConfigSynced() {
        return isConfigSynced;
    }
    
    // 同步配置
    public static void syncConfig(Map<String, Object> generalConfig, Map<String, Integer> enchantmentsConfig) {
        // 主机不需要接收自己的同步包
        if (isServer) return;
        
        if (generalConfig != null) {
            mergeHighEnchantments = getBoolean(generalConfig, "mergeHighEnchantments", true);
            lootHighEnchantments = getBoolean(generalConfig, "lootHighEnchantments", true);
            creatureHighEnchantmentArmor = getBoolean(generalConfig, "creatureHighEnchantmentArmor", false);
            armorProtectionCompatibility = getBoolean(generalConfig, "armorProtectionCompatibility", true);
            weaponEnchantmentCompatibility = getBoolean(generalConfig, "weaponEnchantmentCompatibility", true);
            axeEnchantmentExpansion = getBoolean(generalConfig, "axeEnchantmentExpansion", true);
            bowLootingEnchantment = getBoolean(generalConfig, "bowLootingEnchantment", true);
            tridentEnchantmentExpansion = getBoolean(generalConfig, "tridentEnchantmentExpansion", true);
            infinityWithoutArrow = getBoolean(generalConfig, "infinityWithoutArrow", true);
            durabilityBaseDivisor = clampBaseDivisor(getDouble(generalConfig, "durabilityBaseDivisor", 4.0));
            durabilityToughnessFactor = clampToughnessFactor(getDouble(generalConfig, "durabilityToughnessFactor", 0.2));
        }
        
        if (enchantmentsConfig != null) {
            MAX_LEVELS.clear();
            MAX_LEVELS.putAll(enchantmentsConfig);
        }
        
        isConfigSynced = true;
    }
    
    public static void resetToDefaults() {
        loadIfNeeded();
        // 确保默认值已初始化
        if (DEFAULT_LEVELS.isEmpty()) {
            initializeDefaults();
        }
        // 将所有附魔等级重置为默认值
        MAX_LEVELS.clear();
        for (Map.Entry<String, Integer> entry : DEFAULT_LEVELS.entrySet()) {
            MAX_LEVELS.put(entry.getKey(), entry.getValue());
        }
        // 重置常规配置项到默认值
        mergeHighEnchantments = true;
        lootHighEnchantments = true;
        creatureHighEnchantmentArmor = false;
        armorProtectionCompatibility = true;
        weaponEnchantmentCompatibility = true;
        axeEnchantmentExpansion = true;
        bowLootingEnchantment = true;
        tridentEnchantmentExpansion = true;
        infinityWithoutArrow = true;
        maxProtectionReduction = 90;
        durabilityBaseDivisor = 4.0;
        durabilityToughnessFactor = 0.2;
        // 保存到配置文件
        save();
    }
    

}