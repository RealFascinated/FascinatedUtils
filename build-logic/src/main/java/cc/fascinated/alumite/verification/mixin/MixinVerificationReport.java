package cc.fascinated.alumite.verification.mixin;

import java.util.List;

/**
 * Outcome of one {@link MixinVerifier} run.
 *
 * @param mixinCount the number of mixins in the config that were checked
 * @param passedMixinCount the number of those mixins with no failed check
 * @param memberCount the number of resolved references (targets, shadows, accessors, selectors, instructions and game members)
 * @param fingerprintCount the number of target methods whose fingerprint matched
 * @param failures one line per failed check, naming the mixin and the reason
 */
public record MixinVerificationReport(int mixinCount, int passedMixinCount, int memberCount, int fingerprintCount, List<String> failures) {
}
