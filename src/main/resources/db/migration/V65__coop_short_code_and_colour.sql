-- Each co-op's own short code (used to find it when setting up the app, and later in its web link)
-- and its brand colour. Both are optional: without a code the co-op ID still finds it, and without
-- a colour it keeps the T-Coop green.
ALTER TABLE cooperatives ADD short_code NVARCHAR(30) NULL, brand_color NVARCHAR(7) NULL;
GO

CREATE UNIQUE INDEX UX_cooperatives_short_code ON cooperatives(short_code) WHERE short_code IS NOT NULL;