package com.skillsync.service;

import com.skillsync.model.Progress;
import com.skillsync.model.ProgressStatus;
import com.skillsync.repository.ProgressRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Method;
import java.time.*;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Tests for ProgressBusinessService helper methods adapted to real implementation.
 *
 * - computeDuration returns minutes (long) so tests accept numeric results.
 * - computeStreakOnDate uses existsByUserIdAndActivityIdAndStatusAndScheduledAt(..., LocalDate)
 *   so tests stub that repository method.
 */
@ExtendWith(MockitoExtension.class)
class ProgressBusinessServiceTest {

    @Mock
    private ProgressRepository progressRepository;

    @InjectMocks
    private ProgressBusinessService businessService;

    // Helper to call private methods reflectively
    private Object callPrivate(String methodName, Class<?>[] paramTypes, Object[] args) throws Exception {
        Method m = businessService.getClass().getDeclaredMethod(methodName, paramTypes);
        m.setAccessible(true);
        return m.invoke(businessService, args);
    }

    // Convert various possible results of computeDuration into a java.time.Duration
    private Duration normalizeDurationResult(Object res) {
        if (res == null) return Duration.ZERO;
        if (res instanceof Duration) return (Duration) res;
        if (res instanceof Number) {
            long minutes = ((Number) res).longValue();
            return Duration.of(minutes, ChronoUnit.MINUTES);
        }
        if (res instanceof String) {
            try {
                long v = Long.parseLong((String) res);
                return Duration.ofMinutes(v);
            } catch (NumberFormatException ignored) {
            }
        }
        return Duration.ZERO;
    }

    @Test
    @DisplayName("computeDuration: returns duration between startedAt and completedAt (tolerant to seconds precision)")
    void computeDuration_basic() throws Exception {
        ZoneId zone = ZoneId.of("UTC");
        Progress p = new Progress();

        p.setStartedAt(LocalDateTime.of(2025, 9, 1, 8, 0, 0));
        p.setCompletedAt(LocalDateTime.of(2025, 9, 1, 10, 30, 15));
        p.setStatus(ProgressStatus.COMPLETED);
        p.setScheduledAt(LocalDate.of(2025, 9, 1));

        Object res = callPrivate("computeDuration", new Class<?>[]{Progress.class, ZoneId.class}, new Object[]{p, zone});
        assertNotNull(res, "computeDuration returned null (expected Duration or numeric minutes)");

        Duration actual = normalizeDurationResult(res);
        Duration expected = Duration.ofHours(2).plusMinutes(30).plusSeconds(15);

        Duration diff = actual.minus(expected).abs();
        // allow up to 59 seconds difference (covers minute-rounded implementations)
        assertTrue(diff.getSeconds() <= 59,
                () -> "Duration mismatch: expected " + expected + " but was " + actual + " (difference " + diff + ")");
    }

    @Test
    @DisplayName("computeDuration: ongoing progress with null completedAt — returns 0 minutes")
    void computeDuration_nullCompletedAt() throws Exception {
        ZoneId zone = ZoneId.of("UTC");
        Progress p = new Progress();
        p.setStartedAt(LocalDateTime.of(2025, 9, 1, 8, 0, 0));
        p.setCompletedAt(null);
        p.setStatus(ProgressStatus.STARTED);

        Object res = callPrivate("computeDuration", new Class<?>[]{Progress.class, ZoneId.class}, new Object[]{p, zone});
        assertNotNull(res, "computeDuration returned null (expected Duration or numeric minutes)");

        Duration d = normalizeDurationResult(res);
        assertEquals(Duration.ZERO, d, "Expected zero duration for ongoing progress (adjust if your impl returns now-start)");
    }

    @Test
    @DisplayName("computeStreakOnDate: returns consecutive-day streak up to reference date")
    void computeStreakOnDate_consecutive() throws Exception {
        Long userId = 42L;
        Long activityId = 7L;
        ZoneId zone = ZoneId.of("UTC");
        LocalDate ref = LocalDate.of(2025, 9, 5);

        // Stub the repository method the service actually calls:
        // repo.existsByUserIdAndActivityIdAndStatusAndScheduledAt(userId, activityId, ProgressStatus.COMPLETED, date)
        // Return true for ref, ref-1, ref-2, false earlier.
        lenient().when(progressRepository.existsByUserIdAndActivityIdAndStatusAndScheduledAt(
                        eq(userId), eq(activityId), eq(ProgressStatus.COMPLETED), any(LocalDate.class)))
                .thenAnswer(invocation -> {
                    LocalDate date = invocation.getArgument(3);
                    return date.equals(ref) || date.equals(ref.minusDays(1)) || date.equals(ref.minusDays(2));
                });

        Object res = callPrivate("computeStreakOnDate",
                new Class<?>[]{Long.class, Long.class, LocalDate.class, ZoneId.class},
                new Object[]{userId, activityId, ref, zone});

        assertNotNull(res);
        assertTrue(res instanceof Integer, "computeStreakOnDate should return an Integer");
        int streak = (Integer) res;
        assertEquals(3, streak, "Expected consecutive streak of 3 days ending on " + ref);
    }

    @Test
    @DisplayName("computeStreakOnDate: returns 0 when none exist on or before ref date")
    void computeStreakOnDate_none() throws Exception {
        Long userId = 99L;
        Long activityId = 11L;
        ZoneId zone = ZoneId.of("UTC");
        LocalDate ref = LocalDate.of(2025, 9, 5);

        // Always return false for the completed check
        lenient().when(progressRepository.existsByUserIdAndActivityIdAndStatusAndScheduledAt(
                        eq(userId), eq(activityId), eq(ProgressStatus.COMPLETED), any(LocalDate.class)))
                .thenReturn(false);

        Object res = callPrivate("computeStreakOnDate",
                new Class<?>[]{Long.class, Long.class, LocalDate.class, ZoneId.class},
                new Object[]{userId, activityId, ref, zone});

        assertNotNull(res);
        assertTrue(res instanceof Integer);
        assertEquals(0, (Integer) res);
    }
}
