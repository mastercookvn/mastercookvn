package mastercookvn.mastercookvn.catalog;

import static mastercookvn.mastercookvn.catalog.CatalogDtos.*;

import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.attachments.AttachmentRepository;
import mastercookvn.mastercookvn.attachments.Attachment;
import mastercookvn.mastercookvn.attachments.AttachmentDtos.AttachmentPurpose;
import mastercookvn.mastercookvn.attachments.AttachmentUrls;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;

@Lazy
@org.springframework.stereotype.Service
@Profile("!api-review")
public class DishDetails {
	private final AttachmentRepository attachments;

	private final AttachmentUrls urls;

	public DishDetails(AttachmentRepository attachments, AttachmentUrls urls) {
		this.attachments = attachments;
		this.urls = urls;
	}


	void apply(Dish dish, DishCategory category, DishInput request) {
		String externalImageUrl = DishImages.normalizeExternalUrl(request.externalImageUrl());
		DishImages.validateSources(request.imageId(), externalImageUrl);
		dish.setCategory(category);
		dish.setName(request.name().strip());
		dish.setDescription(request.description() == null || request.description().isBlank()
				? null
				: request.description().strip());
		dish.setImage(request.imageId() == null ? null : image(request.imageId()));
		dish.setExternalImageUrl(externalImageUrl);
		dish.setStandardPrice(request.standardPrice());
		dish.setAvailable(request.available());
	}


	private Attachment image(UUID id) {
		var image = attachments.findById(id).orElseThrow(DishImageNotFoundException::new);
		if (image.getPurpose() != AttachmentPurpose.DISH_IMAGE) {
			throw new IllegalArgumentException("Tệp không phải ảnh món ăn.");
		}
		return image;
	}


	DishView view(Dish dish, List<MenuSetReference> affectedMenuSets) {
		UUID imageId = dish.getImage() == null ? null : dish.getImage().getId();
		String imageUrl = dish.getExternalImageUrl() != null
				? dish.getExternalImageUrl()
				: urls.urlFor(dish.getImage());
		return DishView.builder().id(dish.getId()).categoryId(dish.getCategory().getId()).name(dish.getName())
				.description(dish.getDescription()).imageId(imageId).imageUrl(imageUrl)
				.externalImageUrl(dish.getExternalImageUrl()).standardPrice(dish.getStandardPrice())
				.available(dish.isAvailable()).affectedMenuSets(affectedMenuSets).build();
	}
}
