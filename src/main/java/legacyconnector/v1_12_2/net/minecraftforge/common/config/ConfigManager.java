package legacyconnector.v1_12_2.net.minecraftforge.common.config;

import java.io.File;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CopyOnWriteArraySet;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.LoaderState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Fills the static fields of {@link Config} classes from the mod's config file (and writes the defaults back). */
public final class ConfigManager {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Config");
    // Earlier shim builds expose lists by mod ID and files by "modid/configName".
    private static final Map<String, List<Class<?>>> CLASSES = new ConcurrentHashMap<>();
    private static final Map<String, Configuration> FILES = new ConcurrentHashMap<>();
    // Early config loaders access both of Forge's maps by reflection.
    private static final Map<String, Set<Class<?>>> MOD_CONFIG_CLASSES = new ConcurrentHashMap<>();
    /** Forge's table of loaded config files by absolute path (First Aid reads it by reflection). */
    private static final Map<String, Configuration> CONFIGS = new ConcurrentHashMap<>();
    private static File configDir = new File("config");

    private ConfigManager() {}

    /** The config directory (set by the platform). */
    public static void mcc$configDir(File dir) {
        configDir = dir;
    }

    /** A class annotated with {@link Config}, found while scanning the mod. */
    public static void mcc$register(Class<?> cls) {
        Config c = cls.getAnnotation(Config.class);
        if (c == null) return;
        MOD_CONFIG_CLASSES.computeIfAbsent(c.modid(), k -> new CopyOnWriteArraySet<>()).add(cls);
        CLASSES.compute(c.modid(), (id, classes) -> {
            if (classes == null) classes = new CopyOnWriteArrayList<>();
            if (!classes.contains(cls)) classes.add(cls);
            return classes;
        });
    }

    public static void sync(String modid, Config.Type type) {
        for (Class<?> cls : getModConfigClasses(modid)) {
            Config c = cls.getAnnotation(Config.class);
            if (c.type() != type) continue;
            try {
                String name = c.name().isEmpty() ? modid : c.name();
                Configuration cfg = fileFor(modid, name);
                boolean loading = !Loader.instance().hasReachedState(LoaderState.AVAILABLE);
                syncStaticCategories(cfg, cls, modid, c.category(), loading);
                cfg.save();
            } catch (RuntimeException | LinkageError e) {
                LOG.warn("Could not sync the config of {}: {}", cls.getName(), e.toString());
            }
        }
    }

    /** Reads the mod's {@link Config} classes of that type from their files (as {@link #sync}; missing values are written back). */
    public static void load(String modid, Config.Type type) {
        sync(modid, type);
    }

    /** The configuration file a mod's {@link Config} class of that name is kept in (created and synced on first use). */
    public static Configuration getConfiguration(String modid, String name) {
        String file = name == null || name.isEmpty() ? modid : name;
        File path = new File(configDir, file + ".cfg");
        Configuration cfg = CONFIGS.get(path.getAbsolutePath());
        if (cfg == null) {
            sync(modid, Config.Type.INSTANCE);
        }
        return fileFor(modid, file);
    }

    private static Configuration fileFor(String modid, String name) {
        File path = new File(configDir, name + ".cfg").getAbsoluteFile();
        String qualifiedName = modid + "/" + name;
        Configuration cfg = CONFIGS.computeIfAbsent(path.getPath(), key -> {
            Configuration old = FILES.get(qualifiedName);
            if (old != null && old.getConfigFile() != null && path.equals(old.getConfigFile().getAbsoluteFile())) return old;
            return new Configuration(path);
        });
        FILES.put(qualifiedName, cfg);
        return cfg;
    }

    /** The categories of a mod's {@link Config} classes in their config files (what Forge's config GUI lists for the mod). */
    public static List<ConfigCategory> mcc$categories(String modid) {
        List<ConfigCategory> out = new ArrayList<>();
        for (Class<?> cls : getModConfigClasses(modid)) {
            Config c = cls.getAnnotation(Config.class);
            String name = c.name().isEmpty() ? modid : c.name();
            Configuration cfg = CONFIGS.get(new File(configDir, name + ".cfg").getAbsolutePath());
            if (cfg == null) continue;
            if (c.category().isEmpty()) {
                for (String categoryName : cfg.getCategoryNames()) {
                    ConfigCategory category = cfg.getCategory(categoryName);
                    if (!category.isChild() && !out.contains(category)) out.add(category);
                }
            } else if (cfg.hasCategory(c.category())) {
                ConfigCategory category = cfg.getCategory(c.category());
                if (!out.contains(category)) out.add(category);
            }
        }
        return out;
    }

    public static Class<?>[] getModConfigClasses(String modid) {
        Set<Class<?>> classes = new LinkedHashSet<>(CLASSES.getOrDefault(modid, List.of()));
        classes.addAll(MOD_CONFIG_CLASSES.getOrDefault(modid, Set.of()));
        return classes.toArray(new Class<?>[0]);
    }

    private static String nameOf(Field f) {
        Config.Name n = f.getAnnotation(Config.Name.class);
        return n != null ? n.value() : f.getName();
    }

    private static void syncStaticCategories(Configuration cfg, Class<?> cls, String modid, String category, boolean loading) {
        sync(cfg, cls, modid, category, loading, null);
        // Keep support for configurations using nested static fields, in addition to Forge's category objects.
        for (Class<?> nested : cls.getDeclaredClasses()) {
            if (!Modifier.isStatic(nested.getModifiers())) continue;
            Config.Name name = nested.getAnnotation(Config.Name.class);
            syncStaticCategories(cfg, nested, modid, childCategory(category, name == null ? nested.getSimpleName() : name.value()), loading);
        }
    }

    private static String childCategory(String parent, String name) {
        return (parent.isEmpty() ? name : parent + "." + name).toLowerCase(Locale.ROOT);
    }

    /** Forge 1.12 entry point used by mods that load annotated config classes before FML preInit. */
    private static void sync(Configuration cfg, Class<?> cls, String modid, String category, boolean loading, Object instance) {
        Config annotation = cls.getAnnotation(Config.class);
        if (instance == null && annotation != null) {
            mcc$register(cls);
            String name = annotation.name().isEmpty() ? modid : annotation.name();
            FILES.put(modid + "/" + name, cfg);
        }
        Set<Object> ancestors = Collections.newSetFromMap(new IdentityHashMap<>());
        if (instance != null) ancestors.add(instance);
        syncFields(cfg, cls, modid, category, loading, instance, ancestors);
    }

    private static void syncFields(Configuration cfg, Class<?> cls, String modid, String category, boolean loading,
                                   Object instance, Set<Object> ancestors) {
        for (Field f : cls.getDeclaredFields()) {
            int mod = f.getModifiers();
            if (!Modifier.isPublic(mod) || Modifier.isStatic(mod) != (instance == null) || f.isAnnotationPresent(Config.Ignore.class)) continue;
            try {
                f.setAccessible(true);
                Config.Comment comment = f.getAnnotation(Config.Comment.class);
                String text = comment == null ? null : String.join("\n", comment.value());
                String key = nameOf(f);
                Class<?> t = f.getType();
                if (!t.isPrimitive() && !t.isArray() && !t.isEnum() && !t.getName().startsWith("java.") && !Map.class.isAssignableFrom(t)) {
                    Object holder = f.get(instance);
                    if (holder != null && ancestors.add(holder)) {
                        String sub = childCategory(category, key);
                        Config.LangKey lang = f.getAnnotation(Config.LangKey.class);
                        ConfigCategory section = cfg.getCategory(sub);
                        section.setLanguageKey(lang == null ? modid + "." + sub : lang.value());
                        section.setComment(text);
                        syncFields(cfg, t, modid, sub, loading, holder, ancestors);
                        ancestors.remove(holder);
                    }
                    continue;
                }
                if (Modifier.isFinal(mod)) continue;
                if (!loading && cfg.hasKey(category, key)) {
                    Property property = cfg.getCategory(category).get(key);
                    if (!property.hasChanged()) {
                        Object value = f.get(instance);
                        if (value != null && t.isArray()) {
                            String[] strings = new String[Array.getLength(value)];
                            for (int i = 0; i < strings.length; i++) strings[i] = String.valueOf(Array.get(value, i));
                            if (!Arrays.equals(strings, property.getStringList())) property.set(strings);
                        } else if (value != null && (t.isPrimitive() || t == String.class || t.isEnum())
                                && !value.toString().equals(property.getString())) {
                            property.set(value.toString());
                        }
                    }
                }
                if (t == int.class) {
                    Config.RangeInt r = f.getAnnotation(Config.RangeInt.class);
                    int min = r == null ? Integer.MIN_VALUE : r.min();
                    int max = r == null ? Integer.MAX_VALUE : r.max();
                    f.setInt(instance, Math.max(min, Math.min(max, cfg.get(category, key, f.getInt(instance), text, min, max).getInt())));
                } else if (t == boolean.class) {
                    f.setBoolean(instance, cfg.get(category, key, f.getBoolean(instance), text).getBoolean());
                } else if (t == double.class) {
                    Config.RangeDouble r = f.getAnnotation(Config.RangeDouble.class);
                    double min = r == null ? -Double.MAX_VALUE : r.min();
                    double max = r == null ? Double.MAX_VALUE : r.max();
                    f.setDouble(instance, Math.max(min, Math.min(max, cfg.get(category, key, f.getDouble(instance), text, min, max).getDouble())));
                } else if (t == float.class) {
                    f.setFloat(instance, (float) cfg.get(category, key, (double) f.getFloat(instance), text).getDouble());
                } else if (t == long.class) {
                    f.setLong(instance, (long) cfg.get(category, key, (double) f.getLong(instance), text).getDouble());
                } else if (t == String.class) {
                    Object cur = f.get(instance);
                    f.set(instance, cfg.get(category, key, cur == null ? "" : (String) cur, text).getString());
                } else if (t == String[].class) {
                    String[] cur = (String[]) f.get(instance);
                    f.set(instance, cfg.get(category, key, cur == null ? new String[0] : cur, text).getStringList());
                } else if (t == int[].class) {
                    int[] cur = (int[]) f.get(instance);
                    f.set(instance, cfg.get(category, key, cur == null ? new int[0] : cur, text).getIntList());
                } else if (t == boolean[].class) {
                    boolean[] cur = (boolean[]) f.get(instance);
                    f.set(instance, cfg.get(category, key, cur == null ? new boolean[0] : cur, text).getBooleanList());
                } else if (t == double[].class) {
                    double[] cur = (double[]) f.get(instance);
                    f.set(instance, cfg.get(category, key, cur == null ? new double[0] : cur, text).getDoubleList());
                } else if (t.isEnum()) {
                    Object cur = f.get(instance);
                    String s = cfg.get(category, key, cur == null ? t.getEnumConstants()[0].toString() : cur.toString(), text).getString();
                    for (Object constant : t.getEnumConstants()) if (constant.toString().equalsIgnoreCase(s)) f.set(instance, constant);
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                LOG.warn("Could not sync the config field {}: {}", f, e.toString());
            }
        }
    }
}
