package mastercookvn.mastercookvn.catalog;

import java.math.BigDecimal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import mastercookvn.mastercookvn.attachments.Attachment;
import mastercookvn.mastercookvn.persistence.BaseEntity;

@Entity
@Table(name = "dishes")
@Getter
@Setter
public class Dish extends BaseEntity {
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "category_id")
	private DishCategory category;

	private String name;

	private String description;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "image_id")
	private Attachment image;

	@Column(name = "external_image_url", columnDefinition = "text")
	private String externalImageUrl;

	@Column(precision = 24, scale = 0)
	private BigDecimal standardPrice;

	private boolean available;
}
