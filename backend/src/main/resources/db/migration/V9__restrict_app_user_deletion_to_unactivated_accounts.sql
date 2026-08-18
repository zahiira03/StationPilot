ALTER TABLE public.app_users
    ADD COLUMN activated_at timestamp(6) without time zone;

-- Existing accounts predate the activation tracking and are considered activated.
-- This prevents their physical deletion; they must be moved to TERMINATED.
UPDATE public.app_users
SET activated_at = CURRENT_TIMESTAMP
WHERE activated_at IS NULL;
