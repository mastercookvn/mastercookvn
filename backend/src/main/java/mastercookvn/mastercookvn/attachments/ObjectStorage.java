package mastercookvn.mastercookvn.attachments;

import mastercookvn.mastercookvn.attachments.AttachmentDtos.Upload;

public interface ObjectStorage {
	void put(String storageKey, Upload upload);


	void delete(String storageKey);
}
