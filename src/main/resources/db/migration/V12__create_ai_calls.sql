CREATE TABLE ai_calls (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    step text NOT NULL,
    model text,
    input jsonb NOT NULL,
    response text,
    error text,
    latency_ms bigint NOT NULL,
    prompt_tokens integer,
    output_tokens integer,
    cost_usd numeric(12, 8),
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP
);
