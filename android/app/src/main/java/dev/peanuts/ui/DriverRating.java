package dev.peanuts.ui;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Per-GPU and per-game driver recommendations and local thumbs-up endorsements.
 * Combines curated community findings (keyed on normalized GPU model and optional title ID)
 * with the player's own thumbs-up marks stored locally, so a driver verified on a specific
 * device (e.g. Adreno 830 on Galaxy S25 or Adreno 825 on Lenovo Idea Tab Pro Gen 2) is
 * surfaced automatically without any unapproved network calls.
 * No Android classes, so it runs on the JVM.
 */
final class DriverRating {
    private DriverRating() {}

    static final String SYSTEM = ":system";
    static final String PREF_KEY = "driver_thumbs_v1";
    private static final Pattern ADRENO_MODEL = Pattern.compile("(?i)adreno(?:\\s*\\(tm\\))?\\s*(\\d{3})");
    private static final Pattern ARM_MODEL = Pattern.compile("(?i)(mali|immortalis)[ _-]?([a-z]\\d{2,4})");

    static final class CommunityPick {
        final String gpuModel;    // normalized, e.g. "adreno 830", "adreno 825", or "8xx" family
        final String titleId;     // null for device-wide, or 16-hex title ID (e.g. "0400486024DEC000")
        final String driverMatch; // ":system" or lowercase substring matched against driver name/folder
        final String note;

        CommunityPick(String gpuModel, String titleId, String driverMatch, String note) {
            this.gpuModel = gpuModel;
            this.titleId = titleId;
            this.driverMatch = driverMatch;
            this.note = note;
        }
    }

    /** Curated community-verified driver picks per GPU and game (updated from community reports). */
    static final List<CommunityPick> COMMUNITY = Collections.unmodifiableList(Arrays.asList(
            new CommunityPick("adreno 830", "0400486024DEC000", SYSTEM, "Community pick for Adreno 830: 1.5-2x faster than Turnip in Ocarina of Time."),
            new CommunityPick("adreno 825", "0400486024DEC000", SYSTEM, "Community pick for Adreno 825: faster shader paths in Ocarina of Time."),
            new CommunityPick("adreno 840", "0400486024DEC000", SYSTEM, "Community pick for Adreno 840: 1.5-2x faster than Turnip in Ocarina of Time."),
            new CommunityPick("adreno 740", "04007EF01F8AE000", "turnip", "Community pick for Adreno 740 in Fire Emblem.")
    ));

    /** Normalizes a Vulkan GPU name ("Adreno (TM) 830" -> "adreno 830", "Mali-G715 MC11" -> "mali g715"). */
    static String normalizeGpu(String gpuName) {
        if (gpuName == null) return "";
        Matcher a = ADRENO_MODEL.matcher(gpuName);
        if (a.find()) return "adreno " + a.group(1);
        Matcher m = ARM_MODEL.matcher(gpuName);
        if (m.find()) return (m.group(1) + " " + m.group(2)).toLowerCase(Locale.ROOT);
        return gpuName.trim().toLowerCase(Locale.ROOT);
    }

    /** Canonical vote key for SharedPreferences storage: "<gpu>|<titleId or *>|<driverKey>". */
    static String voteKey(String gpuName, String titleId, String driverKey) {
        String g = normalizeGpu(gpuName);
        String t = titleId == null || titleId.trim().isEmpty() ? "*" : titleId.trim().toUpperCase(Locale.ROOT);
        String d = driverKey == null || driverKey.trim().isEmpty() ? SYSTEM : driverKey.trim().toLowerCase(Locale.ROOT);
        return g + "|" + t + "|" + d;
    }

    /** Parses newline-separated vote keys from a SharedPreferences string. */
    static Set<String> parseVotes(String stored) {
        Set<String> out = new LinkedHashSet<>();
        if (stored == null || stored.isEmpty()) return out;
        for (String line : stored.split("\n")) {
            String s = line.trim();
            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }

    /** Serializes vote keys back to a single SharedPreferences string. */
    static String formatVotes(Set<String> votes) {
        if (votes == null || votes.isEmpty()) return "";
        return String.join("\n", votes);
    }

    /** Toggles a thumbs-up vote for (gpu, titleId, driverKey); returns true if now upvoted. */
    static boolean toggleVote(Set<String> votes, String gpuName, String titleId, String driverKey) {
        String k = voteKey(gpuName, titleId, driverKey);
        if (votes.remove(k)) return false;
        votes.add(k);
        return true;
    }

    /** True if the user endorsed this driver for this GPU (for this game or device-wide). */
    static boolean isUpvoted(Set<String> votes, String gpuName, String titleId, String driverKey) {
        if (votes == null || votes.isEmpty()) return false;
        if (votes.contains(voteKey(gpuName, titleId, driverKey))) return true;
        return titleId != null && !titleId.isEmpty() && votes.contains(voteKey(gpuName, null, driverKey));
    }

    /** Returns a matching community pick for this GPU, game, and driver, or null if none. */
    static CommunityPick communityPick(String gpuName, String titleId, String driverKey, String driverName) {
        String normGpu = normalizeGpu(gpuName);
        if (normGpu.isEmpty()) return null;
        String normTitle = titleId == null || titleId.trim().isEmpty() ? null : titleId.trim().toUpperCase(Locale.ROOT);
        String keyLow = driverKey == null ? SYSTEM : driverKey.toLowerCase(Locale.ROOT);
        String nameLow = driverName == null ? "" : driverName.toLowerCase(Locale.ROOT);
        for (CommunityPick p : COMMUNITY) {
            if (!p.gpuModel.equals(normGpu)) continue;
            if (p.titleId != null && !p.titleId.equals(normTitle)) continue;
            if (SYSTEM.equals(p.driverMatch)) {
                if (SYSTEM.equals(keyLow)) return p;
            } else if (keyLow.contains(p.driverMatch) || nameLow.contains(p.driverMatch)) {
                return p;
            }
        }
        return null;
    }

    /** Short badge text shown under a driver row when upvoted by the user or recommended by the community, else null. */
    static String badge(Set<String> votes, String gpuName, String titleId, String driverKey, String driverName) {
        boolean userUp = isUpvoted(votes, gpuName, titleId, driverKey);
        CommunityPick pick = communityPick(gpuName, titleId, driverKey, driverName);
        if (userUp && pick != null) return "Recommended on this device (thumbs up) · " + pick.note;
        if (userUp) return "Recommended on this device (thumbs up).";
        if (pick != null) return pick.note;
        return null;
    }

    /** Privacy-safe summary line a player can paste into a GitHub driver report (no paths, serials, or game files). */
    static String shareSummary(String gpuName, String titleId, String driverName) {
        String gpu = normalizeGpu(gpuName);
        String game = titleId == null || titleId.trim().isEmpty() ? "all games" : titleId.trim().toUpperCase(Locale.ROOT);
        String drv = driverName == null || driverName.trim().isEmpty() ? "System" : driverName.trim();
        return "[Driver thumbs-up] GPU: " + (gpu.isEmpty() ? "unknown" : gpu) + " | Game: " + game + " | Driver: " + drv;
    }
}
