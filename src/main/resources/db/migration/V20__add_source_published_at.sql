UPDATE trend_idea_snapshot s
SET payload = jsonb_set(s.payload, '{cards}', (
    SELECT jsonb_agg(
        jsonb_set(card, '{sources}', (
            SELECT coalesce(jsonb_agg(
                source || jsonb_build_object(
                    'publishedAt', to_char(a.published_at AT TIME ZONE 'Asia/Seoul', 'YYYY-MM-DD'))
                ORDER BY source_order), '[]'::jsonb)
            FROM jsonb_array_elements(card -> 'sources') WITH ORDINALITY AS sources (source, source_order)
            LEFT JOIN articles a ON a.url = source ->> 'url'))
        ORDER BY card_order)
    FROM jsonb_array_elements(s.payload -> 'cards') WITH ORDINALITY AS cards (card, card_order)))
WHERE s.idea_type = 'LEGACY'
  AND s.run_date >= DATE '2026-12-29'
  AND jsonb_array_length(s.payload -> 'cards') > 0;
