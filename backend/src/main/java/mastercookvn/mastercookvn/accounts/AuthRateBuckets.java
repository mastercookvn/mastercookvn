package mastercookvn.mastercookvn.accounts;

import jakarta.persistence.EntityManager;
import java.time.OffsetDateTime;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@org.springframework.context.annotation.Lazy
@Profile("api")
public class AuthRateBuckets {
	private final EntityManager entities;

	public AuthRateBuckets(EntityManager entities) {
		this.entities = entities;
	}


	public long increment(String key, OffsetDateTime windowStart, long limit) {
		return ((Number) entities.createNativeQuery("""
				insert into authentication_rate_buckets (key_hash, window_start, request_count)
				values (:key, :windowStart, 1)
				on conflict (key_hash, window_start) do update
				set request_count = least(authentication_rate_buckets.request_count + 1, :ceiling)
				returning request_count
				""").setParameter("key", key).setParameter("windowStart", windowStart)
				.setParameter("ceiling", limit + 1).getSingleResult()).longValue();
	}


	public int deleteExpiredBatch(OffsetDateTime olderThan, int batchSize) {
		return entities.createNativeQuery("""
				with expired as (
					select key_hash, window_start from authentication_rate_buckets
					where window_start < :olderThan
					order by window_start, key_hash
					limit :batchSize
					for update skip locked
				)
				delete from authentication_rate_buckets b
				using expired e
				where b.key_hash = e.key_hash and b.window_start = e.window_start
				""").setParameter("olderThan", olderThan).setParameter("batchSize", batchSize).executeUpdate();
	}
}
