package com.xbank.harness.governance.domain;

/**
 * Sequential release gates for the governed v3 pilot backlog (GitHub epic issue #11 / XBF-28).
 */
public enum PilotReleaseGate {
    G1_GOVERNED_CORE(1, "G1 Governed Core"),
    G2_BOUNDED_PILOT(2, "G2 Bounded Pilot"),
    G3_CONTROLLED_SCALE(3, "G3 Controlled Scale"),
    G4_INDUSTRIAL_ADOPTION(4, "G4 Industrial Adoption");

    private final int sequenceOrder;
    private final String displayName;

    PilotReleaseGate(int sequenceOrder, String displayName) {
        this.sequenceOrder = sequenceOrder;
        this.displayName = displayName;
    }

    public int sequenceOrder() {
        return sequenceOrder;
    }

    public String displayName() {
        return displayName;
    }
}
