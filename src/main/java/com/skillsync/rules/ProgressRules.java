package com.skillsync.rules;

import com.skillsync.model.Progress;
import com.skillsync.model.ProgressStatus;
import com.skillsync.exception.BusinessException;

public class ProgressRules {

    private ProgressRules() {}

    public static void validateStart(Progress existingProgress) {
        if (existingProgress != null) {
            if (existingProgress.getStatus() == ProgressStatus.COMPLETED) {
                throw new BusinessException("Progress already completed for this user and activity.");
            }
        }
    }

    public static void validateComplete(Progress progress) {
        if (progress == null) {
            throw new BusinessException("No progress found to complete.");
        }
    }

    public static void validateCancel(Progress progress) {
        if (progress == null) {
            throw new BusinessException("No progress found to cancel.");
        }
        if (progress.getStatus() == ProgressStatus.COMPLETED) {
            throw new BusinessException("Cannot cancel a COMPLETED progress.");
        }
        if (progress.getStatus() == ProgressStatus.CANCELLED) {
            throw new BusinessException("Progress is already CANCELLED.");
        }
    }
}
