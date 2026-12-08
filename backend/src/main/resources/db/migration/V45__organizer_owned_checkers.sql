-- Each checker account is owned and managed by exactly one organizer.
-- The column remains nullable for non-checker users and legacy checker accounts whose owner
-- cannot be inferred safely.
ALTER TABLE users
    ADD COLUMN managed_by_organizer_id BIGINT REFERENCES users (id);

CREATE INDEX idx_users_managed_by_organizer_id
    ON users (managed_by_organizer_id);

-- A legacy checker shared by multiple organizers violates the new ownership model. Lock the
-- account before assigning unambiguous owners so old access tokens cannot keep checking in.
UPDATE users checker
SET status = 'BANNED'
WHERE EXISTS (
    SELECT 1
    FROM event_checkers ec
    JOIN events e ON e.id = ec.event_id
    WHERE ec.checker_id = checker.id
    GROUP BY ec.checker_id
    HAVING COUNT(DISTINCT e.organizer_id) > 1
);

-- Preserve legacy assignments where all assigned events have the same organizer.
-- Checkers assigned across organizers remain locked/unowned and must be recreated/reconciled manually.
UPDATE users checker
SET managed_by_organizer_id = ownership.organizer_id
FROM (
    SELECT ec.checker_id, MIN(e.organizer_id) AS organizer_id
    FROM event_checkers ec
    JOIN events e ON e.id = ec.event_id
    GROUP BY ec.checker_id
    HAVING COUNT(DISTINCT e.organizer_id) = 1
) ownership
WHERE checker.id = ownership.checker_id
  AND EXISTS (
      SELECT 1 FROM user_roles ur
      WHERE ur.user_id = checker.id AND ur.role = 'CHECKER'
  );
