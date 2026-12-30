// DriverRating on the JVM: per-GPU/per-game community driver picks and local thumbs-up persistence; prints "ok <n>" or throws
package dev.peanuts.ui;

import java.util.Set;

public final class DriverRatingJvmTest {
    private static int n;

    private static void eq(Object want, Object got) {
        n++;
        if (!String.valueOf(want).equals(String.valueOf(got))) {
            throw new AssertionError("\nwant: " + want + "\n got: " + got);
        }
    }

    public static void main(String[] args) {
        // GPU normalization
        eq("adreno 830", DriverRating.normalizeGpu("Adreno (TM) 830"));
        eq("adreno 825", DriverRating.normalizeGpu("Qualcomm Adreno 825"));
        eq("mali g715", DriverRating.normalizeGpu("Mali-G715 MC11"));
        eq("immortalis g925", DriverRating.normalizeGpu("Immortalis-G925"));
        eq("", DriverRating.normalizeGpu(null));

        // Community picks for Adreno 830 (Galaxy S25) and Adreno 825 (Lenovo Idea Tab Pro Gen 2) on Ocarina of Time
        String oot = "0400486024DEC000";
        eq(true, DriverRating.communityPick("Adreno (TM) 830", oot, DriverRating.SYSTEM, "System") != null);
        eq(true, DriverRating.communityPick("Adreno (TM) 825", oot, DriverRating.SYSTEM, "System") != null);
        eq(true, DriverRating.communityPick("Adreno (TM) 830", oot, "turnip_v27", "Turnip v27") == null);
        eq(true, DriverRating.communityPick("Adreno (TM) 740", "04007EF01F8AE000", "turnip_t30", "Turnip T30") != null);

        // Local thumbs-up toggle, persistence, and game vs device-wide fallback
        Set<String> votes = DriverRating.parseVotes("");
        eq(false, DriverRating.isUpvoted(votes, "Adreno (TM) 830", oot, DriverRating.SYSTEM));
        eq(true, DriverRating.toggleVote(votes, "Adreno (TM) 830", oot, DriverRating.SYSTEM));
        eq(true, DriverRating.isUpvoted(votes, "Adreno (TM) 830", oot, DriverRating.SYSTEM));
        eq(false, DriverRating.isUpvoted(votes, "Adreno (TM) 825", oot, DriverRating.SYSTEM));

        // Device-wide upvote applies to games on the same GPU
        eq(true, DriverRating.toggleVote(votes, "Adreno (TM) 825", null, "qualcomm_891"));
        eq(true, DriverRating.isUpvoted(votes, "Adreno (TM) 825", oot, "qualcomm_891"));

        // Round-trip serialization
        String saved = DriverRating.formatVotes(votes);
        Set<String> reloaded = DriverRating.parseVotes(saved);
        eq(true, DriverRating.isUpvoted(reloaded, "Adreno (TM) 830", oot, DriverRating.SYSTEM));
        eq(true, DriverRating.isUpvoted(reloaded, "Adreno (TM) 825", oot, "qualcomm_891"));

        // Toggle off
        eq(false, DriverRating.toggleVote(reloaded, "Adreno (TM) 830", oot, DriverRating.SYSTEM));
        eq(false, DriverRating.isUpvoted(reloaded, "Adreno (TM) 830", oot, DriverRating.SYSTEM));

        // Badge formatting & privacy-safe share summary
        String combined = DriverRating.badge(votes, "Adreno (TM) 830", oot, DriverRating.SYSTEM, "System");
        eq(true, combined != null && combined.contains("thumbs up") && combined.contains("Adreno 830"));
        String commOnly = DriverRating.badge(reloaded, "Adreno (TM) 830", oot, DriverRating.SYSTEM, "System");
        eq(true, commOnly != null && !commOnly.contains("thumbs up") && commOnly.contains("Adreno 830"));
        eq("[Driver thumbs-up] GPU: adreno 830 | Game: 0400486024DEC000 | Driver: System",
                DriverRating.shareSummary("Adreno (TM) 830", oot, "System"));

        System.out.println("ok " + n);
    }
}
