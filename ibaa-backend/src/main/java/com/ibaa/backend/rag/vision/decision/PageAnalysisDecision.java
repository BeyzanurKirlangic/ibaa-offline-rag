package com.ibaa.backend.rag.vision.decision;

public record PageAnalysisDecision(

        boolean requiresVision,

        VisionDecisionReason reason,

        double confidence

) {

    public static PageAnalysisDecision textOnly(
            VisionDecisionReason reason,
            double confidence
    ) {
        return new PageAnalysisDecision(
                false,
                reason,
                confidence
        );
    }

    public static PageAnalysisDecision visionRequired(
            VisionDecisionReason reason,
            double confidence
    ) {
        return new PageAnalysisDecision(
                true,
                reason,
                confidence
        );
    }

}