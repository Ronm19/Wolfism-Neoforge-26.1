package net.ronm19.wolfism.client.staff;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.ronm19.wolfism.staff.StaffMenuSnapshot.AbilityRow;

/** Player-facing guide text. Reading this catalog never issues a companion command. */
public final class WolfStaffPresentation {
    private static final String BASE = "screen.wolfism.staff.";
    private static final Map<String, List<AbilityKey>> GUIDE = new LinkedHashMap<>();
    static {
        add("timber_wolf", key("pack_instincts", true));
        add("arctic_wolf", key("pack_instincts", true));
        add("black_wolf", key("pack_instincts", true));
        add("sand_wolf", key("pack_instincts", true));
        add("dire_wolf", key("dire_charge", false), key("demolition", true));
        add("fire_wolf", key("flame_rush", false));
        add("frost_wolf", key("ice_spike", false));
        add("storm_wolf", key("thunder_strike", false), key("thunderstorm", false));
        add("water_wolf", key("pressure_wave", false), key("bubble_shelter", false), key("current_dash", false), key("water_rescue", true));
        add("earth_wolf", key("earth_charge", false), key("dirt_shell", false), key("shockwave", false), key("dirt_blast", false), key("earthquake", false));
        add("solar_wolf", key("solar_flare", false), key("sunbeam", false), key("celestial_dash", false), key("solar_ascension", false));
        add("lunar_wolf", key("lunar_beam", false), key("moon_shield", false), key("dreamstep", false), key("moonlit_howl", false));
        add("spirit_wolf", key("spirit_mend", false), key("soul_guard", false), key("guardian_of_souls", false), key("spirit_link", true));
        add("shadow_wolf", key("void_dash", false), key("shadow_blades", false), key("dusk_veil", false), key("shadow_assassin", false), key("shadow_step", true));
        add("golden_wolf", key("fortune_dig", false), key("golden_barrier", false), key("radiant_share", true), key("blessing_of_wealth", true), key("golden_scent", true), key("prosperity", true));
        add("cherry_wolf", key("petal_aid", false), key("cherry_blossom_burst", false), key("blooming_path", false), key("sakura_sanctuary", false), key("blossom_scent", true));
        add("violet_wolf", key("graceful_leap", false), key("violet_aura", false), key("shattering_howl", false), key("twilight_bloom", false), key("violet_strike", true));
        add("gem_wolf", key("vein_mark", false), key("crystal_dash", false), key("geo_resonance", false), key("gem_sense", true));
        add("mushroom_wolf", key("spore_burst", false), key("mushroom_finder", true), key("fungus_resistance", true), key("inflict_nausea", true));
        add("bee_wolf", key("pollination", false), key("haste_aura", false), key("bee_friend", true), key("honey_scent", true), key("bee_flight", true));
        add("zombie_wolf", key("deathless_rush", false), key("rise_again", true), key("undying_flesh", true));
        add("skeleton_wolf", key("bone_shot", false), key("bone_rattle", false), key("skeletal_volley", false), key("marrow_guard", false), key("splinter_bite", true));
        add("husk_wolf", key("sandstorm_call", false), key("drying_howl", false), key("husk_reactions", true));
        add("drowned_wolf", key("trident_toss", false), key("ocean_vision", true), key("drown_others", true));
        add("phantom_wolf", key("phantom_screech", false), key("sky_hunter", false), key("phantom_impacts", true), key("eye_in_the_sky", true));
        add("blood_wolf", key("blood_mode", false), key("blood_berserker", false), key("blood_shield", true), key("blood_frenzy", true));
        add("end_wolf", key("ender_step", false), key("teleport_pursuit", false), key("pack_reposition", false), key("void_awareness", true));
        add("sculk_wolf", key("sculk_shield", false));
        add("infernal_wolf", key("infernal_arena", false), key("infernal_rage", false), key("infernal_strike", false), key("infernal_souls", false), key("meteor_shower", false));
        add("omen_wolf", key("premonition", false), key("bad_omen", false), key("harbinger", false), key("omen_reactions", true));
        add("astral_wolf", key("celestial_projectile", false), key("celestial_area", false), key("celestial_convergence", false));
        add("angel_wolf", key("angels_blessing", false), key("banishment", false), key("crop_blessing", false), key("angel_flight", true), key("divine_combat", true));
        add("demon_wolf", key("curse_of_the_demon", false), key("demon_rush", false), key("hell_on_earth", false), key("demon_charm", true));
        add("grave_wolf", key("soul_step", false), key("graveyard", false), key("soul_collector", true), key("death_interception", true));
        add("rift_wolf", key("rift_step", false), key("banish", false), key("rift_passage", false), key("rift_field", false), key("rift_rescue", true));
        add("void_wolf", key("void_cataclysm", false), key("blink", false), key("quick_void_shot", false), key("eye_of_void", false), key("void_recall", true));
        add("vampire_wolf", key("vampires_rage", false), key("blood_projectile", false), key("vampire_charm", false), key("vampires_protection", false), key("vampire_charge", false), key("rain_of_blood", false), key("bloody_fangs", true));
        add("spectral_wolf", key("ethereal_shift", false), key("spectral_phase", false), key("possession", false), key("haunting_field", false), key("mass_possession", false), key("ghost_bite", true));
        add("salva_wolf", key("saving_grace", false), key("salvation_rush", false), key("sanctuary", false), key("purifying_howl", false), key("no_one_left_behind", false), key("salvation_sense", true), key("guardians_bite", true), key("last_stand", true));
        add("wolf_king", key("royal_command", false), key("commanding_howl", false), key("iron_will", false), key("leadership_dash", false), key("kings_presence", true), key("alpha_hunt", true));
        add("primordial_wolf", key("primal_state", false), key("first_pack", false), key("survival_instinct", true));
        add("toxic_wolf", key("reactive_eye", false), key("radiation_area", false), key("radioactive_surge", false), key("radioactive_rain", false), key("toxic_exposure", true));
        add("magma_wolf", key("magma_eruption", false), key("magma_charge", false), key("magma_shower", false));
        add("war_wolf", key("rally_pack", false), key("tactical_intercept", false), key("call_to_war", false), key("war_bite", true), key("battle_command", true), key("duelist", true));
        add("illager_wolf", key("illager_arrow", false), key("dancing_arrows", false), key("rain_of_arrows", false), key("illagers_charm", true));
        add("ancient_wolf", key("ancestral_howl", false), key("echoes_of_ancestors", false), key("ancestral_bite", true), key("survival_adaptation", true), key("ancestral_guidance", true), key("ancient_endurance", true));
        add("blade_wolf", key("sword_enhancement", false), key("blade_charm", false), key("blade_charge", false), key("dancing_swords", false), key("rain_of_swords", false));
        add("raven_wolf", key("eye_of_raven", false), key("ravens_rage", false), key("raven_scouting", true));
        add("command_wolf", key("halt", false), key("back", false), key("drop", false), key("focus", false), key("regroup", false), key("override", false), key("execute_order", false), key("command_chain", false), key("execute_mode", false), key("commanding_bite", true));
        add("ash_wolf", key("ash_cloud", false), key("ash_step", false), key("smoke_veil", false), key("cinderstorm", false), key("ashes_to_ashes", false), key("ashen_memory", true));
        add("wither_wolf", key("withering_volley", false), key("wither_shield", false), key("wither_heart", false), key("wither_rage", false), key("wither_hunter", true));
        add("blaze_wolf", key("blaze_barrage", false), key("anger_of_fire", false), key("blazing_fury", false), key("inferno_barrage", false), key("fire_shield", false), key("blaze_charge", false));
        add("halloween_wolf", key("haunting_howl", false), key("trick_or_treat", false), key("haunted_ground", false), key("night_of_fright", false), key("pumpkin_guard", true), key("spirit_bite", true), key("holiday_recovery", true));
        add("creator_wolf", key("creator_beam", false), key("creators_touch", false), key("creators_intervention", false), key("perfect_instinct", false), key("creators_will", false), key("adaptive_instinct", true), key("creations_presence", true), key("creator_recovery", true));
        add("christmas_wolf", key("christmas_cheer", false), key("winter_guard", false), key("present_drop", false), key("spirit_of_christmas", false), key("holiday_warmth", true), key("gift_of_christmas", true), key("holiday_recovery", true));
        add("saint_patricks_wolf", key("pot_of_gold", false), key("fortunes_favor", false), key("lucky_presence", true), key("four_leaf_sense", true), key("lucky_break", true), key("lucky_find", true), key("holiday_recovery", true));
        add("new_years_wolf", key("midnight_reset", false), key("countdown", false), key("new_beginning", false), key("fresh_start", true), key("resolution", true), key("second_chance", true), key("holiday_recovery", true));
        add("valentines_wolf", key("cupid_mark", false), key("heart_charm", false), key("bond_of_two", false), key("heart_of_family", false), key("loving_presence", true), key("critical_family_save", true), key("holiday_recovery", true));
        add("easter_wolf", key("renewal_pulse", false), key("spring_rush", false), key("spring_revival", false), key("spring_exploration", true), key("easter_hunt", true), key("holiday_recovery", true));
        add("firework_wolf", key("firework_charge", false), key("rocket_leap", false), key("firecracker_burst", false), key("grand_finale", false), key("celebration_field", true), key("spark_trail", true), key("holiday_recovery", true));
    }
    private WolfStaffPresentation() {}
    private record AbilityKey(String id, boolean automatic) {}
    public record GuideAbility(String id, Component title, Component description, boolean automatic) {}
    private static void add(String species, AbilityKey... abilities) { GUIDE.put(species, List.of(abilities)); }
    private static AbilityKey key(String id, boolean automatic) { return new AbilityKey(id, automatic); }
    private static Component tr(String suffix, Object... args) { return Component.translatable(BASE + suffix, args); }
    private static String abilityKey(Identifier species, String id, String part) {
        return BASE + "ability." + species.getPath() + "." + id + "." + part;
    }
    private static Component text(String key, String fallback) {
        return I18n.exists(key) ? Component.translatable(key) : tr(fallback);
    }
    public static List<Identifier> profiles() {
        return GUIDE.keySet().stream().map(s -> Identifier.fromNamespaceAndPath("wolfism", s)).toList();
    }
    public static List<GuideAbility> abilities(Identifier species) {
        return GUIDE.getOrDefault(species.getPath(), List.of()).stream().map(a -> new GuideAbility(a.id(),
                text(abilityKey(species, a.id(), "title"), "ability.generic"),
                text(abilityKey(species, a.id(), "description"), "ability.generic.description"), a.automatic())).toList();
    }
    public static Component name(Identifier species) {
        return text("entity." + species.getNamespace() + "." + species.getPath(), "wolf.generic");
    }
    public static Component overview(Identifier species) {
        return text(BASE + "profile." + species.getPath() + ".description", "profile.generic.description");
    }
    public static Component habitat(Identifier species) {
        return text(BASE + "profile." + species.getPath() + ".habitat", "profile.generic.habitat");
    }
    public static Component abilityTitle(Identifier species, AbilityRow ability) {
        return text(abilityKey(species, ability.id(), "title"), "ability.generic");
    }
    public static Component abilityDescription(Identifier species, AbilityRow ability) {
        return text(abilityKey(species, ability.id(), "description"), "ability.generic.description");
    }
    public static boolean passive(Identifier species, AbilityRow ability) {
        return GUIDE.getOrDefault(species.getPath(), List.of()).stream()
                .filter(a -> a.id().equals(ability.id())).findFirst().map(AbilityKey::automatic).orElse(true);
    }
    public static Component abilityStatus(Identifier species, AbilityRow ability) {
        if (passive(species, ability)) return tr("ability.automatic");
        if (ability.enabled()) return tr("ability.ready");
        if (ability.cooldownTicks() > 0) return tr("ability.wait", (ability.cooldownTicks() + 19) / 20);
        String reason = ability.reason().getString().toLowerCase(Locale.ROOT);
        if (reason.contains("follow mode")) return tr("ability.need.guard");
        if (reason.contains("stand this wolf")) return tr("ability.need.stand");
        if (reason.contains("pups")) return tr("ability.need.adult");
        if (reason.contains("recall")) return tr("ability.need.return");
        if (reason.contains("already") || reason.contains("no active")) return tr("ability.unavailable");
        return text(abilityKey(species, ability.id(), "condition"), "ability.unavailable");
    }
    public static Component abilityHelp(Identifier species, AbilityRow ability) {
        return abilityDescription(species, ability).copy().append("\n").append(abilityStatus(species, ability));
    }
    public static Component guideAbilityUsage(Identifier species, GuideAbility ability) {
        if (species.getPath().equals("dire_wolf") && ability.id().equals("demolition"))
            return Component.translatable("screen.wolfism.codex.ability.gesture");
        return Component.translatable("screen.wolfism.codex.ability." + (ability.automatic() ? "automatic" : "manual"));
    }
    public static Component feedback(Component source) {
        if (source.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                && t.getKey().startsWith("screen.wolfism.staff.home.")) return source;
        String value = source.getString().toLowerCase(Locale.ROOT);
        if (value.isBlank()) return Component.empty();
        if (value.contains("wolf staff:")) {
            for (String mode : List.of("follow", "sit", "guard", "attack"))
                if (value.contains(mode)) return tr("feedback." + mode);
        }
        if (value.contains("recall")) return tr("feedback.recall");
        if (value.contains("activated")) return tr("feedback.ability");
        if (value.contains("cooling") || value.contains("could not start") || value.contains("requirements")) return tr("feedback.not_ready");
        if (value.contains("no longer") || value.contains("unavailable") || value.contains("no selected")) return tr("unavailable");
        if (value.contains("pack changed") || value.contains("selection changed")) return tr("feedback.choose_again");
        if (value.contains("wait a moment")) return tr("feedback.moment");
        if (value.contains("stand this wolf")) return tr("ability.need.stand");
        if (value.contains("follow mode")) return tr("ability.need.guard");
        if (value.contains("aim at") || value.contains("look at") || value.contains("visible eligible target")) return tr("feedback.need_target");
        if (value.contains("select one wolf")) return tr("feedback.choose_wolf");
        if (value.contains("focus") || value.contains("target") || value.contains("attack")) return tr("feedback.target");
        return tr("feedback.not_ready");
    }
}
