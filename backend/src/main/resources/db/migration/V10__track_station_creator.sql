ALTER TABLE public.stations
    ADD COLUMN created_by_user_id bigint;

ALTER TABLE public.stations
    ADD CONSTRAINT fk_stations_created_by_user
        FOREIGN KEY (created_by_user_id) REFERENCES public.app_users(id);

CREATE INDEX idx_stations_created_by_user_id
    ON public.stations(created_by_user_id);
