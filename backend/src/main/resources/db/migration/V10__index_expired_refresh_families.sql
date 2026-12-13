create index refresh_sessions_expiry_cleanup_idx on refresh_sessions (expires_at, id);
