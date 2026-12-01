-- ============================================================================
-- KALAR FLIX MOVIS - Additive Viewer App SQL Migration (Safe & Non-Destructive)
-- Target: https://ynygmmewrvfhnrzhiihn.supabase.co
-- Safe to run multiple times; preserves all KALAR_FLIX_ADMIN tables & data.
-- ============================================================================

-- 1. Ensure PostgREST roles have required table & RPC privileges alongside RLS
GRANT USAGE ON SCHEMA public TO anon, authenticated;

GRANT SELECT ON public.movies, public.seasons, public.episodes, public.ads, public.subscription_plans
    TO anon, authenticated;

GRANT SELECT ON public.profiles, public.user_devices, public.subscriptions, public.notifications
    TO authenticated;

GRANT INSERT ON public.login_history TO authenticated;

-- Ensure RPC functions from admin schema are executable by client roles
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_proc WHERE proname = 'get_active_ads') THEN
        GRANT EXECUTE ON FUNCTION public.get_active_ads(TEXT) TO anon, authenticated;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_proc WHERE proname = 'track_ad_event') THEN
        GRANT EXECUTE ON FUNCTION public.track_ad_event(UUID, TEXT, TEXT, TEXT) TO anon, authenticated;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_proc WHERE proname = 'register_device_session') THEN
        GRANT EXECUTE ON FUNCTION public.register_device_session(TEXT, TEXT, TEXT, TEXT) TO authenticated;
    END IF;
END $$;

-- 2. User Favorites Table (per-user cloud persistence with strict RLS)
CREATE TABLE IF NOT EXISTS public.user_favorites (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    movie_id UUID NOT NULL REFERENCES public.movies(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, movie_id)
);

ALTER TABLE public.user_favorites ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Users manage own favorites" ON public.user_favorites;
CREATE POLICY "Users manage own favorites"
    ON public.user_favorites FOR ALL
    USING (auth.uid() = user_id OR public.is_active_admin())
    WITH CHECK (auth.uid() = user_id OR public.is_active_admin());

GRANT SELECT, INSERT, DELETE ON public.user_favorites TO authenticated;

-- 3. Continue Watching / Watch Progress Table (per-user cloud sync)
CREATE TABLE IF NOT EXISTS public.watch_progress (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    movie_id UUID NOT NULL REFERENCES public.movies(id) ON DELETE CASCADE,
    episode_id UUID REFERENCES public.episodes(id) ON DELETE SET NULL,
    position_ms BIGINT NOT NULL DEFAULT 0 CHECK (position_ms >= 0),
    duration_ms BIGINT NOT NULL DEFAULT 0 CHECK (duration_ms >= 0),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, movie_id)
);

ALTER TABLE public.watch_progress ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Users manage own watch progress" ON public.watch_progress;
CREATE POLICY "Users manage own watch progress"
    ON public.watch_progress FOR ALL
    USING (auth.uid() = user_id OR public.is_active_admin())
    WITH CHECK (auth.uid() = user_id OR public.is_active_admin());

GRANT SELECT, INSERT, UPDATE, DELETE ON public.watch_progress TO authenticated;

-- 4. Safe View Counter RPC
CREATE OR REPLACE FUNCTION public.increment_movie_views(p_movie_id UUID)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    UPDATE public.movies
    SET views_count = COALESCE(views_count, 0) + 1
    WHERE id = p_movie_id;
END;
$$;

GRANT EXECUTE ON FUNCTION public.increment_movie_views(UUID) TO anon, authenticated;
